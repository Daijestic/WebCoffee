package com.javaweb.service;

import com.javaweb.dto.reponse.UserResponse;
import com.javaweb.dto.request.PasswordChangeRequest;
import com.javaweb.dto.request.RegisterRequest;
import com.javaweb.dto.request.UserRequest;
import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface UsersService {
    UserResponse register(RegisterRequest registerRequest);
    UserResponse save(UserRequest userRequest);
    List<UserResponse> findAll();
    UserResponse findById(Long id);
    void deleteById(Long id);
    UserResponse getMyInfo();
    UserResponse update(UserRequest userRequest);
    void deleteKhachHangById(Long id);
    Page<UserResponse> findAll(Integer pageNo);
    Page<UserResponse> findAllByRole(Integer pageNo, String role);
    UserResponse findByUsername(String username);
    List<UserResponse> findAllByRole(String role);
    void changePassword(PasswordChangeRequest passwordChangeRequest);
    void updateAvatar(String username, MultipartFile multipartFile) throws IOException;
    UserResponse updateInfor(String username, UserRequest userRequest);
    Long getUserIdByUsername(String username);
}
