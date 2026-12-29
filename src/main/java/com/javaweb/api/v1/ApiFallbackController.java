package com.javaweb.api.v1;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Đường dẫn API không tồn tại trả JSON 404 thay vì trang lỗi HTML. */
@Hidden
@RestController
public class ApiFallbackController {

    @RequestMapping("/api/v1/**")
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ApiError notFound(HttpServletRequest request) {
        return ApiError.of("NOT_FOUND", "Không tìm thấy đường dẫn này!", request.getRequestURI());
    }
}
