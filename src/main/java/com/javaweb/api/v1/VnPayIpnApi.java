package com.javaweb.api.v1;

import com.javaweb.service.PaymentService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** Server VNPAY gọi vào đây để báo kết quả; xác thực bằng chữ ký chứ không bằng JWT. */
@Slf4j
@Hidden
@RestController
@RequiredArgsConstructor
public class VnPayIpnApi {

    private final PaymentService paymentService;

    @GetMapping("/api/v1/payments/vnpay/ipn")
    Map<String, String> ipn(@RequestParam Map<String, String> params) {
        try {
            PaymentService.Result result = paymentService.confirm(params);
            return Map.of("RspCode", result.code, "Message", result.message);
        } catch (RuntimeException e) {
            // Khác 00 và 02 thì VNPAY sẽ gọi lại
            log.error("Khong xu ly duoc thong bao VNPAY", e);
            return Map.of("RspCode", "99", "Message", "Unknown error");
        }
    }
}
