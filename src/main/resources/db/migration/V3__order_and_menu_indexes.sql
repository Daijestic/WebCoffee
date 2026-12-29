-- Báo cáo và danh sách đơn lọc theo trạng thái rồi khoảng ngày
CREATE INDEX IDX_HoaDon_TrangThai_Ngay ON HoaDon (TrangThai, NgayGioLapHoaDon);
CREATE INDEX IDX_HoaDon_Ngay ON HoaDon (NgayGioLapHoaDon);
-- Thực đơn lọc theo loại món
CREATE INDEX IDX_Mon_LoaiMon ON Mon (LoaiMon);
