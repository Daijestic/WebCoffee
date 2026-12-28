package com.javaweb.converter.dto_to_entity;

import com.javaweb.enums.Role;
import com.javaweb.dto.request.UserRequest;
import com.javaweb.entity.UserEntity;
import com.javaweb.repository.UserRepository;
import com.javaweb.repository.TaiKhoanRespository;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


@Component
public class UserRequestToEntity {

    @Autowired
    ModelMapper modelMapper;

    @Autowired
    UserRepository userRepository;

    @Autowired
    TaiKhoanRespository taiKhoanRespository;

    public UserEntity userRequestToEntity(UserRequest userRequest){
        UserEntity userEntity = userRepository.findById(Long.parseLong(userRequest.getId()))
                .orElse(null);
        if (userRequest.getPassword() != null) {
            userEntity.setMatKhau(userRequest.getPassword());
        }
        userEntity.setDangNhap(userRequest.getUsername());
        // Không gửi vai trò thì giữ nguyên vai trò cũ
        if (userRequest.getRoles() != null && !userRequest.getRoles().isEmpty()) {
            userEntity.setLoaiUser(Role.parse(userRequest.getRoles().iterator().next()).name());
        }
        String avatar = userEntity.getAvatar();
        modelMapper.map(userRequest,userEntity);
        if (userRequest.getAvatar() == null) {
            userEntity.setAvatar(avatar);
        }
        return userEntity;
    }
}
