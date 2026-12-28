package com.javaweb.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "TaiKhoan")
public class TaiKhoanEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "username", unique = true)
    private String username;

    @JsonIgnore
    @Column(name = "password")
    private String password;

    @Column(name = "enabled")
    private boolean enabled;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "TaiKhoan_Roles", joinColumns = @JoinColumn(name = "taiKhoan_id"))
    @Column(name = "role")
    private Set<String> roles;

    @OneToOne(mappedBy = "taiKhoan")
    private KhachHangEntity khachHang;

    @OneToOne(mappedBy = "taiKhoan")
    private NhanVienEntity nhanVien;
}
