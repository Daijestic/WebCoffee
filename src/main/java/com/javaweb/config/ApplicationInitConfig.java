package com.javaweb.config;

import com.javaweb.entity.UserEntity;
import com.javaweb.enums.Role;
import com.javaweb.repository.UserRepository;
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
    UserRepository userRepository;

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
            } else if (!taiKhoanRespository.existsByDangNhap("admin")) {

                UserEntity userEntity = new UserEntity();
                userEntity.setDangNhap("admin");
                userEntity.setMatKhau(passwordEncoder.encode(adminPassword));
                userEntity.setLoaiUser(Role.ADMIN.name()); // Đảm bảo không null
                userRepository.save(userEntity);
                log.info("admin account has been created");
            }
            if (!demoUserPassword.isBlank() && !taiKhoanRespository.existsByDangNhap("user")) {
                
                UserEntity userEntity = new UserEntity();
                userEntity.setDangNhap("user");
                userEntity.setMatKhau(passwordEncoder.encode(demoUserPassword));
                userEntity.setLoaiUser(Role.USER.name()); // Đảm bảo không null
                userRepository.save(userEntity);
                log.info("demo user account has been created");
            }
        };
    }
}