-- Lượng nguyên liệu cho một phần của món theo size
CREATE TABLE CongThuc (
    ID_Mon BIGINT NOT NULL,
    ID_Size BIGINT NOT NULL,
    ID_NguyenLieu BIGINT NOT NULL,
    SoLuong BIGINT NOT NULL,
    PRIMARY KEY (ID_Mon, ID_Size, ID_NguyenLieu),
    CONSTRAINT FK_CongThuc_Mon FOREIGN KEY (ID_Mon) REFERENCES Mon (ID_Mon) ON DELETE CASCADE,
    CONSTRAINT FK_CongThuc_Size FOREIGN KEY (ID_Size) REFERENCES Size (ID_Size),
    CONSTRAINT FK_CongThuc_NguyenLieu FOREIGN KEY (ID_NguyenLieu) REFERENCES NguyenLieu (ID_NguyenLieu)
);

-- Lượng đã trừ kho cho từng đơn, để hoàn lại đúng số đó dù công thức đã đổi
CREATE TABLE TieuHaoNguyenLieu (
    ID_HoaDon BIGINT NOT NULL,
    ID_NguyenLieu BIGINT NOT NULL,
    SoLuong BIGINT NOT NULL,
    PRIMARY KEY (ID_HoaDon, ID_NguyenLieu),
    CONSTRAINT FK_TieuHao_HoaDon FOREIGN KEY (ID_HoaDon) REFERENCES HoaDon (ID_HoaDon),
    CONSTRAINT FK_TieuHao_NguyenLieu FOREIGN KEY (ID_NguyenLieu) REFERENCES NguyenLieu (ID_NguyenLieu)
);

ALTER TABLE HoaDon
    ADD COLUMN NgayThanhToan DATETIME(6),
    ADD COLUMN MaGiaoDich VARCHAR(255);

-- Đơn đã hoàn thành trước đây đều là tiền mặt đã thu; không biết giờ thu nên lấy ngày lập đơn
UPDATE HoaDon SET NgayThanhToan = NgayGioLapHoaDon WHERE TrangThai = 'HOÀN THÀNH';
