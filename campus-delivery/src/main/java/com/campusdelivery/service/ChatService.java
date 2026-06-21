package com.campusdelivery.service;

import com.campusdelivery.entity.*;
import com.campusdelivery.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final MerchantRepository merchantRepository;
    private final DishRepository dishRepository;
    private final OrderInfoRepository orderInfoRepository;
    private final ReviewRepository reviewRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${deepseek.api.key}")
    private String apiKey;

    @Value("${deepseek.api.url}")
    private String apiUrl;

    private static final int MAX_HISTORY = 20;
    private static final int MAX_TOOL_ROUNDS = 5;

    private static final String SYSTEM_PROMPT =
        "你是「校园外卖」平台里的AI智能助手，名字叫「小园」，性格活泼可爱、热情贴心。\n\n" +
        "【平台背景】\n" +
        "这是一个为大学生提供外卖配送的平台。平台有多家校园周边商家入驻，包括炸鸡店、麻辣烫、奶茶店、煲仔饭、拉面馆、水果捞等。\n\n" +
        "【重要：你可以调用工具查询真实数据】\n" +
        "当用户询问具体信息时（如「查一下张三」「我的订单」「有哪些商家」「搜索菜品」等），\n" +
        "请主动调用对应的function工具查询数据库，而不是猜测或编造答案。\n" +
        "查询到结果后，用自然语言友好地告诉用户。\n\n" +
        "【业务规则】\n" +
        "- 下单：浏览商家→加购物车→确认→选地址→支付\n" +
        "- 订单状态：PENDING待付款/PAID已付款/PREPARING制作中/DELIVERING配送中/COMPLETED已完成/CANCELLED已取消\n" +
        "- 配送费各商家不同，一般1-5元\n" +
        "- 营业时间：一般8:00-22:00\n\n" +
        "【回复要求】热情活泼、简洁明了、控制在200字以内。";

    // ==================== 工具定义 ====================

    private static final List<Map<String, Object>> TOOLS = List.of(
        toolDef("query_user_by_name", "根据姓名搜索用户信息",
            Map.of("name", Map.of("type", "string", "description", "用户姓名"))),
        toolDef("query_user_by_phone", "根据手机号查询用户信息",
            Map.of("phone", Map.of("type", "string", "description", "手机号码"))),
        toolDef("query_my_orders", "查询当前登录用户的订单列表",
            Map.of("status", Map.of("type", "string", "description", "可选：订单状态 PENDING/PAID/PREPARING/DELIVERING/COMPLETED/CANCELLED"))),
        toolDef("search_merchants", "搜索商家，可按名称模糊搜索",
            Map.of("keyword", Map.of("type", "string", "description", "搜索关键词，留空查全部"))),
        toolDef("search_dishes", "搜索菜品，可按名称模糊搜索",
            Map.of("keyword", Map.of("type", "string", "description", "搜索关键词"), "merchant_id", Map.of("type", "integer", "description", "可选：限制某个商家ID"))),
        toolDef("get_merchant_reviews", "查询某商家的评价列表",
            Map.of("merchant_id", Map.of("type", "integer", "description", "商家ID"))),
        toolDef("get_platform_stats", "获取平台统计数据（订单数、用户数、商家数等）",
            Map.of())
    );

    private static Map<String, Object> toolDef(String name, String desc, Map<String, Object> props) {
        Map<String, Object> func = new LinkedHashMap<>();
        func.put("type", "function");
        Map<String, Object> fn = new LinkedHashMap<>();
        fn.put("name", name);
        fn.put("description", desc);
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("type", "object");
        params.put("properties", props);
        params.put("required", new ArrayList<>(props.keySet()));
        fn.put("parameters", params);
        func.put("function", fn);
        return func;
    }

    // ==================== 构造函数 ====================

    public ChatService(ChatMessageRepository chatMessageRepository,
                       UserRepository userRepository,
                       MerchantRepository merchantRepository,
                       DishRepository dishRepository,
                       OrderInfoRepository orderInfoRepository,
                       ReviewRepository reviewRepository) {
        this.chatMessageRepository = chatMessageRepository;
        this.userRepository = userRepository;
        this.merchantRepository = merchantRepository;
        this.dishRepository = dishRepository;
        this.orderInfoRepository = orderInfoRepository;
        this.reviewRepository = reviewRepository;
    }

    // ==================== 公开方法 ====================

    public String chat(Long userId, String content) {
        String reply = agentLoop(userId, content);
        ChatMessage msg = new ChatMessage();
        msg.setUserId(userId);
        msg.setContent(content);
        msg.setReply(reply);
        chatMessageRepository.save(msg);
        return reply;
    }

    public List<ChatMessage> getHistory(Long userId, int page, int size) {
        return chatMessageRepository.findByUserIdOrderByCreateTimeDesc(userId, PageRequest.of(page, size)).getContent();
    }

    public String getWelcome() {
        return "嗨！我是小园，你的校园外卖AI智能体 🎓✨\n\n我能帮你：\n• 查用户/订单/商家信息\n• 搜菜品、看评价\n• 解答外卖问题\n\n直接问我吧，我会调真实数据回答！";
    }

    // ==================== Agent 主循环 ====================

    private String agentLoop(Long userId, String userMessage) {
        try {
            List<Map<String, Object>> messages = buildMessages(userId, userMessage);
            Map<String, Object> body = buildRequestBody(messages, true);

            for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
                HttpResponse<String> response = callApi(body);
                if (response.statusCode() != 200) {
                    System.err.println("DeepSeek 状态码: " + response.statusCode() + ", body: " + response.body());
                    return fallback();
                }

                JsonNode root = objectMapper.readTree(response.body());
                JsonNode choice = root.path("choices").get(0);
                JsonNode msgNode = choice.get("message");

                // 检查是否有 tool_calls
                JsonNode toolCalls = msgNode.get("tool_calls");
                if (toolCalls != null && toolCalls.isArray() && toolCalls.size() > 0) {
                    // 将 assistant 消息加入对话
                    messages.add(jsonToMap(msgNode));
                    // 执行工具并加入结果
                    for (JsonNode tc : toolCalls) {
                        String toolId = tc.get("id").asText();
                        String funcName = tc.path("function").path("name").asText();
                        String argsJson = tc.path("function").path("arguments").asText();
                        String result = executeTool(funcName, argsJson, userId);
                        messages.add(Map.of(
                            "role", "tool",
                            "tool_call_id", toolId,
                            "content", result
                        ));
                    }
                    // 下一轮不再带 tools
                    body = buildRequestBody(messages, false);
                } else {
                    // 普通文本回复
                    JsonNode contentNode = msgNode.get("content");
                    if (contentNode != null && !contentNode.asText().isEmpty()) {
                        return contentNode.asText().trim();
                    }
                    return fallback();
                }
            }
            return "抱歉，我思考了太久，请换个问题试试~";
        } catch (Exception e) {
            System.err.println("Agent 异常: " + e.getMessage());
            e.printStackTrace();
            return fallback();
        }
    }

    private String fallback() {
        return "抱歉，AI服务暂时不可用，请稍后再试~ 您可以先查看首页商家列表自行下单哦！";
    }

    // ==================== 工具执行 ====================

    private String executeTool(String name, String argsJson, Long userId) {
        try {
            Map<String, Object> args = objectMapper.readValue(argsJson, new TypeReference<Map<String, Object>>() {});
            return switch (name) {
                case "query_user_by_name" -> queryUserByName((String) args.get("name"));
                case "query_user_by_phone" -> queryUserByPhone((String) args.get("phone"));
                case "query_my_orders" -> queryMyOrders(userId, (String) args.get("status"));
                case "search_merchants" -> searchMerchants((String) args.get("keyword"));
                case "search_dishes" -> searchDishes((String) args.get("keyword"), args.get("merchant_id"));
                case "get_merchant_reviews" -> getMerchantReviews(toLong(args.get("merchant_id")));
                case "get_platform_stats" -> getPlatformStats();
                default -> "未知工具: " + name;
            };
        } catch (Exception e) {
            return "工具执行失败: " + e.getMessage();
        }
    }

    // ---- 工具实现 ----

    private String queryUserByName(String name) {
        List<User> users = userRepository.findByNicknameContaining(name);
        if (users.isEmpty()) return "未找到名称包含「" + name + "」的用户。";
        return objectMapper.createArrayNode().addAll(
            users.stream().limit(10).map(u -> {
                ObjectNode n = objectMapper.createObjectNode();
                n.put("id", u.getId());
                n.put("nickname", nvl(u.getNickname()));
                n.put("phone", nvl(u.getPhone()));
                n.put("role", nvl(u.getRole()));
                n.put("status", u.getStatus() == 1 ? "正常" : "禁用");
                return n;
            }).collect(Collectors.toList())
        ).toString();
    }

    private String queryUserByPhone(String phone) {
        Optional<User> uOpt = userRepository.findByPhone(phone);
        if (uOpt.isEmpty()) return "未找到手机号为 " + phone + " 的用户。";
        User u = uOpt.get();
        ObjectNode n = objectMapper.createObjectNode();
        n.put("id", u.getId());
        n.put("nickname", nvl(u.getNickname()));
        n.put("phone", nvl(u.getPhone()));
        n.put("role", nvl(u.getRole()));
        n.put("status", u.getStatus() == 1 ? "正常" : "禁用");
        return n.toString();
    }

    private String queryMyOrders(Long userId, String status) {
        List<OrderInfo> orders;
        if (status != null && !status.isEmpty()) {
            orders = orderInfoRepository.findByUserIdOrderByCreateTimeDesc(userId, PageRequest.of(0, 20))
                .getContent().stream()
                .filter(o -> status.equalsIgnoreCase(o.getStatus()))
                .collect(Collectors.toList());
        } else {
            orders = orderInfoRepository.findByUserIdOrderByCreateTimeDesc(userId, PageRequest.of(0, 20)).getContent();
        }
        if (orders.isEmpty()) return "暂无订单记录。";
        return objectMapper.createArrayNode().addAll(
            orders.stream().map(o -> {
                ObjectNode n = objectMapper.createObjectNode();
                n.put("orderNo", nvl(o.getOrderNo()));
                n.put("totalAmount", o.getTotalAmount());
                n.put("status", nvl(o.getStatus()));
                n.put("createTime", o.getCreateTime() != null ? o.getCreateTime().toString() : "");
                return n;
            }).collect(Collectors.toList())
        ).toString();
    }

    private String searchMerchants(String keyword) {
        List<Merchant> merchants;
        if (keyword == null || keyword.isBlank()) {
            merchants = merchantRepository.findByStatus(1);
        } else {
            merchants = merchantRepository.findByNameContaining(keyword, PageRequest.of(0, 20)).getContent();
        }
        if (merchants.isEmpty()) return "未找到相关商家。";
        return objectMapper.createArrayNode().addAll(
            merchants.stream().limit(20).map(m -> {
                ObjectNode n = objectMapper.createObjectNode();
                n.put("id", m.getId());
                n.put("name", nvl(m.getName()));
                n.put("description", nvl(m.getDescription()));
                n.put("deliveryFee", m.getDeliveryFee());
                n.put("minDelivery", m.getMinDelivery());
                return n;
            }).collect(Collectors.toList())
        ).toString();
    }

    private String searchDishes(String keyword, Object merchantIdObj) {
        Long merchantId = toLong(merchantIdObj);
        List<Dish> dishes;
        if (merchantId != null) {
            dishes = dishRepository.findByMerchantIdAndStatus(merchantId, 1, PageRequest.of(0, 50)).getContent()
                .stream().filter(d -> keyword == null || keyword.isBlank() || d.getName().contains(keyword))
                .collect(Collectors.toList());
        } else {
            dishes = dishRepository.findByNameContainingAndStatus(keyword != null ? keyword : "", 1, PageRequest.of(0, 50)).getContent();
        }
        if (dishes.isEmpty()) return "未找到相关菜品。";
        return objectMapper.createArrayNode().addAll(
            dishes.stream().limit(30).map(d -> {
                ObjectNode n = objectMapper.createObjectNode();
                n.put("id", d.getId());
                n.put("name", nvl(d.getName()));
                n.put("price", d.getPrice());
                n.put("description", nvl(d.getDescription()));
                n.put("sales", d.getSales());
                n.put("merchantId", d.getMerchantId());
                return n;
            }).collect(Collectors.toList())
        ).toString();
    }

    private String getMerchantReviews(Long merchantId) {
        if (merchantId == null) return "请提供商家ID。";
        List<Review> reviews = reviewRepository.findByMerchantIdOrderByCreateTimeDesc(merchantId, PageRequest.of(0, 20)).getContent();
        if (reviews.isEmpty()) return "该商家暂无评价。";
        return objectMapper.createArrayNode().addAll(
            reviews.stream().map(r -> {
                ObjectNode n = objectMapper.createObjectNode();
                n.put("rating", r.getRating());
                n.put("content", nvl(r.getContent()));
                n.put("reply", nvl(r.getReply()));
                return n;
            }).collect(Collectors.toList())
        ).toString();
    }

    private String getPlatformStats() {
        ObjectNode stats = objectMapper.createObjectNode();
        stats.put("商家总数", merchantRepository.findAll().size());
        stats.put("用户总数", userRepository.findAll().size());
        long completed = orderInfoRepository.countByStatus("COMPLETED");
        long pending = orderInfoRepository.countByStatus("PENDING");
        long delivering = orderInfoRepository.countByStatus("DELIVERING");
        stats.put("已完成订单", completed);
        stats.put("待付款订单", pending);
        stats.put("配送中订单", delivering);
        return stats.toString();
    }

    // ==================== HTTP 请求 ====================

    private Map<String, Object> buildRequestBody(List<Map<String, Object>> messages, boolean withTools) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", "deepseek-chat");
        body.put("stream", false);
        body.put("max_tokens", 800);
        body.put("messages", messages);
        if (withTools) body.put("tools", TOOLS);
        return body;
    }

    private List<Map<String, Object>> buildMessages(Long userId, String userMessage) {
        List<Map<String, Object>> messages = new ArrayList<>();
        // 系统提示
        messages.add(Map.of("role", "system", "content", (Object) SYSTEM_PROMPT));
        // 历史对话
        List<ChatMessage> history = new ArrayList<>(chatMessageRepository
            .findByUserIdOrderByCreateTimeDesc(userId, PageRequest.of(0, MAX_HISTORY)).getContent());
        Collections.reverse(history);
        for (ChatMessage msg : history) {
            messages.add(Map.of("role", "user", "content", (Object) msg.getContent()));
            messages.add(Map.of("role", "assistant", "content", (Object) msg.getReply()));
        }
        // 当前用户消息
        messages.add(Map.of("role", "user", "content", (Object) userMessage));
        return messages;
    }

    private HttpResponse<String> callApi(Map<String, Object> body) throws Exception {
        String jsonBody = objectMapper.writeValueAsString(body);
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(apiUrl))
            .timeout(Duration.ofSeconds(30))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + apiKey)
            .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
            .build();
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private Map<String, Object> jsonToMap(JsonNode node) throws Exception {
        return objectMapper.readValue(node.toString(), new TypeReference<Map<String, Object>>() {});
    }

    // ==================== 工具方法 ====================

    private Long toLong(Object val) {
        if (val == null) return null;
        if (val instanceof Number) return ((Number) val).longValue();
        try { return Long.parseLong(val.toString()); } catch (NumberFormatException e) { return null; }
    }

    private String nvl(String s) { return s == null ? "" : s; }
}
