package com.javaweb.exception;

import lombok.Getter;
import lombok.Setter;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(1001, "Lỗi chưa phân loại!"),
    USERNAME_INVALID(1003, "Tên đăng nhập tối thiểu 5 ký tự!"),
    PASSWORD_INVALID(1004, "Mật khẩu ít nhất 8 ký tự!"),
    USER_EXIST(1005, "Tên đăng nhập đã tồn tại!"),
    INVALID_KEY(1006, "Tham chiếu sai key ở phẩn INVALID!"),
    USER_NOT_EXIST(1007, "Tên đăng nhập không tồn tại!"),
    CLIENT_NOT_EXIST(1008, "Người dùng không tồn tại!"),
    UNAUTHENTICATED(1009, "Sai mật khẩu!"),
    FILE_IS_EMPTY(1010, "File rỗng!"),
    TENLOAIMON_NOT_EXIST(1011, "Không tồn tại loại món!"),
    MON_NOT_EXIST(1012, "Không tồn tại món!"),
    PASSWORD_NOT_MATCH(1013, "Mật khẩu cũ không chính xác!"),
    FILE_TYPE_INVALID(1014, "Chỉ chấp nhận ảnh jpg, jpeg, png, webp, gif!"),
    CART_EMPTY(1015, "Giỏ hàng đang trống!"),
    DELIVERY_INFO_INVALID(1016, "Vui lòng nhập đủ họ tên, số điện thoại và địa chỉ!"),
    PAYMENT_METHOD_INVALID(1017, "Hiện chỉ hỗ trợ thanh toán khi nhận hàng!"),
    PRICE_NOT_EXIST(1018, "Món trong giỏ chưa có giá cho size đã chọn!"),
    ORDER_NOT_EXIST(1019, "Đơn hàng không tồn tại!"),
    ORDER_STATUS_INVALID(1020, "Trạng thái đơn hàng không hợp lệ!"),
    MON_HAS_ORDER(1021, "Món đã có trong đơn hàng, không thể xóa!"),
    USER_HAS_ORDER(1022, "Người dùng đã có đơn hàng, không thể xóa!");

    private int code;
    private String message;
    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

}
