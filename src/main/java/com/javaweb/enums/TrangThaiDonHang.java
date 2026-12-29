package com.javaweb.enums;

import java.util.List;
import java.util.Map;

public final class TrangThaiDonHang {
    public static final String CHO_XAC_NHAN = "CHỜ XÁC NHẬN";
    public static final String DA_XAC_NHAN = "ĐÃ XÁC NHẬN";
    public static final String DANG_GIAO = "ĐANG GIAO";
    public static final String HOAN_THANH = "HOÀN THÀNH";
    public static final String DA_HUY = "ĐÃ HỦY";

    public static final List<String> TAT_CA =
            List.of(CHO_XAC_NHAN, DA_XAC_NHAN, DANG_GIAO, HOAN_THANH, DA_HUY);

    private static final Map<String, List<String>> TIEP_THEO = Map.of(
            CHO_XAC_NHAN, List.of(DA_XAC_NHAN, DA_HUY),
            DA_XAC_NHAN, List.of(DANG_GIAO, DA_HUY),
            DANG_GIAO, List.of(HOAN_THANH, DA_HUY));

    private TrangThaiDonHang() {
    }

    /** Các trạng thái được phép chuyển tới; đơn đã hoàn thành hoặc đã hủy không đổi được nữa. */
    public static List<String> tiepTheo(String hienTai) {
        return hienTai == null ? List.of() : TIEP_THEO.getOrDefault(hienTai, List.of());
    }
}
