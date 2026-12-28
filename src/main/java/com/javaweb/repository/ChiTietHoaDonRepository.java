package com.javaweb.repository;

import com.javaweb.entity.ChiTietHoaDonEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChiTietHoaDonRepository extends JpaRepository<ChiTietHoaDonEntity, ChiTietHoaDonEntity.ChiTietHoaDonId> {
    boolean existsByIdMonId(Long monId);
}
