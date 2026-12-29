package com.javaweb.config;

import java.util.Map;
import com.javaweb.repository.CongThucRepository;
import com.javaweb.entity.CongThucEntity;
import com.javaweb.entity.GiaMonSizeEntity;
import com.javaweb.entity.MonEntity;
import com.javaweb.entity.NguyenLieuEntity;
import com.javaweb.entity.NhaCungCapEntity;
import com.javaweb.entity.SizeEntity;
import com.javaweb.repository.MonRepository;
import com.javaweb.repository.NguyenLieuRepository;
import com.javaweb.repository.NhaCungCapRepository;
import com.javaweb.repository.SizeRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Thêm thực đơn mẫu khi app.demo-data=true và cơ sở dữ liệu chưa có món nào.
 */
@Configuration
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true")
public class DemoDataConfig {

    @Bean
    ApplicationRunner demoData(MonRepository monRepository, SizeRepository sizeRepository,
                               NguyenLieuRepository nguyenLieuRepository, CongThucRepository congThucRepository, NhaCungCapRepository nhaCungCapRepository,
                               PlatformTransactionManager transactionManager) {
        return args -> new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            if (monRepository.count() > 0 || sizeRepository.count() > 0) {
                return;
            }
            // Form quản lý món quy ước id size 1, 2, 3 là S, M, L
            List<SizeEntity> sizes = new ArrayList<>();
            for (String name : List.of("S", "M", "L")) {
                SizeEntity size = new SizeEntity();
                size.setTenSize(name);
                sizes.add(sizeRepository.save(size));
            }

            monRepository.saveAll(List.of(
                    mon("Phin Đen Đá", "Cà phê phin", "DenDa2.png", 29000, sizes),
                    mon("Phin Nâu Đá", "Cà phê phin", "NauDa.png", 29000, sizes),
                    mon("Bạc Xỉu", "Cà phê phin", "BacXiu.png", 29000, sizes),
                    mon("PhinDi Hạnh Nhân", "PhinDi", "HanhNhan.png", 45000, sizes),
                    mon("Trà Sen Vàng", "Trà", "TraSenVang.png", 45000, sizes),
                    mon("Trà Thạch Đào", "Trà", "TraThachDao.png", 45000, sizes),
                    mon("Freeze Trà Xanh", "Freeze", "FreezeTraXanh.png", 55000, sizes),
                    mon("Freeze Sô-cô-la", "Freeze", "FreezeSocola.png", 55000, sizes),
                    mon("Tiramisu", "Bánh Ngọt", "Tiramisu.png", 35000, sizes.subList(0, 1)),
                    mon("Mousse Cacao", "Bánh Ngọt", "Mousse-Cacao.png", 35000, sizes.subList(0, 1)),
                    mon("Cà phê Truyền Thống 200g", "Sản phẩm cà phê", "TruyenThong200gr.png", 65000, sizes.subList(0, 1))));

            NhaCungCapEntity nhaCungCap = new NhaCungCapEntity();
            nhaCungCap.setTenNCC("Nhà cung cấp mẫu");
            nhaCungCapRepository.save(nhaCungCap);
            // Công thức dùng số nguyên nên tồn kho mẫu tính bằng gam và ml
            Long caPhe = nguyenLieuRepository.save(nguyenLieu("Cà phê hạt", "g", 50000)).getIdNguyenLieu();
            Long suaDac = nguyenLieuRepository.save(nguyenLieu("Sữa đặc", "ml", 8000)).getIdNguyenLieu();
            Long traSen = nguyenLieuRepository.save(nguyenLieu("Trà sen", "g", 0)).getIdNguyenLieu();
            congThuc(congThucRepository, "Phin Đen Đá", monRepository, sizes, Map.of(caPhe, 20L));
            congThuc(congThucRepository, "Phin Nâu Đá", monRepository, sizes, Map.of(caPhe, 20L, suaDac, 30L));
            congThuc(congThucRepository, "Bạc Xỉu", monRepository, sizes, Map.of(caPhe, 10L, suaDac, 50L));
            congThuc(congThucRepository, "Trà Sen Vàng", monRepository, sizes, Map.of(traSen, 10L));
        });
    }

    // Size lớn hơn dùng thêm một nửa lượng của size S
    private static void congThuc(CongThucRepository congThucRepository, String tenMon, MonRepository monRepository,
                                 List<SizeEntity> sizes, Map<Long, Long> luongSizeS) {
        Long idMon = monRepository.findByTenMon(tenMon).get(0).getIdMon();
        for (int i = 0; i < sizes.size(); i++) {
            Long idSize = sizes.get(i).getIdSize();
            int bac = i;
            luongSizeS.forEach((idNguyenLieu, luong) -> congThucRepository.save(
                    new CongThucEntity(idMon, idSize, idNguyenLieu, luong + luong * bac / 2)));
        }
    }

    private static MonEntity mon(String ten, String loai, String anh, long giaNhoNhat, List<SizeEntity> sizes) {
        MonEntity mon = new MonEntity();
        mon.setTenMon(ten);
        mon.setLoaiMon(loai);
        mon.setMoTa(ten + " (dữ liệu mẫu)");
        mon.setPath(anh);
        List<GiaMonSizeEntity> gia = new ArrayList<>();
        for (int i = 0; i < sizes.size(); i++) {
            GiaMonSizeEntity giaMonSize = new GiaMonSizeEntity();
            giaMonSize.setId(new GiaMonSizeEntity.GiaMonSizeId(null, sizes.get(i).getIdSize()));
            giaMonSize.setMon(mon);
            giaMonSize.setSize(sizes.get(i));
            giaMonSize.setGiaBan(giaNhoNhat + i * 10000L);
            gia.add(giaMonSize);
        }
        mon.setGiaMonSizeEntities(gia);
        return mon;
    }

    private static NguyenLieuEntity nguyenLieu(String ten, String donVi, long soLuong) {
        NguyenLieuEntity nguyenLieu = new NguyenLieuEntity();
        nguyenLieu.setTenNguyenLieu(ten);
        nguyenLieu.setDonViTinh(donVi);
        nguyenLieu.setSoLuong(soLuong);
        return nguyenLieu;
    }
}
