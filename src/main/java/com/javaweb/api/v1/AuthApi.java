package com.javaweb.api.v1;

import com.javaweb.dto.reponse.UserResponse;
import com.javaweb.dto.request.RegisterRequest;
import com.javaweb.service.TokenService;
import com.javaweb.service.UsersService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "Đăng ký, đăng nhập và quản lý token")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthApi {

    public record LoginRequest(@NotBlank(message = "Không được để trống") String username,
                               @NotBlank(message = "Không được để trống") String password) {
    }

    public record RefreshRequest(@NotBlank(message = "Không được để trống") String refreshToken) {
    }

    // BCrypt chỉ dùng 72 byte đầu nên chặn mật khẩu dài hơn
    public record NewUser(@NotNull(message = "Từ 5 đến 50 ký tự") @Size(min = 5, max = 50, message = "Từ 5 đến 50 ký tự") String username,
                          @NotNull(message = "Từ 8 đến 72 ký tự") @Size(min = 8, max = 72, message = "Từ 8 đến 72 ký tự") String password,
                          @NotBlank(message = "Không được để trống") @Size(max = 100, message = "Tối đa 100 ký tự") String fullName,
                          @Email(message = "Email không hợp lệ") @Size(max = 255, message = "Tối đa 255 ký tự") String email,
                          @Size(max = 20, message = "Tối đa 20 ký tự") String phone,
                          @Size(max = 255, message = "Tối đa 255 ký tự") String address) {
    }

    public record User(Long id, String username, String fullName, String email) {
    }

    private final TokenService tokenService;
    private final UsersService usersService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    User register(@Valid @RequestBody NewUser body) {
        RegisterRequest request = new RegisterRequest();
        request.setUsername(body.username());
        request.setPassword(body.password());
        request.setHoTen(body.fullName());
        request.setEmail(body.email());
        request.setSdt(body.phone());
        request.setDiaChi(body.address());
        UserResponse user = usersService.register(request);
        return new User(user.getId(), user.getUsername(), user.getHoTen(), user.getEmail());
    }

    @PostMapping("/login")
    TokenService.Tokens login(@Valid @RequestBody LoginRequest body) {
        return tokenService.login(body.username(), body.password());
    }

    @Operation(description = "Mỗi refresh token chỉ dùng một lần. Dùng lại token cũ sẽ thu hồi cả phiên đăng nhập.")
    @PostMapping("/refresh")
    TokenService.Tokens refresh(@Valid @RequestBody RefreshRequest body) {
        return tokenService.refresh(body.refreshToken());
    }

    @Operation(description = "Thu hồi refresh token của phiên. Access token đã cấp vẫn dùng được đến khi hết hạn (tối đa 15 phút).")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody RefreshRequest body) {
        tokenService.logout(body.refreshToken());
    }
}
