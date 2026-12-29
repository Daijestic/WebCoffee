package com.javaweb.repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import java.util.Date;
import com.javaweb.entity.UserEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long>, PagingAndSortingRepository<UserEntity, Long> {
    Optional<UserEntity> findByIdUser(Long aLong);
    void deleteByIdUser(Long id);
    boolean existsByIdUser(Long id);
    Optional<UserEntity> findByEmail(String email);
    Page<UserEntity> findAllByLoaiUser(String role, Pageable pageable);
    long countByLoaiUserAndNgayTaoGreaterThanEqualAndNgayTaoLessThan(String loaiUser, Date from, Date to);

    // Khóa dòng user để hai request đặt hàng đồng thời không tạo hai đơn từ một giỏ
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserEntity u WHERE u.dangNhap = ?1")
    Optional<UserEntity> findByDangNhapForUpdate(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM UserEntity u WHERE u.idUser = ?1")
    Optional<UserEntity> findByIdForUpdate(Long id);

    Optional<UserEntity> findByDangNhap(String username);
    List<UserEntity> findAllByLoaiUser(String role);
}
