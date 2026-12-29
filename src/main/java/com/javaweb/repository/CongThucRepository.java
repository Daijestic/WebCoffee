package com.javaweb.repository;

import com.javaweb.entity.CongThucEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface CongThucRepository extends JpaRepository<CongThucEntity, CongThucEntity.Key> {
    List<CongThucEntity> findByIdMonIn(Collection<Long> idMon);

    List<CongThucEntity> findByIdMonAndIdSizeOrderByIdNguyenLieu(Long idMon, Long idSize);

    boolean existsByIdNguyenLieu(Long idNguyenLieu);

    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM CongThucEntity c WHERE c.idMon = ?1 AND c.idSize = ?2")
    void deleteRecipe(Long idMon, Long idSize);
}
