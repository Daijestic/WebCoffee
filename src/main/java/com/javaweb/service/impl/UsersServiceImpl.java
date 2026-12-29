package com.javaweb.service.impl;

import com.javaweb.repository.RefreshTokenRepository;
import com.javaweb.dto.request.RegisterRequest;
import com.javaweb.converter.dto_to_entity.UserRequestToEntity;
import com.javaweb.converter.entity_to_dto.UserEntityToDTO;
import com.javaweb.dto.reponse.UserResponse;
import com.javaweb.dto.request.PasswordChangeRequest;
import com.javaweb.dto.request.UserRequest;
import com.javaweb.entity.UserEntity;
import com.javaweb.enums.Role;
import com.javaweb.exception.ApplicationException;
import com.javaweb.exception.ErrorCode;
import com.javaweb.model.FileUploads;
import com.javaweb.repository.*;
import com.javaweb.service.UsersService;
import jakarta.transaction.Transactional;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

import static org.modelmapper.Converters.Collection.map;

@Service
public class UsersServiceImpl implements UsersService {

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TaiKhoanRespository taiKhoanRespository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    public UsersServiceImpl(@Lazy PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }


    @Autowired
    private UserEntityToDTO userEntityToDTO;

    @Autowired
    private UserRequestToEntity userRequestToEntity;

    @Autowired
    private FileUploads fileUploads;

    @Autowired
    private HoaDonRepository hoaDonRepository;
    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Override
    public UserResponse register(RegisterRequest registerRequest) {
        UserRequest userRequest = new UserRequest();
        userRequest.setHoTen(registerRequest.getHoTen());
        userRequest.setGioiTinh(registerRequest.getGioiTinh());
        userRequest.setDiaChi(registerRequest.getDiaChi());
        userRequest.setSdt(registerRequest.getSdt());
        userRequest.setEmail(registerRequest.getEmail());
        userRequest.setUsername(registerRequest.getUsername());
        userRequest.setPassword(registerRequest.getPassword());
        userRequest.setRoles(Set.of(Role.USER.name()));
        return save(userRequest);
    }

    @Override
    public UserResponse save(UserRequest userRequest) {
        if (taiKhoanRespository.existsByDangNhap(userRequest.getUsername())) {
            throw new ApplicationException(ErrorCode.USER_EXIST);
        }

        UserEntity userEntity = modelMapper.map(userRequest, UserEntity.class);

        userEntity.setMatKhau(passwordEncoder.encode(userRequest.getPassword()));
        userEntity.setDangNhap(userRequest.getUsername());
        Set<String> roles = userRequest.getRoles();
        userEntity.setLoaiUser(roles == null || roles.isEmpty() ? Role.USER.name() : Role.parse(roles.iterator().next()).name());
        userEntity.setNgayTao(new Date());

        userRepository.save(userEntity);

        return userEntityToDTO.UserEntityToDTO(userEntity);
    }

    @Override
    public List<UserResponse> findAll() {
        List<UserEntity> userEntities = userRepository.findAll();
        List<UserResponse> userResponses = new ArrayList<>();
        for (UserEntity userEntity : userEntities) {
            UserResponse userResponse = userEntityToDTO.UserEntityToDTO(userEntity);
            Set<String> roles = new HashSet<>();
            roles.add(userResponse.getRole());
            userResponse.setRoles(roles);
            userResponses.add(userResponse);
        }
        return userResponses;
    }

    @Override
    public UserResponse findById(Long id) {
        return userEntityToDTO.UserEntityToDTO(userRepository.findById(id).
                orElseThrow(() -> new ApplicationException(ErrorCode.CLIENT_NOT_EXIST)));
    }

    @Override
    public void deleteById(Long id) {
        if (userRepository.existsById(id)) {
            deleteKhachHangById(id);
        } else {
            throw new ApplicationException(ErrorCode.CLIENT_NOT_EXIST);
        }
    }

    @Override
    public UserResponse getMyInfo() {
        var context = SecurityContextHolder.getContext();
        String username = context.getAuthentication().getName();
        UserEntity userEntity = taiKhoanRespository.findByDangNhap(username).orElseThrow(
                () -> new ApplicationException(ErrorCode.USER_NOT_EXIST)
        );
        return userEntityToDTO.UserEntityToDTO(userEntity);
    }

    @Override
    @Transactional
    public UserResponse update(UserRequest userRequest) {
        // Bỏ trống mật khẩu khi sửa = giữ mật khẩu cũ
        String password = userRequest.getPassword();
        userRequest.setPassword(password == null || password.isBlank() ? null : passwordEncoder.encode(password));
        UserEntity userEntity = userRequestToEntity.userRequestToEntity(userRequest);
        if (userRequest.getPassword() != null) {
            refreshTokenRepository.revokeAllOfUser(userEntity.getIdUser(), new Date());
        }
        return userEntityToDTO.UserEntityToDTO(userRepository.save(userEntity));
    }

    @Override
    @Transactional
    public void deleteKhachHangById(Long id) {
        // Quan hệ cascade ALL sẽ xóa luôn lịch sử đơn hàng nếu không chặn
        if (hoaDonRepository.existsByUserIdUser(id)) {
            throw new ApplicationException(ErrorCode.USER_HAS_ORDER);
        }
        refreshTokenRepository.deleteAllOfUser(id);
        userRepository.deleteById(id);
    }

    @Override
    public Page<UserResponse> findAll(Integer pageNo) {

        Pageable pageable = PageRequest.of(pageNo - 1, 13);

        return this.userRepository.findAll(pageable)
                .map(userEntity -> {
                    UserResponse userResponse = userEntityToDTO.UserEntityToDTO(userEntity);
                    Set<String> roles = new HashSet<>();
                    roles.add(userResponse.getRole());
                    userResponse.setRoles(roles);
                    return userResponse;
                });
    }

    @Override
    public Page<UserResponse> findAllByRole(Integer pageNo, String role) {
        Pageable pageable = PageRequest.of(pageNo - 1, 13);
        return this.userRepository.findAllByLoaiUser(role, pageable)
                .map(userEntity -> {
                    UserResponse userResponse = userEntityToDTO.UserEntityToDTO(userEntity);
                    Set<String> roles = new HashSet<>();
                    roles.add(userResponse.getRole());
                    userResponse.setRoles(roles);
                    return userResponse;
                });
    }

    @Override
    public UserResponse findByUsername(String username) {
        return userRepository.findByDangNhap(username)
                .map(userEntity -> {
                    UserResponse userResponse = userEntityToDTO.UserEntityToDTO(userEntity);
                    Set<String> roles = new HashSet<>();
                    roles.add(userResponse.getRole());
                    userResponse.setRoles(roles);
                    return userResponse;
                }).orElseThrow(() -> new ApplicationException(ErrorCode.USER_NOT_EXIST));
    }

    @Override
    public List<UserResponse> findAllByRole(String role) {
        return userRepository.findAllByLoaiUser(role)
                .stream()
                .map(userEntity -> {
                    UserResponse userResponse = userEntityToDTO.UserEntityToDTO(userEntity);
                    Set<String> roles = new HashSet<>();
                    roles.add(userResponse.getRole());
                    userResponse.setRoles(roles);
                    return userResponse;
                }).toList();
    }

    @Override
    @Transactional
    public void changePassword(PasswordChangeRequest passwordChangeRequest) {
        UserEntity userEntity = userRepository.findByDangNhapForUpdate(passwordChangeRequest.getUsername())
                .orElseThrow(() -> new ApplicationException(ErrorCode.USER_NOT_EXIST));
        if (!passwordEncoder.matches(passwordChangeRequest.getCurrentPassword(), userEntity.getMatKhau())) {
            throw new ApplicationException(ErrorCode.PASSWORD_NOT_MATCH);
        }
        userEntity.setMatKhau(passwordEncoder.encode(passwordChangeRequest.getNewPassword()));
        userRepository.save(userEntity);
        // Người giữ token cũ phải đăng nhập lại bằng mật khẩu mới
        refreshTokenRepository.revokeAllOfUser(userEntity.getIdUser(), new Date());
    }

    @Override
    public Long getUserIdByUsername(String username) {
        Optional<UserEntity> userOptional = userRepository.findByDangNhap(username);
        return userOptional.isPresent() ? userOptional.get().getIdUser() : null;
    }
    @Override
    public void updateAvatar(String username, MultipartFile multipartFile) throws IOException {
        UserEntity userEntity = userRepository.findByDangNhap(username)
                .orElseThrow(() -> new ApplicationException(ErrorCode.USER_NOT_EXIST));
        if (multipartFile != null && !multipartFile.isEmpty()) {
            userEntity.setAvatar(fileUploads.fileUpload(multipartFile));
        }
        userRepository.save(userEntity);
    }

    @Override
    public UserResponse updateInfor(String username, UserRequest userRequest) {
        UserEntity userEntity = userRepository.findByDangNhap(username)
                .orElseThrow(() -> new ApplicationException(ErrorCode.USER_NOT_EXIST));
        userEntity.setHoTen(userRequest.getHoTen());
        userEntity.setEmail(userRequest.getEmail());
        userEntity.setDiaChi(userRequest.getDiaChi());
        userEntity.setSdt(userRequest.getSdt());
        userEntity.setEmail(userRequest.getEmail());
        userEntity.setGioiTinh(userRequest.getGioiTinh());
        return userEntityToDTO.UserEntityToDTO(userRepository.save(userEntity));
    }
}