package com.javaweb.api.v1;

import com.javaweb.exception.ApplicationException;
import com.javaweb.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Chuyển mọi lỗi của REST API về ApiError. Các trang web vẫn dùng GlobalExceptionHandler. */
@Slf4j
@RestControllerAdvice(basePackageClasses = ApiExceptionHandler.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ApplicationException.class)
    ResponseEntity<Object> handleApplication(ApplicationException e, WebRequest request) {
        ErrorCode error = e.getErrorCode();
        return build(error.getStatus(), error.name(), error.getMessage(), null, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> handleConflict(DataIntegrityViolationException e, WebRequest request) {
        log.warn("Vi pham rang buoc du lieu tai {}", path(request), e);
        return build(HttpStatus.CONFLICT, "CONFLICT", "Dữ liệu bị trùng hoặc đang được sử dụng!", null, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception e, WebRequest request) {
        // Chi tiết chỉ nằm trong log, không gửi cho client
        log.error("Loi khong xac dinh tai {}", path(request), e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Hệ thống gặp lỗi, vui lòng thử lại sau!", null, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers,
                                                                  HttpStatusCode status, WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getFieldErrors().forEach(error -> fields.putIfAbsent(error.getField(), error.getDefaultMessage()));
        return invalid(fields, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e, HttpHeaders headers,
                                                                            HttpStatusCode status, WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        e.getAllValidationResults().forEach(result -> result.getResolvableErrors().forEach(error ->
                fields.putIfAbsent(result.getMethodParameter().getParameterName(), error.getDefaultMessage())));
        return invalid(fields, request);
    }

    /** Các lỗi còn lại do Spring MVC phát hiện: JSON sai, thiếu tham số, sai kiểu dữ liệu... */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        HttpStatus httpStatus = HttpStatus.valueOf(status.value());
        if (httpStatus.is5xxServerError()) {
            return handleUnexpected(e, request);
        }
        return build(httpStatus, httpStatus.name(), "Yêu cầu không hợp lệ!", null, request);
    }

    private static ResponseEntity<Object> invalid(Map<String, String> fields, WebRequest request) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Dữ liệu không hợp lệ!", fields, request);
    }

    private static ResponseEntity<Object> build(HttpStatus status, String code, String message,
                                                Map<String, String> fields, WebRequest request) {
        return ResponseEntity.status(status).body(new ApiError(code, message, path(request), Instant.now(), fields));
    }

    private static String path(WebRequest request) {
        return ((ServletWebRequest) request).getRequest().getRequestURI();
    }
}
