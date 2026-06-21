package com.campusdelivery.controller;

import com.campusdelivery.common.Result;
import com.campusdelivery.config.JwtUtil;
import com.campusdelivery.dto.ReviewCreateDTO;
import com.campusdelivery.entity.Review;
import com.campusdelivery.service.ReviewService;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/api/review")
public class ReviewController {

    private final ReviewService reviewService;
    private final JwtUtil jwtUtil;

    public ReviewController(ReviewService reviewService, JwtUtil jwtUtil) {
        this.reviewService = reviewService;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping
    public Result<Review> create(@RequestBody ReviewCreateDTO dto, HttpServletRequest request) {
        return Result.success(reviewService.createReview(jwtUtil.getUserId(request.getHeader("Authorization")), dto.getOrderId(), dto.getRating(), dto.getContent()));
    }

    @PutMapping("/{id}/reply")
    public Result<Review> reply(@PathVariable Long id, @RequestParam String reply) {
        return Result.success(reviewService.replyReview(id, reply));
    }

    @GetMapping("/merchant/{merchantId}")
    public Result<?> listByMerchant(@PathVariable Long merchantId,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        return Result.success(reviewService.listByMerchant(merchantId, PageRequest.of(page, size)));
    }
}
