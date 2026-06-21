package com.campusdelivery.repository;

import com.campusdelivery.entity.Rider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RiderRepository extends JpaRepository<Rider, Long> {
    Optional<Rider> findByUserId(Long userId);
    Optional<Rider> findByUserIdAndStatus(Long userId, String status);
}
