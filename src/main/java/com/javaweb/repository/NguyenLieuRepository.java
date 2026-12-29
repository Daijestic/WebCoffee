package com.javaweb.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import com.javaweb.entity.NguyenLieuEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;

public interface NguyenLieuRepository extends JpaRepository<NguyenLieuEntity, Long>, PagingAndSortingRepository<NguyenLieuEntity, Long> {
    @Modifying
    @Query("UPDATE NguyenLieuEntity n SET n.soLuong = n.soLuong + ?2 WHERE n.idNguyenLieu = ?1 AND n.soLuong + ?2 >= 0")
    int thayDoiSoLuong(Long idNguyenLieu, long thayDoi);

    NguyenLieuEntity findByTenNguyenLieu(String tenNguyenLieu);
    Boolean existsByTenNguyenLieu(String tenNguyenLieu);
    List<NguyenLieuEntity> findBySoLuongLessThanEqual(Long soLuong);
    Page<NguyenLieuEntity> findBySoLuongLessThanEqual(Long soLuong, Pageable pageable);
}
