package com.javaweb.repository;

import org.springframework.data.jpa.repository.Modifying;
import com.javaweb.entity.ChiTietGioHangEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChiTietGioHangRepository extends JpaRepository<ChiTietGioHangEntity, ChiTietGioHangEntity.ChiTietGioHangId> {
    @Modifying
    @Query("DELETE FROM ChiTietGioHangEntity c WHERE c.id.userId = ?1")
    void deleteAllByUserId(Long userId);

    List<ChiTietGioHangEntity> findByIdUserId(Long userId);

    Optional<ChiTietGioHangEntity> findByIdMonIdAndIdSizeIdAndIdUserId(Long monId, Long sizeId, Long userId);
}



