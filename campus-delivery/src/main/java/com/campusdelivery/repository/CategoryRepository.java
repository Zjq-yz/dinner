package com.campusdelivery.repository;

import com.campusdelivery.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    List<Category> findByMerchantIdOrderBySortOrderAsc(Long merchantId);

    @Modifying
    @Transactional
    void deleteByMerchantId(Long merchantId);
}
