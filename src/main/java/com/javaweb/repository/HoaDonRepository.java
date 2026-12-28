package com.javaweb.repository;

import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Date;
import com.javaweb.entity.HoaDonEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

public interface HoaDonRepository extends JpaRepository<HoaDonEntity, Long>, PagingAndSortingRepository<HoaDonEntity, Long> {
    @Query("""
            SELECT h FROM HoaDonEntity h
            WHERE (:status = '' OR h.trangThai = :status)
              AND (:search = '' OR LOWER(h.tenNguoiNhan) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(h.user.hoTen) LIKE LOWER(CONCAT('%', :search, '%')) OR CAST(h.idHoaDon AS string) = :search)
              AND h.ngayGioLapHoaDon >= :from AND h.ngayGioLapHoaDon < :to
              AND (:payment = '' OR h.phuongThucThanhToan = :payment)
            ORDER BY h.ngayGioLapHoaDon DESC
            """)
    Page<HoaDonEntity> filter(@Param("search") String search, @Param("status") String status, @Param("from") Date from,
                              @Param("to") Date to, @Param("payment") String payment, Pageable pageable);

    @Query("""
            SELECT h.trangThai, COUNT(h) FROM HoaDonEntity h
            WHERE (:status = '' OR h.trangThai = :status)
              AND (:search = '' OR LOWER(h.tenNguoiNhan) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(h.user.hoTen) LIKE LOWER(CONCAT('%', :search, '%')) OR CAST(h.idHoaDon AS string) = :search)
              AND h.ngayGioLapHoaDon >= :from AND h.ngayGioLapHoaDon < :to
              AND (:payment = '' OR h.phuongThucThanhToan = :payment)
            GROUP BY h.trangThai
            """)
    List<Object[]> countByStatus(@Param("search") String search, @Param("status") String status, @Param("from") Date from,
                                 @Param("to") Date to, @Param("payment") String payment);

    boolean existsByUserIdUser(Long idUser);
    List<HoaDonEntity> findByNgayGioLapHoaDonGreaterThanEqualAndNgayGioLapHoaDonLessThan(Date from, Date to);
    HoaDonEntity findByIdHoaDon(long id);
    Page<HoaDonEntity> findByTrangThai(String trangThai, Pageable pageable);
}
