package com.restaurant.booking.payment;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * VNPay Sandbox v2.1.0 request builder and HMAC-SHA512 signature verifier.
 *
 * Follows VNPay's official v2.1.0 Java specification:
 * - Parameters sorted in ascending ASCII key order.
 * - Amount represented in VND * 100 as an integer string.
 * - Hash data built as sorted key=URLEncode(value, US_ASCII) joined by '&'.
 * - Signature computed with HmacSHA512 and verified in constant time.
 * - Never logs or exposes the configured hashSecret.
 */
@Component
public class VnpayClient {

    public static final String BANK_CODE_VNPAY_QR = "VNPAYQR";
    private static final DateTimeFormatter VNPAY_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final String HMAC_SHA512 = "HmacSHA512";

    private final VnpayProperties properties;

    public VnpayClient(VnpayProperties properties) {
        this.properties = properties;
    }

    public String buildPaymentUrl(Payment payment, String clientIp, Locale locale, LocalDateTime now) {
        if (!properties.isConfigured()) {
            throw new IllegalStateException("VNPay sandbox is not configured.");
        }

        TreeMap<String, String> params = new TreeMap<>();
        params.put("vnp_Version", properties.getVersion());
        params.put("vnp_Command", properties.getCommand());
        params.put("vnp_TmnCode", properties.getTmnCode());
        params.put("vnp_Amount", String.valueOf(toVnpayAmount(payment.getAmount())));
        params.put("vnp_BankCode", BANK_CODE_VNPAY_QR);
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", payment.getTransactionReference());
        params.put("vnp_OrderInfo", "Payment for order " + payment.getFoodOrder().getOrderCode());
        params.put("vnp_OrderType", properties.getOrderType());
        params.put("vnp_Locale", (locale != null && "en".equalsIgnoreCase(locale.getLanguage())) ? "en" : "vn");
        params.put("vnp_ReturnUrl", properties.getReturnUrl());
        params.put("vnp_IpAddr", sanitizeClientIp(clientIp));
        params.put("vnp_CreateDate", now.format(VNPAY_DATE_FMT));
        params.put("vnp_ExpireDate", now.plusMinutes(properties.getExpireMinutes()).format(VNPAY_DATE_FMT));

        String hashData = buildCanonicalHashData(params);
        String query = buildEncodedQueryString(params);
        String secureHash = hmacSha512(properties.getHashSecret(), hashData);

        return properties.getPaymentUrl() + "?" + query + "&vnp_SecureHash=" + secureHash;
    }

    public boolean verifySignature(Map<String, String> params) {
        if (params == null || params.isEmpty() || !StringUtils.hasText(properties.getHashSecret())) {
            return false;
        }
        String receivedHash = params.get("vnp_SecureHash");
        if (!StringUtils.hasText(receivedHash)) {
            return false;
        }

        String hashData = buildCanonicalHashData(params);
        if (!StringUtils.hasText(hashData)) {
            return false;
        }
        String expectedHash = hmacSha512(properties.getHashSecret(), hashData);
        return MessageDigest.isEqual(
                expectedHash.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8),
                receivedHash.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)
        );
    }

    public String signParameters(Map<String, String> params) {
        if (!StringUtils.hasText(properties.getHashSecret())) {
            throw new IllegalStateException("VNPay hash secret is not configured.");
        }
        return hmacSha512(properties.getHashSecret(), buildCanonicalHashData(params));
    }

    public long toVnpayAmount(BigDecimal amountVnd) {
        if (amountVnd == null || amountVnd.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Payment amount must be positive.");
        }
        return amountVnd.multiply(BigDecimal.valueOf(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    public Long parseVnpayAmount(String rawAmount) {
        if (!StringUtils.hasText(rawAmount)) {
            return null;
        }
        try {
            long value = Long.parseLong(rawAmount.trim());
            return value > 0 ? value : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    String buildCanonicalHashData(Map<String, String> rawParams) {
        TreeMap<String, String> sorted = filterAndSort(rawParams);
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sorted.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(entry.getKey())
                    .append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.US_ASCII));
        }
        return sb.toString();
    }

    private String buildEncodedQueryString(TreeMap<String, String> sortedParams) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            if (sb.length() > 0) {
                sb.append('&');
            }
            sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.US_ASCII))
                    .append('=')
                    .append(URLEncoder.encode(entry.getValue(), StandardCharsets.US_ASCII));
        }
        return sb.toString();
    }

    private TreeMap<String, String> filterAndSort(Map<String, String> rawParams) {
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> entry : rawParams.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (!StringUtils.hasText(key) || !StringUtils.hasText(value)) {
                continue;
            }
            if ("vnp_SecureHash".equals(key) || "vnp_SecureHashType".equals(key)) {
                continue;
            }
            sorted.put(key, value);
        }
        return sorted;
    }

    public String hmacSha512(String key, String data) {
        try {
            Mac hmac = Mac.getInstance(HMAC_SHA512);
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), HMAC_SHA512);
            hmac.init(secretKey);
            byte[] bytes = hmac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                hex.append(String.format("%02x", b & 0xff));
            }
            return hex.toString();
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Failed to compute HMAC-SHA512 signature.", ex);
        }
    }

    private String sanitizeClientIp(String ip) {
        if (!StringUtils.hasText(ip)) {
            return "127.0.0.1";
        }
        String first = ip.split(",")[0].trim();
        if ("0:0:0:0:0:0:0:1".equals(first) || "::1".equals(first)) {
            return "127.0.0.1";
        }
        if (first.length() <= 45 && first.matches("^[0-9a-fA-F:.]+$")) {
            return first;
        }
        return "127.0.0.1";
    }
}
