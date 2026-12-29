package com.javaweb.converter.entity_to_dto;

import com.javaweb.dto.reponse.UserResponse;
import com.javaweb.entity.UserEntity;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


@Component
public class UserEntityToDTO {

    @Autowired
    private ModelMapper modelMapper;

    /** Không kèm lịch sử đơn hàng: hàm này chạy ở hầu hết các trang, nơi cần đơn hàng phải tự lấy. */
    public UserResponse UserEntityToDTO(UserEntity userEntity) {
        UserResponse userResponse = modelMapper.map(userEntity, UserResponse.class);
        userResponse.setUsername(userEntity.getDangNhap());
        userResponse.setRole(userEntity.getLoaiUser());

        userResponse.setAvatar(userEntity.getAvatar() == null ? null : "/images/" + userEntity.getAvatar());
        return userResponse;
    }
}
