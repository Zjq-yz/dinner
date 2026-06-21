package com.campusdelivery.repository;

import com.campusdelivery.entity.Dish;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface DishRepository extends JpaRepository<Dish, Long> {
    List<Dish> findByMerchantIdAndStatus(Long merchantId, Integer status);
    Page<Dish> findByMerchantIdAndStatus(Long merchantId, Integer status, Pageable pageable);
    List<Dish> findByCategoryIdAndStatus(Long categoryId, Integer status);
    Page<Dish> findByNameContainingAndStatus(String name, Integer status, Pageable pageable);

    @Modifying
    @Transactional
    void deleteByMerchantId(Long merchantId);
}
