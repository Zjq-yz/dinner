package com.campusdelivery.service;

import com.campusdelivery.common.BusinessException;
import com.campusdelivery.entity.*;
import com.campusdelivery.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderInfoRepository orderInfoRepository;
    private final OrderService orderService;

    public ReviewService(ReviewRepository reviewRepository, OrderInfoRepository orderInfoRepository,
                         OrderService orderService) {
        this.reviewRepository = reviewRepository;
        this.orderInfoRepository = orderInfoRepository;
        this.orderService = orderService;
    }

    @Transactional
    public Review createReview(Long userId, Long orderId, Integer rating, String content) {
        if (reviewRepository.findByOrderId(orderId).isPresent()) {
            throw new BusinessException("该订单已评价");
        }
        OrderInfo order = orderService.getById(orderId);
        if (!order.getUserId().equals(userId)) {
            throw new BusinessException("只能评价自己的订单");
        }
        if (!"COMPLETED".equals(order.getStatus())) {
            throw new BusinessException("只能评价已完成的订单");
        }

        Review review = new Review();
        review.setOrderId(orderId);
        review.setUserId(userId);
        review.setMerchantId(order.getMerchantId());
        review.setRating(rating);
        review.setContent(content);
        return reviewRepository.save(review);
    }

    @Transactional
    public Review replyReview(Long reviewId, String reply) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new BusinessException("评价不存在"));
        review.setReply(reply);
        return reviewRepository.save(review);
    }

    public Page<Review> listByMerchant(Long merchantId, Pageable pageable) {
        return reviewRepository.findByMerchantIdOrderByCreateTimeDesc(merchantId, pageable);
    }
}
