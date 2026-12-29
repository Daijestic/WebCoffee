package com.javaweb.dto.reponse;

import jakarta.persistence.Column;
import lombok.*;

import java.util.Date;
import java.util.List;

@Getter
@Setter
public class HoaDonResponse {
    private Long idHoaDon;
    private Date ngayGioLapHoaDon;
    private Long giamGia;
    private String phuongThucThanhToan;
    private String trangThai;
    private String tenNguoiNhan;
    private String sdtNguoiNhan;
    private String diaChi;
    private String ghiChu;
    private Long phiShip;
    private String hinhThuc;
    private Long diemDaDung;
    private Long tongTien;
    private Long idUser;
    private String tenUser;
    private Date ngayThanhToan;
    // Các trạng thái đơn được phép chuyển tới, để giao diện không tự đoán
    private List<String> trangThaiTiepTheo;
    private boolean coTheXoa;
    private List<ChiTietHoaDonResponse> products;
}
