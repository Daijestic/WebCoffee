package com.javaweb.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dữ liệu khách tự đăng ký. Cố ý không có id, roles, diemTichLuy
 * để client không thể tự gán các giá trị này.
 */
@Getter
@Setter
public class RegisterRequest {
    private String hoTen;
    private String gioiTinh;
    private String diaChi;
    private String sdt;
    private String email;
    @NotNull(message = "USERNAME_INVALID")
    @Size(min = 5, message = "USERNAME_INVALID")
    private String username;
    @NotNull(message = "PASSWORD_INVALID")
    @Size(min = 8, message = "PASSWORD_INVALID")
    private String password;
}
