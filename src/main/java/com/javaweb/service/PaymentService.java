package com.javaweb.service;

import com.javaweb.entity.HoaDonEntity;
import com.javaweb.enums.PhuongThucThanhToan;
import com.javaweb.enums.TrangThaiDonHang;
import com.javaweb.exception.ApplicationException;
import com.javaweb.exception.ErrorCode;
import com.javaweb.repository.HoaDonRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    /** Kết quả xử lý một thông báo thanh toán; mã trả về theo quy ước của VNPAY. */
    public enum Result {
        SUCCESS("00", "Confirm Success"),
        PAYMENT_FAILED("00", "Confirm Success"),
        ORDER_NOT_FOUND("01", "Order not Found"),
        ALREADY_CONFIRMED("02", "Order already confirmed"),
        INVALID_AMOUNT("04", "Invalid Amount"),
        INVALID_SIGNATURE("97", "Invalid Checksum");

        public final String code;
        public final String message;

        Result(String code, String message) {
            this.code = code;
            this.message = message;
        }
    }

    private final HoaDonRepository hoaDonRepository;
    private final VnPayService vnPayService;

    @Transactional(readOnly = true)
    public String createPaymentUrl(String username, Long orderId, String clientIp) {
        HoaDonEntity order = hoaDonRepository.findByIdHoaDonAndUserDangNhap(orderId, username)
                .orElseThrow(() -> new ApplicationException(ErrorCode.ORDER_NOT_EXIST));
        if (!vnPayService.isEnabled() || !PhuongThucThanhToan.VNPAY.equals(order.getPhuongThucThanhToan())
                || order.getNgayThanhToan() != null || !TrangThaiDonHang.CHO_XAC_NHAN.equals(order.getTrangThai())) {
            throw new ApplicationException(ErrorCode.ORDER_NOT_PAYABLE);
        }
        return vnPayService.createPaymentUrl(order.getIdHoaDon(), total(order), clientIp);
    }

    /**
     * Xử lý thông báo từ VNPAY. VNPAY có thể gửi lại nhiều lần nên phải cho cùng kết quả:
     * dòng đơn hàng bị khóa và đơn đã thanh toán thì không ghi lại.
     */
    @Transactional
    public Result confirm(Map<String, String> params) {
        if (!vnPayService.hasValidSignature(params)) {
            return Result.INVALID_SIGNATURE;
        }
        Optional<HoaDonEntity> found = hoaDonRepository.findByIdForUpdate(VnPayService.orderIdOf(params.get("vnp_TxnRef")))
                .filter(order -> PhuongThucThanhToan.VNPAY.equals(order.getPhuongThucThanhToan()));
        if (found.isEmpty()) {
            return Result.ORDER_NOT_FOUND;
        }
        HoaDonEntity order = found.get();
        if (!String.valueOf(total(order) * 100).equals(params.get("vnp_Amount"))) {
            return Result.INVALID_AMOUNT;
        }
        boolean paid = "00".equals(params.get("vnp_ResponseCode")) && "00".equals(params.get("vnp_TransactionStatus"));
        String transactionNo = params.get("vnp_TransactionNo");
        if (order.getNgayThanhToan() != null) {
            if (paid && !String.valueOf(transactionNo).equals(order.getMaGiaoDich())) {
                log.warn("Don {} bi thanh toan hai lan, can hoan tien giao dich {}", order.getIdHoaDon(), transactionNo);
            }
            return Result.ALREADY_CONFIRMED;
        }
        if (!paid) {
            return Result.PAYMENT_FAILED;
        }
        order.setNgayThanhToan(new Date());
        order.setMaGiaoDich(transactionNo);
        if (TrangThaiDonHang.DA_HUY.equals(order.getTrangThai())) {
            log.warn("Don {} da huy nhung vua duoc thanh toan, can hoan tien", order.getIdHoaDon());
        }
        return Result.SUCCESS;
    }

    private static long total(HoaDonEntity order) {
        long items = order.getChiTietHoaDons().stream()
                .mapToLong(item -> item.getDonGia() * item.getSoLuong())
                .sum();
        return items + (order.getPhiShip() == null ? 0 : order.getPhiShip());
    }
}
