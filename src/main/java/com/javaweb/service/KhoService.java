package com.javaweb.service;

import com.javaweb.entity.ChiTietHoaDonEntity;
import com.javaweb.entity.CongThucEntity;
import com.javaweb.entity.HoaDonEntity;
import com.javaweb.entity.TieuHaoNguyenLieuEntity;
import com.javaweb.exception.ApplicationException;
import com.javaweb.exception.ErrorCode;
import com.javaweb.repository.CongThucRepository;
import com.javaweb.repository.NguyenLieuRepository;
import com.javaweb.repository.TieuHaoNguyenLieuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Mọi thay đổi tồn kho đi qua đây. Luôn chạy trong transaction của nghiệp vụ gọi tới,
 * nên thiếu một nguyên liệu thì toàn bộ thay đổi được hoàn lại.
 */
@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class KhoService {

    private final NguyenLieuRepository nguyenLieuRepository;
    private final CongThucRepository congThucRepository;
    private final TieuHaoNguyenLieuRepository tieuHaoRepository;

    /** Trừ nguyên liệu theo công thức. Món chưa có công thức thì không trừ. */
    public void truKho(HoaDonEntity hoaDon) {
        List<Long> idMon = hoaDon.getChiTietHoaDons().stream().map(item -> item.getId().getMonId()).distinct().toList();
        List<CongThucEntity> congThuc = congThucRepository.findByIdMonIn(idMon);

        Map<Long, Long> canDung = new TreeMap<>();
        for (ChiTietHoaDonEntity item : hoaDon.getChiTietHoaDons()) {
            for (CongThucEntity dong : congThuc) {
                if (dong.getIdMon().equals(item.getId().getMonId()) && dong.getIdSize().equals(item.getId().getSizeId())) {
                    canDung.merge(dong.getIdNguyenLieu(), dong.getSoLuong() * item.getSoLuong(), Long::sum);
                }
            }
        }
        canDung.forEach((id, soLuong) -> {
            thayDoi(id, -soLuong);
            tieuHaoRepository.save(new TieuHaoNguyenLieuEntity(hoaDon.getIdHoaDon(), id, soLuong));
        });
    }

    /** Trả lại đúng lượng đã trừ, kể cả khi công thức đã đổi sau đó. */
    public void hoanKho(HoaDonEntity hoaDon) {
        List<TieuHaoNguyenLieuEntity> daDung = tieuHaoRepository.findByIdHoaDonOrderByIdNguyenLieu(hoaDon.getIdHoaDon());
        daDung.forEach(dong -> thayDoi(dong.getIdNguyenLieu(), dong.getSoLuong()));
        tieuHaoRepository.deleteAll(daDung);
    }

    /**
     * Cộng (số dương) hoặc trừ (số âm) nhiều nguyên liệu. Xử lý theo thứ tự id tăng dần
     * để hai transaction không khóa chéo nhau.
     */
    public void dieuChinh(Map<Long, Long> thayDoiTheoNguyenLieu) {
        new TreeMap<>(thayDoiTheoNguyenLieu).forEach(this::thayDoi);
    }

    private void thayDoi(Long idNguyenLieu, long soLuong) {
        // Điều kiện "còn đủ" nằm ngay trong câu UPDATE nên hai đơn đồng thời không làm kho bị âm
        if (soLuong != 0 && nguyenLieuRepository.thayDoiSoLuong(idNguyenLieu, soLuong) == 0) {
            throw new ApplicationException(ErrorCode.OUT_OF_STOCK);
        }
    }
}
