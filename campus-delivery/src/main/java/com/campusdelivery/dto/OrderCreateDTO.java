package com.campusdelivery.dto;

import java.math.BigDecimal;

public class OrderCreateDTO {
    private Long merchantId;
    private Long addressId;
    private BigDecimal deliveryFee;
    private String remark;

    public Long getMerchantId() { return merchantId; }
    public void setMerchantId(Long merchantId) { this.merchantId = merchantId; }
    public Long getAddressId() { return addressId; }
    public void setAddressId(Long addressId) { this.addressId = addressId; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public void setDeliveryFee(BigDecimal deliveryFee) { this.deliveryFee = deliveryFee; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
