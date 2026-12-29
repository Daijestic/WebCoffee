package com.javaweb.service.impl;

import java.util.HashMap;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import com.javaweb.exception.ErrorCode;
import com.javaweb.exception.ApplicationException;
import com.javaweb.dto.request.ChiTietNhapKhoRequest;
import com.javaweb.service.KhoService;
import com.javaweb.converter.dto_to_entity.PhieuNhapKhoRequestToDto;
import com.javaweb.converter.entity_to_dto.PhieuNhapKhoEntiryToDto;
import com.javaweb.dto.reponse.PhieuNhapKhoResponse;
import com.javaweb.dto.request.PhieuNhapKhoRequest;
import com.javaweb.entity.PhieuNhapKhoEntity;
import com.javaweb.repository.PhieuNhapKhoRepository;
import com.javaweb.service.PhieuNhapKhoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class PhieuNhapKhoServiceImpl implements PhieuNhapKhoService {

    @Autowired
    private KhoService khoService;
    @Autowired
    private PhieuNhapKhoRepository phieuNhapKhoRepository;

    @Autowired
    private PhieuNhapKhoEntiryToDto phieuNhapKhoEntiryToDto;

    @Autowired
    private PhieuNhapKhoRequestToDto phieuNhapKhoRequestToDto;

    @Override
    @Transactional
    public PhieuNhapKhoResponse savePhieuNhapKho(PhieuNhapKhoRequest request) {
        // Sửa phiếu cũ thì tồn kho chỉ đổi theo phần chênh lệch so với lần lưu trước
        Map<Long, Long> thayDoi = new HashMap<>();
        if (request.getIdPhieuNhapKho() != null) {
            phieuNhapKhoRepository.findById(request.getIdPhieuNhapKho()).ifPresent(phieuCu -> phieuCu.getChiTietNhapKhoList()
                    .forEach(dong -> thayDoi.merge(dong.getIdNguyenLieu().getIdNguyenLieu(), -dong.getSoLuong(), Long::sum)));
        }
        for (ChiTietNhapKhoRequest dong : request.getChiTietNhapKhoList()) {
            if (dong.getSoLuong() == null || dong.getSoLuong() <= 0) {
                throw new ApplicationException(ErrorCode.STOCK_QUANTITY_INVALID);
            }
            thayDoi.merge(dong.getIdNguyenLieu(), dong.getSoLuong(), Long::sum);
        }
        PhieuNhapKhoEntity phieu = phieuNhapKhoRepository.save(phieuNhapKhoRequestToDto.toPhieuNhapKhoEntity(request));
        khoService.dieuChinh(thayDoi);
        return phieuNhapKhoEntiryToDto.convertToDto(phieu);
    }

    @Override
    public List<PhieuNhapKhoResponse> getAllPhieuNhapKho() {
        return List.of();
    }

    @Override
    public PhieuNhapKhoResponse getPhieuNhapKhoById(Long id) {
        return null;
    }

    @Override
    public void deletePhieuNhapKho(Long id) {
        phieuNhapKhoRepository.deleteById(id);
    }

    @Override
    public List<PhieuNhapKhoResponse> searchPhieuNhapKho(String keyword) {
        return List.of();
    }

    @Override
    public List<PhieuNhapKhoResponse> getPhieuNhapKhoByDate(Date startDate, Date endDate) {
        return List.of();
    }

    @Override
    public Page<PhieuNhapKhoResponse> findAll(Integer pageNo) {
        Pageable pageable = PageRequest.of(pageNo - 1, 13);
        return phieuNhapKhoRepository.findAll(pageable)
                .map(phieuNhapKhoEntity -> {
                    return phieuNhapKhoEntiryToDto.convertToDto(phieuNhapKhoEntity);
                });
    }

    @Override
    public PhieuNhapKhoResponse findByIdPhieuNhapKho(Long idPhieuNhapKho) {
        return phieuNhapKhoRepository.findById(idPhieuNhapKho)
                .map(phieuNhapKhoEntity -> {
                    return phieuNhapKhoEntiryToDto.convertToDto(phieuNhapKhoEntity);
                }).get();
    }
}
