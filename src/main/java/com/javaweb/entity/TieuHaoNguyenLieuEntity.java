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

/** Lượng nguyên liệu đã trừ kho cho một đơn hàng. */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "TieuHaoNguyenLieu")
@IdClass(TieuHaoNguyenLieuEntity.Key.class)
public class TieuHaoNguyenLieuEntity {
    @Id
    @Column(name = "ID_HoaDon")
    private Long idHoaDon;
    @Id
    @Column(name = "ID_NguyenLieu")
    private Long idNguyenLieu;
    @Column(name = "SoLuong", nullable = false)
    private Long soLuong;

    @NoArgsConstructor
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Key implements Serializable {
        private Long idHoaDon;
        private Long idNguyenLieu;
    }
}
