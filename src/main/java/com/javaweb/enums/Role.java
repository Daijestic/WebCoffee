package com.javaweb.enums;

public enum Role {
    ADMIN,
    USER,
    STAFF;

    /** Nhận cả "STAFF" lẫn "ROLE_STAFF"; ném IllegalArgumentException nếu vai trò không tồn tại. */
    public static Role parse(String value) {
        return valueOf(value.replaceFirst("^ROLE_", ""));
    }
}
