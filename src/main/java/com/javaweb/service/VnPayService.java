package com.javaweb.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Tạo đường dẫn thanh toán và kiểm tra chữ ký theo tài liệu VNPAY 2.1.0.
 * Chỉ bật khi đã cấu hình mã website và chuỗi bí mật.
 */
@Service
public class VnPayService {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final String tmnCode;
    private final String hashSecret;
    private final String payUrl;
    private final String returnUrl;

    public VnPayService(@Value("${app.vnpay.tmn-code:}") String tmnCode,
                        @Value("${app.vnpay.hash-secret:}") String hashSecret,
                        @Value("${app.vnpay.pay-url:https://sandbox.vnpayment.vn/paymentv2/vpcpay.html}") String payUrl,
                        @Value("${app.vnpay.return-url:http://localhost:8081/vnpay-return}") String returnUrl) {
        this.tmnCode = tmnCode;
        this.hashSecret = hashSecret;
        this.payUrl = payUrl;
        this.returnUrl = returnUrl;
    }

    public boolean isEnabled() {
        return !tmnCode.isBlank() && !hashSecret.isBlank();
    }

    public String createPaymentUrl(long orderId, long amountVnd, String clientIp) {
        ZonedDateTime now = ZonedDateTime.now(ZONE);
        Map<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", tmnCode);
        params.put("vnp_Amount", String.valueOf(amountVnd * 100));
        params.put("vnp_CurrCode", "VND");
        // Mỗi lần thanh toán cần một mã riêng, nên thêm thời điểm vào sau mã đơn
        params.put("vnp_TxnRef", orderId + "T" + now.toInstant().toEpochMilli());
        params.put("vnp_OrderInfo", "Thanh toan don hang " + orderId);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", returnUrl);
        params.put("vnp_IpAddr", clientIp);
        params.put("vnp_CreateDate", now.format(TIME));
        params.put("vnp_ExpireDate", now.plusMinutes(15).format(TIME));
        return payUrl + "?" + query(params) + "&vnp_SecureHash=" + sign(params);
    }

    public boolean hasValidSignature(Map<String, String> params) {
        String received = params.get("vnp_SecureHash");
        if (!isEnabled() || received == null) {
            return false;
        }
        Map<String, String> signed = new TreeMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith("vnp_") && !key.equals("vnp_SecureHash") && !key.equals("vnp_SecureHashType")
                    && !value.isEmpty()) {
                signed.put(key, value);
            }
        });
        return MessageDigest.isEqual(sign(signed).getBytes(StandardCharsets.UTF_8),
                received.toLowerCase().getBytes(StandardCharsets.UTF_8));
    }

    /** Mã đơn nằm trong vnp_TxnRef; trả về -1 nếu sai định dạng. */
    public static long orderIdOf(String txnRef) {
        return txnRef != null && txnRef.matches("\\d{1,18}T\\d+") ? Long.parseLong(txnRef.split("T")[0]) : -1;
    }

    String sign(Map<String, String> params) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(hashSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return HexFormat.of().formatHex(mac.doFinal(query(new TreeMap<>(params)).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String query(Map<String, String> sortedParams) {
        return sortedParams.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }
}
