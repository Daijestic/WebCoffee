package com.javaweb.repository;

import com.javaweb.entity.RefreshTokenEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Date;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, Long> {
    Optional<RefreshTokenEntity> findByMaBam(String maBam);

    // Kiểm tra và thu hồi trong một câu lệnh: hai request cùng token chỉ một request nhận kết quả 1
    @Modifying(clearAutomatically = true)
    @Query("UPDATE RefreshTokenEntity t SET t.thuHoiLuc = ?2 WHERE t.maBam = ?1 AND t.thuHoiLuc IS NULL AND t.hetHan > ?2")
    int consume(String maBam, Date now);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE RefreshTokenEntity t SET t.thuHoiLuc = ?2 WHERE t.phienDangNhap = ?1 AND t.thuHoiLuc IS NULL")
    void revokeSession(String phienDangNhap, Date now);

    @Modifying
    @Query("UPDATE RefreshTokenEntity t SET t.thuHoiLuc = ?2 WHERE t.idUser = ?1 AND t.thuHoiLuc IS NULL")
    void revokeAllOfUser(Long idUser, Date now);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity t WHERE t.idUser = ?1 AND t.hetHan < ?2")
    void deleteExpiredOfUser(Long idUser, Date now);

    @Modifying
    @Query("DELETE FROM RefreshTokenEntity t WHERE t.idUser = ?1")
    void deleteAllOfUser(Long idUser);
}
