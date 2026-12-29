package com.javaweb.service.impl;

import java.util.HashMap;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import com.javaweb.exception.ErrorCode;
import com.javaweb.exception.ApplicationException;
import com.javaweb.dto.request.ChiTietXuatKhoRequest;
import com.javaweb.service.KhoService;
import com.javaweb.converter.dto_to_entity.PhieuXuatKhoDtoToEntity;
import com.javaweb.converter.entity_to_dto.PhieuXuatKhoEntityToDto;
import com.javaweb.dto.reponse.PhieuNhapKhoResponse;
import com.javaweb.dto.reponse.PhieuXuatKhoResponse;
import com.javaweb.dto.request.PhieuXuatKhoRequest;
import com.javaweb.entity.PhieuXuatKhoEntity;
import com.javaweb.repository.PhieuXuatKhoRepository;
import com.javaweb.service.PhieuNhapKhoService;
import com.javaweb.service.PhieuXuatKhoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class PhieuXuatKhoServiceImpl implements PhieuXuatKhoService {

    @Autowired
    private PhieuXuatKhoEntityToDto phieuXuatKhoEntityToDto;

    @Autowired
    private KhoService khoService;
    @Autowired
    private PhieuXuatKhoRepository phieuXuatKhoRepository;

    @Autowired
    private PhieuXuatKhoDtoToEntity phieuXuatKhoDtoToEntity;


    public PhieuXuatKhoServiceImpl(PhieuXuatKhoRepository phieuXuatKhoRepository) {
        this.phieuXuatKhoRepository = phieuXuatKhoRepository;
    }

    @Override
    public List<PhieuXuatKhoResponse> getAllPhieuXuatKho() {
        return List.of();
    }

    @Override
    public PhieuXuatKhoResponse getPhieuXuatKhoById(Long id) {
        return null;
    }

    @Override
    public void deletePhieuXuatKho(Long id) {
        phieuXuatKhoRepository.deleteById(id);
    }

    @Override
    public Page<PhieuXuatKhoResponse> findAll(Integer pageNo) {
        Pageable pageable = PageRequest.of(pageNo - 1, 13);
//        List<PhieuXuatKhoEntity> phieuXuatKhoEntityList = phieuXuatKhoRepository.findAll();
//        for (PhieuXuatKhoEntity phieuXuatKhoEntity : phieuXuatKhoEntityList) {
//            if (phieuXuatKhoEntity.getChiTietXuatKhoList().isEmpty() || phieuXuatKhoEntity.getUser() == null) {
//                phieuXuatKhoRepository.delete(phieuXuatKhoEntity);
//            }
//        }
        return phieuXuatKhoRepository.findAll(pageable)
                .map(phieuXuatKhoEntity -> {
                    return phieuXuatKhoEntityToDto.convertToDto(phieuXuatKhoEntity);
                });
    }

    @Override
    public PhieuXuatKhoResponse findById(Long id) {
        return phieuXuatKhoEntityToDto.convertToDto(phieuXuatKhoRepository.findById(id).get());
    }

    @Override
    @Transactional
    public PhieuXuatKhoResponse savePhieuXuatKho(PhieuXuatKhoRequest request) {
        // Sửa phiếu cũ thì tồn kho chỉ đổi theo phần chênh lệch so với lần lưu trước
        Map<Long, Long> thayDoi = new HashMap<>();
        if (request.getIdPhieuXuatKho() != null) {
            phieuXuatKhoRepository.findById(request.getIdPhieuXuatKho()).ifPresent(phieuCu -> phieuCu.getChiTietXuatKhoList()
                    .forEach(dong -> thayDoi.merge(dong.getNguyenLieu().getIdNguyenLieu(), dong.getSoLuong(), Long::sum)));
        }
        for (ChiTietXuatKhoRequest dong : request.getChiTietXuatKhoList()) {
            if (dong.getSoLuong() == null || dong.getSoLuong() <= 0) {
                throw new ApplicationException(ErrorCode.STOCK_QUANTITY_INVALID);
            }
            thayDoi.merge(dong.getIdNguyenLieu(), -dong.getSoLuong(), Long::sum);
        }
        PhieuXuatKhoEntity phieu = phieuXuatKhoRepository.save(phieuXuatKhoDtoToEntity.convertToEntity(request));
        khoService.dieuChinh(thayDoi);
        return phieuXuatKhoEntityToDto.convertToDto(phieu);
    }
}
