package com.javaweb.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@Entity
@Table(name = "RefreshToken")
public class RefreshTokenEntity {
    @Id
    @Column(name = "ID_RefreshToken")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // SHA-256 của token; không bao giờ lưu token gốc
    @Column(name = "MaBam", nullable = false, unique = true, columnDefinition = "CHAR(64)")
    private String maBam;

    // Các token đổi từ cùng một lần đăng nhập dùng chung giá trị này
    @Column(name = "PhienDangNhap", nullable = false, columnDefinition = "CHAR(36)")
    private String phienDangNhap;

    @Column(name = "ID_User", nullable = false)
    private Long idUser;

    @Column(name = "HetHan", nullable = false)
    private Date hetHan;

    @Column(name = "ThuHoiLuc")
    private Date thuHoiLuc;
}
