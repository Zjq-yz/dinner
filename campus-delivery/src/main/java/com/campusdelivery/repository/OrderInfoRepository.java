package com.campusdelivery.repository;

import com.campusdelivery.entity.OrderInfo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderInfoRepository extends JpaRepository<OrderInfo, Long> {
    Optional<OrderInfo> findByOrderNo(String orderNo);
    Page<OrderInfo> findByUserIdOrderByCreateTimeDesc(Long userId, Pageable pageable);
    Page<OrderInfo> findByMerchantIdOrderByCreateTimeDesc(Long merchantId, Pageable pageable);
    Page<OrderInfo> findByRiderIdOrderByCreateTimeDesc(Long riderId, Pageable pageable);
    Page<OrderInfo> findByStatusOrderByCreateTimeDesc(String status, Pageable pageable);
    long countByStatus(String status);
}
