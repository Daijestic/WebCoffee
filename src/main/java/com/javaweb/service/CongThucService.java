package com.javaweb.service;

import com.javaweb.entity.CongThucEntity;
import com.javaweb.entity.GiaMonSizeEntity;
import com.javaweb.exception.ApplicationException;
import com.javaweb.exception.ErrorCode;
import com.javaweb.repository.CongThucRepository;
import com.javaweb.repository.GiaMonSizeRepository;
import com.javaweb.repository.NguyenLieuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CongThucService {

    private final CongThucRepository congThucRepository;
    private final GiaMonSizeRepository giaMonSizeRepository;
    private final NguyenLieuRepository nguyenLieuRepository;

    @Transactional(readOnly = true)
    public List<CongThucEntity> get(Long idMon, Long idSize) {
        requireMonSize(idMon, idSize);
        return congThucRepository.findByIdMonAndIdSizeOrderByIdNguyenLieu(idMon, idSize);
    }

    /** Thay toàn bộ công thức của món theo size. */
    @Transactional
    public List<CongThucEntity> replace(Long idMon, Long idSize, Map<Long, Long> soLuongTheoNguyenLieu) {
        requireMonSize(idMon, idSize);
        if (nguyenLieuRepository.findAllById(soLuongTheoNguyenLieu.keySet()).size() != soLuongTheoNguyenLieu.size()) {
            throw new ApplicationException(ErrorCode.INGREDIENT_NOT_EXIST);
        }
        congThucRepository.deleteRecipe(idMon, idSize);
        congThucRepository.saveAll(soLuongTheoNguyenLieu.entrySet().stream()
                .map(dong -> new CongThucEntity(idMon, idSize, dong.getKey(), dong.getValue()))
                .toList());
        return get(idMon, idSize);
    }

    private void requireMonSize(Long idMon, Long idSize) {
        if (!giaMonSizeRepository.existsById(new GiaMonSizeEntity.GiaMonSizeId(idMon, idSize))) {
            throw new ApplicationException(ErrorCode.MON_NOT_EXIST);
        }
    }
}
