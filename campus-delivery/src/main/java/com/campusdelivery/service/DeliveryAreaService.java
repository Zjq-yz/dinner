package com.campusdelivery.service;

import com.campusdelivery.entity.DeliveryArea;
import com.campusdelivery.repository.DeliveryAreaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeliveryAreaService {

    private final DeliveryAreaRepository deliveryAreaRepository;

    public DeliveryAreaService(DeliveryAreaRepository deliveryAreaRepository) {
        this.deliveryAreaRepository = deliveryAreaRepository;
    }

    public List<DeliveryArea> listByMerchant(Long merchantId) {
        return deliveryAreaRepository.findByMerchantIdAndStatus(merchantId, 1);
    }

    public List<DeliveryArea> listAllByMerchant(Long merchantId) {
        return deliveryAreaRepository.findByMerchantIdAndStatus(merchantId, 1);
    }

    public DeliveryArea add(DeliveryArea area) {
        return deliveryAreaRepository.save(area);
    }

    public DeliveryArea update(Long id, DeliveryArea data) {
        DeliveryArea area = deliveryAreaRepository.findById(id).orElseThrow();
        if (data.getAreaName() != null) area.setAreaName(data.getAreaName());
        if (data.getStatus() != null) area.setStatus(data.getStatus());
        return deliveryAreaRepository.save(area);
    }

    public void delete(Long id) {
        deliveryAreaRepository.deleteById(id);
    }
}
