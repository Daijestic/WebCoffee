package com.javaweb.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(1001, "Lỗi chưa phân loại!", HttpStatus.INTERNAL_SERVER_ERROR),
    USERNAME_INVALID(1003, "Tên đăng nhập tối thiểu 5 ký tự!"),
    PASSWORD_INVALID(1004, "Mật khẩu ít nhất 8 ký tự!"),
    USER_EXIST(1005, "Tên đăng nhập đã tồn tại!", HttpStatus.CONFLICT),
    INVALID_KEY(1006, "Tham chiếu sai key ở phẩn INVALID!"),
    USER_NOT_EXIST(1007, "Tên đăng nhập không tồn tại!", HttpStatus.UNAUTHORIZED),
    CLIENT_NOT_EXIST(1008, "Người dùng không tồn tại!", HttpStatus.NOT_FOUND),
    UNAUTHENTICATED(1009, "Sai mật khẩu!", HttpStatus.UNAUTHORIZED),
    FILE_IS_EMPTY(1010, "File rỗng!"),
    TENLOAIMON_NOT_EXIST(1011, "Không tồn tại loại món!", HttpStatus.NOT_FOUND),
    MON_NOT_EXIST(1012, "Không tồn tại món!", HttpStatus.NOT_FOUND),
    PASSWORD_NOT_MATCH(1013, "Mật khẩu cũ không chính xác!"),
    FILE_TYPE_INVALID(1014, "Chỉ chấp nhận ảnh jpg, jpeg, png, webp, gif!"),
    CART_EMPTY(1015, "Giỏ hàng đang trống!"),
    DELIVERY_INFO_INVALID(1016, "Vui lòng nhập đủ họ tên, số điện thoại và địa chỉ!"),
    PAYMENT_METHOD_INVALID(1017, "Phương thức thanh toán không được hỗ trợ!"),
    PRICE_NOT_EXIST(1018, "Món trong giỏ chưa có giá cho size đã chọn!"),
    ORDER_NOT_EXIST(1019, "Đơn hàng không tồn tại!", HttpStatus.NOT_FOUND),
    ORDER_STATUS_INVALID(1020, "Trạng thái đơn hàng không hợp lệ!"),
    MON_HAS_ORDER(1021, "Món đã có trong đơn hàng, không thể xóa!", HttpStatus.CONFLICT),
    USER_HAS_ORDER(1022, "Người dùng đã có đơn hàng, không thể xóa!", HttpStatus.CONFLICT),
    INVALID_CREDENTIALS(1023, "Sai tên đăng nhập hoặc mật khẩu!", HttpStatus.UNAUTHORIZED),
    INVALID_REFRESH_TOKEN(1024, "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại!", HttpStatus.UNAUTHORIZED),
    QUANTITY_INVALID(1025, "Số lượng mỗi món phải từ 1 đến 99!"),
    CART_ITEM_NOT_EXIST(1026, "Món không có trong giỏ hàng!", HttpStatus.NOT_FOUND),
    ORDER_STATUS_TRANSITION_INVALID(1027, "Không thể chuyển đơn hàng sang trạng thái này!", HttpStatus.CONFLICT),
    ORDER_UNPAID(1028, "Đơn hàng chưa được thanh toán qua VNPAY!", HttpStatus.CONFLICT),
    ORDER_NOT_PAYABLE(1029, "Đơn hàng này không thể thanh toán online!", HttpStatus.CONFLICT),
    ORDER_NOT_DELETABLE(1030, "Chỉ xóa được đơn chưa thanh toán đang chờ xác nhận hoặc đã hủy!", HttpStatus.CONFLICT),
    OUT_OF_STOCK(1031, "Không đủ nguyên liệu trong kho!", HttpStatus.CONFLICT),
    INGREDIENT_NOT_EXIST(1032, "Nguyên liệu không tồn tại!", HttpStatus.NOT_FOUND),
    INGREDIENT_IN_USE(1033, "Nguyên liệu đang được dùng trong công thức hoặc đơn hàng, không thể xóa!", HttpStatus.CONFLICT),
    STOCK_QUANTITY_INVALID(1034, "Số lượng nguyên liệu phải lớn hơn 0!");

    private final int code;
    private final String message;
    private final HttpStatus status;

    ErrorCode(int code, String message) {
        this(code, message, HttpStatus.BAD_REQUEST);
    }

    /** status chỉ dùng cho REST API; các trang web vẫn nhận 400. */
    ErrorCode(int code, String message, HttpStatus status) {
        this.code = code;
        this.message = message;
        this.status = status;
    }
}
