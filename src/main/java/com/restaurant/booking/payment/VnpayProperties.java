package com.restaurant.booking.payment;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@ConfigurationProperties(prefix = "app.vnpay")
public class VnpayProperties {

    private boolean enabled = false;
    private String tmnCode = "";
    private String hashSecret = "";
    private String paymentUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    private String returnUrl = "http://localhost:8080/payments/vnpay/return";
    private String version = "2.1.0";
    private String command = "pay";
    private String orderType = "other";
    private int expireMinutes = 15;

    public boolean isConfigured() {
        return enabled
                && StringUtils.hasText(tmnCode)
                && StringUtils.hasText(hashSecret)
                && StringUtils.hasText(paymentUrl)
                && StringUtils.hasText(returnUrl);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getTmnCode() {
        return tmnCode;
    }

    public void setTmnCode(String tmnCode) {
        this.tmnCode = tmnCode != null ? tmnCode.trim() : "";
    }

    public String getHashSecret() {
        return hashSecret;
    }

    public void setHashSecret(String hashSecret) {
        this.hashSecret = hashSecret != null ? hashSecret.trim() : "";
    }

    public String getPaymentUrl() {
        return paymentUrl;
    }

    public void setPaymentUrl(String paymentUrl) {
        this.paymentUrl = paymentUrl != null ? paymentUrl.trim() : "";
    }

    public String getReturnUrl() {
        return returnUrl;
    }

    public void setReturnUrl(String returnUrl) {
        this.returnUrl = returnUrl != null ? returnUrl.trim() : "";
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public String getOrderType() {
        return orderType;
    }

    public void setOrderType(String orderType) {
        this.orderType = orderType;
    }

    public int getExpireMinutes() {
        return expireMinutes;
    }

    public void setExpireMinutes(int expireMinutes) {
        this.expireMinutes = expireMinutes;
    }

    @Override
    public String toString() {
        return "VnpayProperties{"
                + "enabled=" + enabled
                + ", tmnCode='" + (StringUtils.hasText(tmnCode) ? tmnCode : "<unset>") + '\''
                + ", hashSecret='<REDACTED>'"
                + ", paymentUrl='" + paymentUrl + '\''
                + ", returnUrl='" + returnUrl + '\''
                + ", version='" + version + '\''
                + '}';
    }
}
