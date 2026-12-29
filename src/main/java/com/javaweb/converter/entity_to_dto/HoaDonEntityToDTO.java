package com.javaweb.converter.entity_to_dto;

import com.javaweb.enums.TrangThaiDonHang;
import com.javaweb.dto.reponse.ChiTietHoaDonResponse;
import com.javaweb.dto.reponse.HoaDonResponse;
import com.javaweb.entity.ChiTietHoaDonEntity;
import com.javaweb.entity.HoaDonEntity;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class HoaDonEntityToDTO {

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private ChiTietHoaDonEntityToDTO chiTietHoaDonEntityToDTO;

    public HoaDonResponse convert(HoaDonEntity hoaDonEntity) {
        HoaDonResponse hoaDonResponse = new HoaDonResponse();
        hoaDonResponse.setNgayGioLapHoaDon(hoaDonEntity.getNgayGioLapHoaDon());
        hoaDonResponse.setDiemDaDung(hoaDonEntity.getDiemDaDung());
        hoaDonResponse.setGiamGia(hoaDonEntity.getGiamGia());
        hoaDonResponse.setTenNguoiNhan(hoaDonEntity.getTenNguoiNhan());
        hoaDonResponse.setSdtNguoiNhan(hoaDonEntity.getSdtNguoiNhan());
        hoaDonResponse.setDiaChi(hoaDonEntity.getDiaChi());
        hoaDonResponse.setGhiChu(hoaDonEntity.getGhiChu());
        hoaDonResponse.setPhiShip(hoaDonEntity.getPhiShip());
        hoaDonResponse.setPhuongThucThanhToan(hoaDonEntity.getPhuongThucThanhToan());
        hoaDonResponse.setTrangThai(hoaDonEntity.getTrangThai());
        hoaDonResponse.setHinhThuc(hoaDonEntity.getHinhThuc());

        List<ChiTietHoaDonResponse> chiTietHoaDonResponses = new ArrayList<>();
        Long sum = 0L;
        if (hoaDonEntity != null && hoaDonEntity.getChiTietHoaDons() != null) {
            List<ChiTietHoaDonEntity> chiTietHoaDonEntities = hoaDonEntity.getChiTietHoaDons();
            for (ChiTietHoaDonEntity chiTietHoaDonEntity : chiTietHoaDonEntities) {
                ChiTietHoaDonResponse chiTietHoaDonResponse = chiTietHoaDonEntityToDTO.converter(chiTietHoaDonEntity);
                sum += chiTietHoaDonResponse.getGiaBan() * chiTietHoaDonResponse.getSoLuong();
                chiTietHoaDonResponses.add(chiTietHoaDonResponse);
            }
        }
        hoaDonResponse.setTenUser(hoaDonEntity.getUser().getHoTen());
        hoaDonResponse.setIdUser(hoaDonEntity.getUser().getIdUser());
        hoaDonResponse.setTongTien(sum);
        hoaDonResponse.setNgayThanhToan(hoaDonEntity.getNgayThanhToan());
        hoaDonResponse.setTrangThaiTiepTheo(TrangThaiDonHang.tiepTheo(hoaDonEntity.getTrangThai()));
        hoaDonResponse.setCoTheXoa(hoaDonEntity.coTheXoa());
        hoaDonResponse.setIdHoaDon(hoaDonEntity.getIdHoaDon());
        hoaDonResponse.setProducts(chiTietHoaDonResponses);
        return hoaDonResponse;
    }
}
