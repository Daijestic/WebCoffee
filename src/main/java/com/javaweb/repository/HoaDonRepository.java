package com.javaweb.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HoaDonEntity h WHERE h.idHoaDon = ?1")
    Optional<HoaDonEntity> findByIdForUpdate(Long id);

    Optional<HoaDonEntity> findByIdHoaDonAndUserDangNhap(Long id, String dangNhap);

    Page<HoaDonEntity> findByUserDangNhap(String dangNhap, Pageable pageable);

    List<HoaDonEntity> findByUserIdUserOrderByNgayGioLapHoaDonDesc(Long idUser);

    @Query("SELECT h.trangThai, COUNT(h) FROM HoaDonEntity h GROUP BY h.trangThai")
    List<Object[]> countAllByStatus();

    long countByNgayGioLapHoaDonGreaterThanEqualAndNgayGioLapHoaDonLessThan(Date from, Date to);

    @Query("""
            SELECT CAST(h.ngayGioLapHoaDon AS LocalDate), SUM(c.donGia * c.soLuong)
            FROM ChiTietHoaDonEntity c JOIN c.hoaDon h
            WHERE h.trangThai = :status AND h.ngayGioLapHoaDon >= :from AND h.ngayGioLapHoaDon < :to
            GROUP BY CAST(h.ngayGioLapHoaDon AS LocalDate)
            ORDER BY CAST(h.ngayGioLapHoaDon AS LocalDate)
            """)
    List<Object[]> revenueByDay(@Param("status") String status, @Param("from") Date from, @Param("to") Date to);

    @Query("""
            SELECT m.idMon, m.tenMon, m.loaiMon, SUM(c.soLuong), COALESCE(SUM(c.donGia * c.soLuong), 0)
            FROM ChiTietHoaDonEntity c JOIN c.hoaDon h JOIN c.mon m
            WHERE h.trangThai = :status AND h.ngayGioLapHoaDon >= :from AND h.ngayGioLapHoaDon < :to
            GROUP BY m.idMon, m.tenMon, m.loaiMon
            ORDER BY SUM(c.soLuong) DESC, m.idMon
            """)
    List<Object[]> salesByProduct(@Param("status") String status, @Param("from") Date from, @Param("to") Date to);
}
