package com.campusdelivery.service;

import com.campusdelivery.repository.*;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class StatisticsService {

    private final UserRepository userRepository;
    private final MerchantRepository merchantRepository;
    private final OrderInfoRepository orderInfoRepository;
    private final RiderRepository riderRepository;

    public StatisticsService(UserRepository userRepository, MerchantRepository merchantRepository,
                             OrderInfoRepository orderInfoRepository, RiderRepository riderRepository) {
        this.userRepository = userRepository;
        this.merchantRepository = merchantRepository;
        this.orderInfoRepository = orderInfoRepository;
        this.riderRepository = riderRepository;
    }

    public Map<String, Object> getDashboard() {
        Map<String, Object> data = new HashMap<>();
        data.put("userCount", userRepository.count());
        data.put("merchantCount", merchantRepository.count());
        data.put("riderCount", riderRepository.count());
        data.put("pendingOrders", orderInfoRepository.countByStatus("PENDING"));
        data.put("deliveringOrders", orderInfoRepository.countByStatus("DELIVERING"));
        data.put("completedOrders", orderInfoRepository.countByStatus("COMPLETED"));
        return data;
    }
}
