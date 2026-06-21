package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.config.JwtUtil;
import com.campusdelivery.entity.ChatMessage;
import com.campusdelivery.service.ChatService;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;
    private final JwtUtil jwtUtil;

    public ChatController(ChatService chatService, JwtUtil jwtUtil) {
        this.chatService = chatService;
        this.jwtUtil = jwtUtil;
    }

    @GetMapping("/welcome")
    public Result<String> welcome() {
        return Result.success(chatService.getWelcome());
    }

    @PostMapping("/send")
    public Result<String> send(@RequestBody Map<String, String> body, HttpServletRequest request) {
        Long userId = jwtUtil.getUserId(request.getHeader("Authorization"));
        return Result.success(chatService.chat(userId, body.get("content")));
    }

    @GetMapping("/history")
    public Result<List<ChatMessage>> history(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return Result.success(chatService.getHistory(jwtUtil.getUserId(request.getHeader("Authorization")), page, size));
    }
}
