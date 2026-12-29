package com.javaweb.api.v1;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/** Định dạng lỗi chung của REST API. fields chỉ có khi dữ liệu gửi lên sai. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String code, String message, String path, Instant timestamp, Map<String, String> fields) {

    public static ApiError of(String code, String message, String path) {
        return new ApiError(code, message, path, Instant.now(), null);
    }
}
