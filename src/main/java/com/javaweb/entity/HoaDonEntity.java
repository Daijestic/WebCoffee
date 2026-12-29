package com.javaweb.entity;

import com.javaweb.enums.TrangThaiDonHang;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.List;
@Getter
@Setter
@Entity
@Table(name = "HoaDon")
public class HoaDonEntity {

    @Id
    @Column(name = "ID_HoaDon")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long idHoaDon;

    @Column(name = "NgayGioLapHoaDon")
    private Date ngayGioLapHoaDon;

    @Column(name = "GiamGia")
    private Long giamGia;

    @Column(name = "PhuongThucThanhToan")
    private String phuongThucThanhToan;

    @Column(name = "TrangThai")
    private String trangThai;

    @Column(name = "DiaChi")
    private String diaChi;

    @Column(name = "TenNguoiNhan")
    private String tenNguoiNhan;

    @Column(name = "SdtNguoiNhan")
    private String sdtNguoiNhan;

    @Column(name = "GhiChu")
    private String ghiChu;

    @Column(name = "PhiShip")
    private Long phiShip;

    @Column(name="HinhThuc")
    private String hinhThuc;

    @Column(name="DiemDaDung")
    private Long diemDaDung;

    // Để trống nghĩa là chưa nhận được tiền
    @Column(name = "NgayThanhToan")
    private Date ngayThanhToan;

    @Column(name = "MaGiaoDich")
    private String maGiaoDich;

    @ManyToOne
    @JoinColumn(name="ID_User")
    private UserEntity user;

    @OneToMany(mappedBy = "hoaDon", cascade = CascadeType.ALL, fetch = FetchType.EAGER, orphanRemoval = true)
    private List<ChiTietHoaDonEntity> chiTietHoaDons;

    /** Đơn đã xử lý hoặc đã nhận tiền phải được giữ lại để đối chiếu. */
    public boolean coTheXoa() {
        return ngayThanhToan == null
                && (TrangThaiDonHang.DA_HUY.equals(trangThai) || TrangThaiDonHang.CHO_XAC_NHAN.equals(trangThai));
    }
}
