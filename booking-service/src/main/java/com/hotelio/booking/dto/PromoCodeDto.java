package com.hotelio.booking.dto;

public class PromoCodeDto {
    private String code;
    private double discount;
    private boolean vipOnly;
    // getters/setters
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public double getDiscount() { return discount; }
    public void setDiscount(double discount) { this.discount = discount; }
    public boolean isVipOnly() { return vipOnly; }
    public void setVipOnly(boolean vipOnly) { this.vipOnly = vipOnly; }
}
