CREATE TABLE RefreshToken (
    ID_RefreshToken BIGINT NOT NULL AUTO_INCREMENT,
    MaBam CHAR(64) NOT NULL,
    PhienDangNhap CHAR(36) NOT NULL,
    ID_User BIGINT NOT NULL,
    HetHan DATETIME(6) NOT NULL,
    ThuHoiLuc DATETIME(6),
    PRIMARY KEY (ID_RefreshToken),
    CONSTRAINT UK_RefreshToken_MaBam UNIQUE (MaBam),
    CONSTRAINT FK_RefreshToken_User FOREIGN KEY (ID_User) REFERENCES Users (ID_User) ON DELETE CASCADE,
    INDEX IDX_RefreshToken_Phien (PhienDangNhap)
);
