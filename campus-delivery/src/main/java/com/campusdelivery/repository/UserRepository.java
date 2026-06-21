package com.campusdelivery.repository;

import com.campusdelivery.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByOpenid(String openid);
    boolean existsByOpenid(String openid);
    List<User> findByNicknameContaining(String nickname);
    Optional<User> findByPhone(String phone);
}
