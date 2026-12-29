CREATE TABLE CaLamViec (
    ID_Ca BIGINT NOT NULL AUTO_INCREMENT,
    GioRa DATETIME(6),
    GioVao DATETIME(6),
    PRIMARY KEY (ID_Ca)
);

CREATE TABLE Mon (
    ID_Mon BIGINT NOT NULL AUTO_INCREMENT,
    LoaiMon VARCHAR(255),
    moTa VARCHAR(255),
    path VARCHAR(255),
    TenMon VARCHAR(255),
    PRIMARY KEY (ID_Mon)
);

CREATE TABLE NguyenLieu (
    ID_NguyenLieu BIGINT NOT NULL AUTO_INCREMENT,
    DonViTinh VARCHAR(255),
    SoLuong BIGINT,
    TenNguyenLieu VARCHAR(255),
    PRIMARY KEY (ID_NguyenLieu)
);

CREATE TABLE NhaCungCap (
    ID_NhaCungCap BIGINT NOT NULL AUTO_INCREMENT,
    SDT VARCHAR(255),
    DiaChi VARCHAR(255),
    TenNCC VARCHAR(255),
    PRIMARY KEY (ID_NhaCungCap)
);

CREATE TABLE Size (
    ID_Size BIGINT NOT NULL AUTO_INCREMENT,
    TenSize VARCHAR(255),
    PRIMARY KEY (ID_Size)
);

CREATE TABLE Users (
    ID_User BIGINT NOT NULL AUTO_INCREMENT,
    avatar VARCHAR(255),
    DangNhap VARCHAR(255),
    DiaChi VARCHAR(255),
    DiemTichLuy BIGINT,
    Email VARCHAR(255),
    GioiTinh VARCHAR(255),
    HoTen VARCHAR(255),
    LoaiUser VARCHAR(255),
    MatKhau VARCHAR(255),
    NgayCapNhat DATETIME(6),
    NgayTao DATETIME(6),
    SDT VARCHAR(255),
    TongDiemTichLuy BIGINT,
    PRIMARY KEY (ID_User),
    CONSTRAINT UK_Users_DangNhap UNIQUE (DangNhap)
);

CREATE TABLE ChiTietGioHang (
    GhiChu VARCHAR(255),
    SoLuong BIGINT,
    ID_Mon BIGINT NOT NULL,
    ID_Size BIGINT NOT NULL,
    ID_User BIGINT NOT NULL,
    PRIMARY KEY (ID_Mon, ID_Size, ID_User),
    CONSTRAINT FK_ChiTietGioHang_User FOREIGN KEY (ID_User) REFERENCES Users (ID_User),
    CONSTRAINT FK_ChiTietGioHang_Size FOREIGN KEY (ID_Size) REFERENCES Size (ID_Size),
    CONSTRAINT FK_ChiTietGioHang_Mon FOREIGN KEY (ID_Mon) REFERENCES Mon (ID_Mon)
);

CREATE TABLE GiaMonSize (
    GiaBan BIGINT,
    ID_Mon BIGINT NOT NULL,
    ID_Size BIGINT NOT NULL,
    PRIMARY KEY (ID_Mon, ID_Size),
    CONSTRAINT FK_GiaMonSize_Size FOREIGN KEY (ID_Size) REFERENCES Size (ID_Size),
    CONSTRAINT FK_GiaMonSize_Mon FOREIGN KEY (ID_Mon) REFERENCES Mon (ID_Mon)
);

CREATE TABLE HoaDon (
    ID_HoaDon BIGINT NOT NULL AUTO_INCREMENT,
    DiaChi VARCHAR(255),
    DiemDaDung BIGINT,
    GhiChu VARCHAR(255),
    GiamGia BIGINT,
    HinhThuc VARCHAR(255),
    NgayGioLapHoaDon DATETIME(6),
    PhiShip BIGINT,
    PhuongThucThanhToan VARCHAR(255),
    SdtNguoiNhan VARCHAR(255),
    TenNguoiNhan VARCHAR(255),
    TrangThai VARCHAR(255),
    ID_User BIGINT,
    PRIMARY KEY (ID_HoaDon),
    CONSTRAINT FK_HoaDon_User FOREIGN KEY (ID_User) REFERENCES Users (ID_User)
);

CREATE TABLE LichLam (
    ID_LichLam BIGINT NOT NULL AUTO_INCREMENT,
    NgayLam DATETIME(6),
    ID_Ca BIGINT,
    ID_User BIGINT,
    PRIMARY KEY (ID_LichLam),
    CONSTRAINT FK_LichLam_User FOREIGN KEY (ID_User) REFERENCES Users (ID_User),
    CONSTRAINT FK_LichLam_Ca FOREIGN KEY (ID_Ca) REFERENCES CaLamViec (ID_Ca)
);

CREATE TABLE NhanXet (
    ID_NhanXet BIGINT NOT NULL AUTO_INCREMENT,
    DanhGia VARCHAR(255),
    NgayDanhGia DATETIME(6),
    SoSao INT,
    ID_Mon BIGINT,
    ID_User BIGINT,
    PRIMARY KEY (ID_NhanXet),
    CONSTRAINT FK_NhanXet_User FOREIGN KEY (ID_User) REFERENCES Users (ID_User),
    CONSTRAINT FK_NhanXet_Mon FOREIGN KEY (ID_Mon) REFERENCES Mon (ID_Mon)
);

CREATE TABLE PhieuNhapKho (
    ID_PhieuNhap BIGINT NOT NULL AUTO_INCREMENT,
    NgayNhap DATETIME(6),
    ID_NhaCungCap BIGINT,
    ID_User BIGINT,
    PRIMARY KEY (ID_PhieuNhap),
    CONSTRAINT FK_PhieuNhapKho_NhaCungCap FOREIGN KEY (ID_NhaCungCap) REFERENCES NhaCungCap (ID_NhaCungCap),
    CONSTRAINT FK_PhieuNhapKho_User FOREIGN KEY (ID_User) REFERENCES Users (ID_User)
);

CREATE TABLE PhieuXuatKho (
    ID_PhieuXuat BIGINT NOT NULL AUTO_INCREMENT,
    NgayXuat DATETIME(6),
    ID_User BIGINT,
    PRIMARY KEY (ID_PhieuXuat),
    CONSTRAINT FK_PhieuXuatKho_User FOREIGN KEY (ID_User) REFERENCES Users (ID_User)
);

CREATE TABLE ChiTietHoaDon (
    DonGia BIGINT,
    GhiChu VARCHAR(255),
    SoLuong BIGINT,
    ID_HoaDon BIGINT NOT NULL,
    ID_Mon BIGINT NOT NULL,
    ID_Size BIGINT NOT NULL,
    PRIMARY KEY (ID_HoaDon, ID_Mon, ID_Size),
    CONSTRAINT FK_ChiTietHoaDon_Mon FOREIGN KEY (ID_Mon) REFERENCES Mon (ID_Mon),
    CONSTRAINT FK_ChiTietHoaDon_HoaDon FOREIGN KEY (ID_HoaDon) REFERENCES HoaDon (ID_HoaDon),
    CONSTRAINT FK_ChiTietHoaDon_Size FOREIGN KEY (ID_Size) REFERENCES Size (ID_Size)
);

CREATE TABLE ChiTietNhapKho (
    GiaTien BIGINT,
    SoLuong BIGINT,
    ID_NguyenLieu BIGINT NOT NULL,
    ID_PhieuNhap BIGINT NOT NULL,
    PRIMARY KEY (ID_NguyenLieu, ID_PhieuNhap),
    CONSTRAINT FK_ChiTietNhapKho_NguyenLieu FOREIGN KEY (ID_NguyenLieu) REFERENCES NguyenLieu (ID_NguyenLieu),
    CONSTRAINT FK_ChiTietNhapKho_PhieuNhap FOREIGN KEY (ID_PhieuNhap) REFERENCES PhieuNhapKho (ID_PhieuNhap)
);

CREATE TABLE ChiTietXuatKho (
    SoLuong BIGINT,
    ID_NguyenLieu BIGINT NOT NULL,
    ID_PhieuXuat BIGINT NOT NULL,
    PRIMARY KEY (ID_NguyenLieu, ID_PhieuXuat),
    CONSTRAINT FK_ChiTietXuatKho_NguyenLieu FOREIGN KEY (ID_NguyenLieu) REFERENCES NguyenLieu (ID_NguyenLieu),
    CONSTRAINT FK_ChiTietXuatKho_PhieuXuat FOREIGN KEY (ID_PhieuXuat) REFERENCES PhieuXuatKho (ID_PhieuXuat)
);
