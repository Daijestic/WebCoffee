package com.javaweb.config;

import com.javaweb.entity.KhachHangEntity;
import com.javaweb.entity.NhanVienEntity;
import com.javaweb.entity.TaiKhoanEntity;
import com.javaweb.enums.Role;
import com.javaweb.repository.KhachHangRepository;
import com.javaweb.repository.NhanVienRepository;
import com.javaweb.repository.TaiKhoanRespository;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashSet;

@Configuration
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ApplicationInitConfig {

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    TaiKhoanRespository taiKhoanRespository;

    @Autowired
    NhanVienRepository nhanVienRepository;

    @Autowired
    KhachHangRepository khachHangRepository;

    // Không có mật khẩu mặc định: để trống thì không tạo tài khoản
    @Value("${app.admin.password:}")
    String adminPassword;

    @Value("${app.demo-user.password:}")
    String demoUserPassword;

    @Bean
    ApplicationRunner applicationRunner() {
        return args -> {
            if (adminPassword.isBlank()) {
                log.warn("app.admin.password is not set, skip creating admin account");
            } else if (!taiKhoanRespository.existsByUsername("admin")) {
                HashSet<String> roles = new HashSet<>();
                roles.add(Role.ADMIN.name());

                NhanVienEntity nhanVienEntity = new NhanVienEntity();
                TaiKhoanEntity taiKhoanEntity = new TaiKhoanEntity();
                taiKhoanEntity.setUsername("admin");
                taiKhoanEntity.setPassword(passwordEncoder.encode(adminPassword));
                taiKhoanEntity.setRoles(roles);
                nhanVienEntity.setTaiKhoan(taiKhoanEntity);
                nhanVienRepository.save(nhanVienEntity);
                log.info("admin account has been created");
            }
            if (!demoUserPassword.isBlank() && !taiKhoanRespository.existsByUsername("user")) {
                KhachHangEntity khachHangEntity = new KhachHangEntity();
                TaiKhoanEntity taiKhoanEntity2 = new TaiKhoanEntity();
                taiKhoanEntity2.setUsername("user");
                taiKhoanEntity2.setPassword(passwordEncoder.encode(demoUserPassword));
                HashSet<String> roles2 = new HashSet<>();
                roles2.add(Role.USER.name());
                taiKhoanEntity2.setRoles(roles2);
                khachHangEntity.setTaiKhoan(taiKhoanEntity2);
                khachHangRepository.save(khachHangEntity);
                log.info("demo user account has been created");
            }
        };
    }
}
