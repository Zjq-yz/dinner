package com.campusdelivery.service;

import com.campusdelivery.common.BusinessException;
import com.campusdelivery.entity.*;
import com.campusdelivery.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OrderService {

    private final OrderInfoRepository orderInfoRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartService cartService;
    private final DishRepository dishRepository;
    private final MerchantRepository merchantRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public OrderService(OrderInfoRepository orderInfoRepository, OrderItemRepository orderItemRepository,
                        CartService cartService, DishRepository dishRepository,
                        MerchantRepository merchantRepository, AddressRepository addressRepository,
                        UserRepository userRepository) {
        this.orderInfoRepository = orderInfoRepository;
        this.orderItemRepository = orderItemRepository;
        this.cartService = cartService;
        this.dishRepository = dishRepository;
        this.merchantRepository = merchantRepository;
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public OrderInfo createOrder(Long userId, Long merchantId, Long addressId, BigDecimal deliveryFee, String remark) {
        List<CartItem> cartItems = cartService.getCartItems(userId);
        if (cartItems.isEmpty()) {
            throw new BusinessException("购物车为空");
        }

        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new BusinessException("商家不存在"));

        String orderNo = generateOrderNo();
        OrderInfo order = new OrderInfo();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setMerchantId(merchantId);
        order.setAddressId(addressId);
        order.setDeliveryFee(deliveryFee != null ? deliveryFee : BigDecimal.ZERO);
        order.setRemark(remark);
        order.setStatus("PENDING");

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem ci : cartItems) {
            Dish dish = dishRepository.findById(ci.getDishId())
                    .orElseThrow(() -> new BusinessException("菜品不存在"));
            if (dish.getStock() < ci.getQuantity()) {
                throw new BusinessException("菜品 [" + dish.getName() + "] 库存不足");
            }
            // 扣库存
            dish.setStock(dish.getStock() - ci.getQuantity());
            dish.setSales(dish.getSales() + ci.getQuantity());
            dishRepository.save(dish);

            OrderItem oi = new OrderItem();
            oi.setDishId(dish.getId());
            oi.setDishName(dish.getName());
            oi.setDishImage(dish.getImage());
            oi.setPrice(dish.getPrice());
            oi.setQuantity(ci.getQuantity());
            orderItems.add(oi);
            totalAmount = totalAmount.add(dish.getPrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }

        totalAmount = totalAmount.add(order.getDeliveryFee());
        order.setTotalAmount(totalAmount);
        order = orderInfoRepository.save(order);

        for (OrderItem oi : orderItems) {
            oi.setOrderId(order.getId());
            orderItemRepository.save(oi);
        }

        cartService.clear(userId);
        return order;
    }

    @Transactional
    public OrderInfo payOrder(Long orderId) {
        OrderInfo order = orderInfoRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("订单不存在"));
        if (!"PENDING".equals(order.getStatus())) {
            throw new BusinessException("订单状态不允许支付");
        }
        order.setStatus("PAID");
        order.setPayTime(LocalDateTime.now());
        return orderInfoRepository.save(order);
    }

    @Transactional
    public OrderInfo updateStatus(Long orderId, String status) {
        OrderInfo order = orderInfoRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("订单不存在"));
        order.setStatus(status);
        if ("DELIVERING".equals(status)) order.setDeliverTime(LocalDateTime.now());
        if ("COMPLETED".equals(status)) order.setCompleteTime(LocalDateTime.now());
        return orderInfoRepository.save(order);
    }

    @Transactional
    public OrderInfo assignRider(Long orderId, Long riderId) {
        OrderInfo order = orderInfoRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("订单不存在"));
        order.setRiderId(riderId);
        order.setStatus("DELIVERING");
        order.setDeliverTime(LocalDateTime.now());
        return orderInfoRepository.save(order);
    }

    public OrderInfo getByOrderNo(String orderNo) {
        return orderInfoRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException("订单不存在"));
    }

    public OrderInfo getById(Long orderId) {
        return orderInfoRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("订单不存在"));
    }

    public Page<OrderInfo> listByUser(Long userId, Pageable pageable) {
        return orderInfoRepository.findByUserIdOrderByCreateTimeDesc(userId, pageable);
    }

    public Page<OrderInfo> listByMerchant(Long merchantId, Pageable pageable) {
        return orderInfoRepository.findByMerchantIdOrderByCreateTimeDesc(merchantId, pageable);
    }

    public Page<OrderInfo> listByRider(Long riderId, Pageable pageable) {
        return orderInfoRepository.findByRiderIdOrderByCreateTimeDesc(riderId, pageable);
    }

    public Page<Map<String, Object>> listAll(Pageable pageable) {
        Page<OrderInfo> page = orderInfoRepository.findAll(pageable);
        return page.map(order -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", order.getId());
            map.put("orderNo", order.getOrderNo());
            map.put("userId", order.getUserId());
            map.put("merchantId", order.getMerchantId());
            map.put("addressId", order.getAddressId());
            map.put("riderId", order.getRiderId());
            map.put("totalAmount", order.getTotalAmount());
            map.put("deliveryFee", order.getDeliveryFee());
            map.put("status", order.getStatus());
            map.put("remark", order.getRemark());
            map.put("createTime", order.getCreateTime());
            map.put("payTime", order.getPayTime());
            map.put("completeTime", order.getCompleteTime());
            Map<String, Object> user = new HashMap<>();
            userRepository.findById(order.getUserId()).ifPresent(u -> {
                user.put("nickname", u.getNickname());
                user.put("phone", u.getPhone());
            });
            map.put("user", user);
            return map;
        });
    }

    public List<OrderItem> getOrderItems(Long orderId) {
        return orderItemRepository.findByOrderId(orderId);
    }

    public Map<String, Object> getOrderDetail(Long orderId) {
        OrderInfo order = getById(orderId);
        List<OrderItem> items = getOrderItems(orderId);
        Address address = null;
        if (order.getAddressId() != null) {
            address = addressRepository.findById(order.getAddressId()).orElse(null);
        }
        Map<String, Object> detail = new HashMap<>();
        detail.put("order", order);
        detail.put("items", items);
        detail.put("address", address);
        return detail;
    }

    public long countByStatus(String status) {
        return orderInfoRepository.countByStatus(status);
    }

    private String generateOrderNo() {
        return System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
