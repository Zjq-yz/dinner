package com.campusdelivery.service;

import com.campusdelivery.common.BusinessException;
import com.campusdelivery.config.JwtUtil;
import com.campusdelivery.entity.User;
import com.campusdelivery.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final SmsService smsService;

    public UserService(UserRepository userRepository, JwtUtil jwtUtil, SmsService smsService) {
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.smsService = smsService;
    }

    public String login(String code) {
        // 万能管理员登录码：输入 admin 直接以管理员身份登录
        if ("admin".equals(code)) {
            String adminOpenid = "admin_openid";
            User admin = userRepository.findByOpenid(adminOpenid).orElseGet(() -> {
                User u = new User();
                u.setOpenid(adminOpenid);
                u.setNickname("管理员");
                u.setRole("ADMIN");
                return userRepository.save(u);
            });
            // 确保管理员角色不被覆盖
            if (!"ADMIN".equals(admin.getRole())) {
                admin.setRole("ADMIN");
                admin.setNickname("管理员");
                userRepository.save(admin);
            }
            return jwtUtil.generateToken(admin.getId(), admin.getOpenid(), admin.getRole());
        }
        // 先尝试直接用code作为openid查找（支持测试数据预置用户如 test_openid_004）
        Optional<User> byCode = userRepository.findByOpenid(code);
        if (byCode.isPresent()) {
            User user = byCode.get();
            return jwtUtil.generateToken(user.getId(), user.getOpenid(), user.getRole());
        }
        // 简化版：使用code作为模拟openid，实际应用需调用微信API换取openid
        String openid = "wx_" + code + "_" + UUID.randomUUID().toString().substring(0, 8);
        User user = userRepository.findByOpenid(openid).orElseGet(() -> {
            User newUser = new User();
            newUser.setOpenid(openid);
            newUser.setNickname("用户" + System.currentTimeMillis() % 10000);
            newUser.setRole("USER");
            return userRepository.save(newUser);
        });
        return jwtUtil.generateToken(user.getId(), user.getOpenid(), user.getRole());
    }

    public void sendSmsCode(String phone) {
        smsService.sendCode(phone);
    }

    // 管理员手机号（课设用，直接配置）
    private static final java.util.Set<String> ADMIN_PHONES = java.util.Set.of("18071201031");

    public String smsLogin(String phone, String code) {
        if (!smsService.verifyCode(phone, code)) {
            throw new BusinessException("验证码错误或已过期");
        }
        // 用手机号作为openid，查找或创建用户
        return userRepository.findByOpenid("phone_" + phone)
                .map(user -> {
                    // 确保管理员手机号始终拥有ADMIN角色
                    if (ADMIN_PHONES.contains(phone) && !"ADMIN".equals(user.getRole())) {
                        user.setRole("ADMIN");
                        userRepository.save(user);
                    }
                    return jwtUtil.generateToken(user.getId(), user.getOpenid(), user.getRole());
                })
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setOpenid("phone_" + phone);
                    newUser.setPhone(phone);
                    newUser.setNickname("用户" + phone.substring(phone.length() - 4));
                    newUser.setRole(ADMIN_PHONES.contains(phone) ? "ADMIN" : "USER");
                    User saved = userRepository.save(newUser);
                    return jwtUtil.generateToken(saved.getId(), saved.getOpenid(), saved.getRole());
                });
    }

    public User getUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("用户不存在"));
    }

    public User updateUser(Long userId, User updateData) {
        User user = getUserById(userId);
        if (updateData.getNickname() != null) user.setNickname(updateData.getNickname());
        if (updateData.getPhone() != null) user.setPhone(updateData.getPhone());
        if (updateData.getAvatar() != null) user.setAvatar(updateData.getAvatar());
        return userRepository.save(user);
    }

    public Page<User> listUsers(Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public void updateRole(Long userId, String role) {
        User user = getUserById(userId);
        user.setRole(role);
        userRepository.save(user);
    }

    public void updateStatus(Long userId, Integer status) {
        User user = getUserById(userId);
        user.setStatus(status);
        userRepository.save(user);
    }

    public User getCurrentUser(String token) {
        Long userId = jwtUtil.getUserId(token);
        return getUserById(userId);
    }
}
