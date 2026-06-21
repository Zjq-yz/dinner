package com.campusdelivery.service;

import com.campusdelivery.common.BusinessException;
import com.campusdelivery.entity.Address;
import com.campusdelivery.repository.AddressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AddressService {

    private final AddressRepository addressRepository;

    public AddressService(AddressRepository addressRepository) { this.addressRepository = addressRepository; }

    public List<Address> listByUserId(Long userId) {
        return addressRepository.findByUserId(userId);
    }

    public Address getById(Long id) {
        return addressRepository.findById(id)
                .orElseThrow(() -> new BusinessException("地址不存在"));
    }

    @Transactional
    public Address add(Address address) {
        List<Address> list = addressRepository.findByUserId(address.getUserId());
        if (list.isEmpty()) {
            address.setIsDefault(1);
        }
        return addressRepository.save(address);
    }

    @Transactional
    public Address update(Long id, Address data) {
        Address address = getById(id);
        if (data.getContactName() != null) address.setContactName(data.getContactName());
        if (data.getContactPhone() != null) address.setContactPhone(data.getContactPhone());
        if (data.getProvince() != null) address.setProvince(data.getProvince());
        if (data.getCity() != null) address.setCity(data.getCity());
        if (data.getDistrict() != null) address.setDistrict(data.getDistrict());
        if (data.getDetail() != null) address.setDetail(data.getDetail());
        return addressRepository.save(address);
    }

    @Transactional
    public void setDefault(Long userId, Long id) {
        Address def = addressRepository.findByUserIdAndIsDefault(userId, 1);
        if (def != null) { def.setIsDefault(0); addressRepository.save(def); }
        Address addr = getById(id);
        addr.setIsDefault(1);
        addressRepository.save(addr);
    }

    public void delete(Long id) {
        addressRepository.deleteById(id);
    }

    public Address getDefault(Long userId) {
        return addressRepository.findByUserIdAndIsDefault(userId, 1);
    }
}
