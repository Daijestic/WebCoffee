package com.javaweb.service.impl;

import com.javaweb.custom.CustomUserDetails;
import com.javaweb.entity.UserEntity;
import com.javaweb.repository.TaiKhoanRespository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private TaiKhoanRespository taiKhoanRespository;
    
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public CustomUserDetailsService(@Lazy PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }
    
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserEntity taiKhoanEntity = taiKhoanRespository.findByDangNhap(username).orElseThrow(
                () -> new UsernameNotFoundException(username));
        Collection<GrantedAuthority> grantedAuthoritySet = new HashSet<>();
        // Kiểm tra và cập nhật mật khẩu nếu chưa được mã hóa
        String password = taiKhoanEntity.getMatKhau();
        // Tài khoản đăng nhập bằng Google/Facebook không có mật khẩu
        if (password != null && !password.startsWith("$2a$") && !password.startsWith("$2b$") && !password.startsWith("$2y$")) {
            // Mật khẩu chưa mã hóa, thực hiện mã hóa và cập nhật
            String encodedPassword = passwordEncoder.encode(password);
            taiKhoanEntity.setMatKhau(encodedPassword);
            taiKhoanRespository.save(taiKhoanEntity);
        }
        grantedAuthoritySet.add(new SimpleGrantedAuthority("ROLE_" + taiKhoanEntity.getLoaiUser()));
        return new CustomUserDetails(taiKhoanEntity, grantedAuthoritySet);
    }
}