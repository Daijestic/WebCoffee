package com.javaweb.api.v1;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.javaweb.dto.reponse.HoaDonResponse;

import java.time.Instant;
import java.util.List;

/** Đơn hàng trả về cho client. itemsTotal chưa gồm phí ship, total là số tiền khách trả. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OrderView(Long id, String status, List<String> nextStatuses, String paymentMethod, Instant paidAt, Instant createdAt,
                        String receiverName, String receiverPhone, String address, String note,
                        List<Item> items, long itemsTotal, long shippingFee, long total) {

    public record Item(Long productId, String name, String size, Long price, Long quantity, String note) {
    }

    static OrderView of(HoaDonResponse order) {
        long shippingFee = order.getPhiShip() == null ? 0 : order.getPhiShip();
        return new OrderView(order.getIdHoaDon(), order.getTrangThai(), order.getTrangThaiTiepTheo(), order.getPhuongThucThanhToan(),
                toInstant(order.getNgayThanhToan()), toInstant(order.getNgayGioLapHoaDon()),
                order.getTenNguoiNhan(), order.getSdtNguoiNhan(), order.getDiaChi(), order.getGhiChu(),
                order.getProducts().stream().map(item -> new Item(item.getIdMon(), item.getTenMon(), item.getSize(),
                        item.getGiaBan(), item.getSoLuong(), item.getGhiChu())).toList(),
                order.getTongTien(), shippingFee, order.getTongTien() + shippingFee);
    }

    // java.sql.Date không hỗ trợ toInstant() nên đi qua mili giây
    private static Instant toInstant(java.util.Date date) {
        return date == null ? null : Instant.ofEpochMilli(date.getTime());
    }
}
