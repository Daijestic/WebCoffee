package com.javaweb.repository;

import com.javaweb.entity.TieuHaoNguyenLieuEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TieuHaoNguyenLieuRepository extends JpaRepository<TieuHaoNguyenLieuEntity, TieuHaoNguyenLieuEntity.Key> {
    List<TieuHaoNguyenLieuEntity> findByIdHoaDonOrderByIdNguyenLieu(Long idHoaDon);

    boolean existsByIdNguyenLieu(Long idNguyenLieu);
}
