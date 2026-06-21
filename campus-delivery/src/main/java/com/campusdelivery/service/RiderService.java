package com.campusdelivery.service;

import com.campusdelivery.common.BusinessException;
import com.campusdelivery.entity.*;
import com.campusdelivery.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class RiderService {

    private final RiderRepository riderRepository;
    private final OrderInfoRepository orderInfoRepository;

    public RiderService(RiderRepository riderRepository,
                        OrderInfoRepository orderInfoRepository) {
        this.riderRepository = riderRepository;
        this.orderInfoRepository = orderInfoRepository;
    }

    @Transactional
    public Rider registerRider(Long userId, String realName, String phone) {
        if (riderRepository.findByUserId(userId).isPresent()) {
            throw new BusinessException("该用户已是骑手");
        }
        Rider rider = new Rider();
        rider.setUserId(userId);
        rider.setRealName(realName);
        rider.setPhone(phone);
        return riderRepository.save(rider);
    }

    public Page<Rider> list(Pageable pageable) {
        return riderRepository.findAll(pageable);
    }

    public Rider getByUserId(Long userId) {
        return riderRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("骑手不存在"));
    }

    @Transactional
    public void updateStatus(Long userId, String status) {
        Rider rider = getByUserId(userId);
        rider.setStatus(status);
        riderRepository.save(rider);
    }

    public Page<OrderInfo> getMyOrders(Long riderId, Pageable pageable) {
        return orderInfoRepository.findByRiderIdOrderByCreateTimeDesc(riderId, pageable);
    }

    public Map<String, Object> getRiderStats(Long riderId) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalOrders", orderInfoRepository.findByRiderIdOrderByCreateTimeDesc(riderId, Pageable.unpaged()).getTotalElements());
        long completedCount = orderInfoRepository.findByRiderIdOrderByCreateTimeDesc(riderId, Pageable.unpaged())
                .stream().filter(o -> "COMPLETED".equals(o.getStatus())).count();
        stats.put("completedOrders", completedCount);
        return stats;
    }
}
