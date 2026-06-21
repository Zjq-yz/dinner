package com.campusdelivery.repository;

import com.campusdelivery.entity.DeliveryArea;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryAreaRepository extends JpaRepository<DeliveryArea, Long> {
    List<DeliveryArea> findByMerchantIdAndStatus(Long merchantId, Integer status);
}
