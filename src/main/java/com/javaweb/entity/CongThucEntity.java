package com.javaweb.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/** Lượng một nguyên liệu cần cho một phần của món theo size. */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "CongThuc")
@IdClass(CongThucEntity.Key.class)
public class CongThucEntity {
    @Id
    @Column(name = "ID_Mon")
    private Long idMon;
    @Id
    @Column(name = "ID_Size")
    private Long idSize;
    @Id
    @Column(name = "ID_NguyenLieu")
    private Long idNguyenLieu;
    @Column(name = "SoLuong", nullable = false)
    private Long soLuong;

    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Key implements Serializable {
        private Long idMon;
        private Long idSize;
        private Long idNguyenLieu;
    }
}
