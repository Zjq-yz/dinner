package com.campusdelivery.repository;

import com.campusdelivery.entity.Merchant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MerchantRepository extends JpaRepository<Merchant, Long> {
    List<Merchant> findByStatus(Integer status);
    Page<Merchant> findByNameContaining(String name, Pageable pageable);
}
