package com.campusdelivery.repository;

import com.campusdelivery.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    Page<Review> findByMerchantIdOrderByCreateTimeDesc(Long merchantId, Pageable pageable);
    Optional<Review> findByOrderId(Long orderId);
}
