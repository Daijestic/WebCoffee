package com.javaweb.enums;

import java.util.List;

public final class TrangThaiDonHang {
    public static final String CHO_XAC_NHAN = "CHỜ XÁC NHẬN";
    public static final String DA_XAC_NHAN = "ĐÃ XÁC NHẬN";
    public static final String DANG_GIAO = "ĐANG GIAO";
    public static final String HOAN_THANH = "HOÀN THÀNH";
    public static final String DA_HUY = "ĐÃ HỦY";

    public static final List<String> TAT_CA =
            List.of(CHO_XAC_NHAN, DA_XAC_NHAN, DANG_GIAO, HOAN_THANH, DA_HUY);

    private TrangThaiDonHang() {
    }
}
