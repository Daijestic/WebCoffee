package com.javaweb.service.impl;

import com.javaweb.repository.TieuHaoNguyenLieuRepository;
import com.javaweb.service.VnPayService;
import com.javaweb.service.KhoService;
import com.javaweb.enums.PhuongThucThanhToan;
import java.util.Map;
import java.time.ZoneId;
import java.time.LocalDate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.util.StringUtils;
import com.javaweb.dto.request.CustomerInfoRequest;
import com.javaweb.exception.ErrorCode;
import com.javaweb.exception.ApplicationException;
import com.javaweb.enums.TrangThaiDonHang;
import com.javaweb.entity.GiaMonSizeEntity;
import com.javaweb.entity.ChiTietGioHangEntity;
import com.javaweb.repository.GiaMonSizeRepository;
import com.javaweb.repository.ChiTietGioHangRepository;
import com.javaweb.converter.entity_to_dto.HoaDonEntityToDTO;
import com.javaweb.dto.reponse.HoaDonResponse;
import com.javaweb.dto.request.HoaDonRequest;
import com.javaweb.dto.request.InvoiceRequest;
import com.javaweb.dto.request.ItemsRequest;
import com.javaweb.entity.ChiTietHoaDonEntity;
import com.javaweb.entity.HoaDonEntity;
import com.javaweb.entity.UserEntity;
import com.javaweb.repository.HoaDonRepository;
import com.javaweb.repository.UserRepository;
import com.javaweb.service.HoaDonService;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class HoaDonServiceImpl implements HoaDonService {
    private static final Long SHIPPING_FEE = 20000L;

    @Autowired
    private ChiTietGioHangRepository chiTietGioHangRepository;
    @Autowired
    private GiaMonSizeRepository giaMonSizeRepository;

    @Autowired
    private HoaDonRepository hoaDonRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private KhoService khoService;
    @Autowired
    private VnPayService vnPayService;
    @Autowired
    private TieuHaoNguyenLieuRepository tieuHaoRepository;
    @Autowired
    private HoaDonEntityToDTO hoaDonEntityToDTO;

    @Override
    @Transactional
    public Long createInvoice(String username, InvoiceRequest invoiceRequest) {
        CustomerInfoRequest info = invoiceRequest.getCustomerInfo();
        if (info == null || !StringUtils.hasText(info.getFullName())
                || !StringUtils.hasText(info.getPhone()) || !StringUtils.hasText(info.getAddress())) {
            throw new ApplicationException(ErrorCode.DELIVERY_INFO_INVALID);
        }
        String phuongThuc = phuongThucThanhToan(invoiceRequest.getPaymentMethod());

        // Người mua, món, số lượng, giá và phí ship đều lấy từ server, không tin dữ liệu client gửi
        UserEntity user = userRepository.findByDangNhapForUpdate(username)
                .orElseThrow(() -> new ApplicationException(ErrorCode.USER_NOT_EXIST));
        List<ChiTietGioHangEntity> gioHang = chiTietGioHangRepository.findByIdUserId(user.getIdUser());
        if (gioHang.isEmpty()) {
            throw new ApplicationException(ErrorCode.CART_EMPTY);
        }

        HoaDonEntity hoaDon = new HoaDonEntity();
        hoaDon.setUser(user);
        hoaDon.setTenNguoiNhan(info.getFullName());
        hoaDon.setSdtNguoiNhan(info.getPhone());
        hoaDon.setDiaChi(Stream.of(info.getAddress(), info.getWard(), info.getDistrict(), info.getCity())
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(", ")));
        hoaDon.setGhiChu(info.getNote());
        hoaDon.setPhiShip(SHIPPING_FEE);
        hoaDon.setTrangThai(TrangThaiDonHang.CHO_XAC_NHAN);
        hoaDon.setHinhThuc("Online");
        hoaDon.setPhuongThucThanhToan(phuongThuc);
        hoaDon.setNgayGioLapHoaDon(new Date());
        // Lưu trước để có id cho khóa chính của chi tiết; lỗi phía sau sẽ rollback cả đơn
        hoaDon = hoaDonRepository.save(hoaDon);

        List<ChiTietHoaDonEntity> chiTietList = new ArrayList<>();
        for (ChiTietGioHangEntity item : gioHang) {
            Long donGia = giaMonSizeRepository
                    .findById(new GiaMonSizeEntity.GiaMonSizeId(item.getId().getMonId(), item.getId().getSizeId()))
                    .map(GiaMonSizeEntity::getGiaBan)
                    .orElseThrow(() -> new ApplicationException(ErrorCode.PRICE_NOT_EXIST));
            ChiTietHoaDonEntity chiTiet = new ChiTietHoaDonEntity();
            chiTiet.setId(new ChiTietHoaDonEntity.ChiTietHoaDonId(
                    item.getId().getMonId(), item.getId().getSizeId(), hoaDon.getIdHoaDon()));
            chiTiet.setHoaDon(hoaDon);
            chiTiet.setMon(item.getMon());
            chiTiet.setSize(item.getSize());
            chiTiet.setSoLuong(item.getSoLuong());
            chiTiet.setDonGia(donGia);
            chiTiet.setGhiChu(item.getGhiChu());
            chiTietList.add(chiTiet);
        }
        hoaDon.setChiTietHoaDons(chiTietList);
        chiTietGioHangRepository.deleteAllByUserId(user.getIdUser());
        return hoaDon.getIdHoaDon();
    }

    @Override
    public Page<HoaDonResponse> getAllInvoice(Integer pageNo) {
        Pageable pageable = PageRequest.of(pageNo - 1, 6);
        return hoaDonRepository.findAll(pageable)
                .map(hoaDonEntity -> {
                    return hoaDonEntityToDTO.convert(hoaDonEntity);
                });
    }

    @Override
    public HoaDonResponse getInvoiceById(Long id) {
        return hoaDonEntityToDTO.convert(hoaDonRepository.findById(id)
                .orElseThrow(() -> new ApplicationException(ErrorCode.ORDER_NOT_EXIST)));
    }

    /**
     * Đổi trạng thái theo đúng luồng xử lý. Dòng đơn hàng bị khóa nên hai người cùng xác nhận
     * một đơn thì kho chỉ bị trừ một lần.
     */
    @Override
    @Transactional
    public HoaDonResponse updateStatus(HoaDonRequest hoaDonRequest) {
        String trangThaiMoi = hoaDonRequest.getTrangThai();
        if (hoaDonRequest.getIdHoaDon() == null || !TrangThaiDonHang.TAT_CA.contains(trangThaiMoi)) {
            throw new ApplicationException(ErrorCode.ORDER_STATUS_INVALID);
        }
        HoaDonEntity hoaDon = hoaDonRepository.findByIdForUpdate(hoaDonRequest.getIdHoaDon())
                .orElseThrow(() -> new ApplicationException(ErrorCode.ORDER_NOT_EXIST));
        String trangThaiCu = hoaDon.getTrangThai();
        if (!TrangThaiDonHang.tiepTheo(trangThaiCu).contains(trangThaiMoi)) {
            throw new ApplicationException(ErrorCode.ORDER_STATUS_TRANSITION_INVALID);
        }

        boolean vnpay = PhuongThucThanhToan.VNPAY.equals(hoaDon.getPhuongThucThanhToan());
        if (TrangThaiDonHang.DA_XAC_NHAN.equals(trangThaiMoi)) {
            if (vnpay && hoaDon.getNgayThanhToan() == null) {
                throw new ApplicationException(ErrorCode.ORDER_UNPAID);
            }
            khoService.truKho(hoaDon);
        } else if (TrangThaiDonHang.DA_HUY.equals(trangThaiMoi) && TrangThaiDonHang.DA_XAC_NHAN.equals(trangThaiCu)) {
            // Đơn đang giao đã pha chế xong nên khi hủy không hoàn nguyên liệu
            khoService.hoanKho(hoaDon);
        } else if (TrangThaiDonHang.HOAN_THANH.equals(trangThaiMoi) && hoaDon.getNgayThanhToan() == null) {
            hoaDon.setNgayThanhToan(new Date());
        }
        hoaDon.setTrangThai(trangThaiMoi);
        return hoaDonEntityToDTO.convert(hoaDon);
    }

    @Override
    @Transactional
    public List<HoaDonResponse> findByUser(Long idUser) {
        return hoaDonRepository.findByUserIdUserOrderByNgayGioLapHoaDonDesc(idUser).stream()
                .map(hoaDonEntityToDTO::convert).toList();
    }

    @Override
    @Transactional
    public Page<HoaDonResponse> findOwn(String username, Pageable pageable) {
        return hoaDonRepository.findByUserDangNhap(username, pageable).map(hoaDonEntityToDTO::convert);
    }

    @Override
    @Transactional
    public HoaDonResponse findOwn(String username, Long id) {
        // Đơn của người khác cũng báo "không tồn tại" để không lộ mã đơn nào có thật
        return hoaDonRepository.findByIdHoaDonAndUserDangNhap(id, username).map(hoaDonEntityToDTO::convert)
                .orElseThrow(() -> new ApplicationException(ErrorCode.ORDER_NOT_EXIST));
    }

    @Override
    public Map<String, Long> countAllByStatus() {
        return hoaDonRepository.countAllByStatus().stream()
                .collect(Collectors.toMap(row -> String.valueOf(row[0]), row -> (Long) row[1]));
    }

    @Override
    public Page<HoaDonResponse> filter(String search, String status, LocalDate from, LocalDate to, String payment, Integer pageNo) {
        return hoaDonRepository.filter(search.trim(), status, startOf(from), endOf(to), payment, PageRequest.of(pageNo - 1, 6))
                .map(hoaDonEntityToDTO::convert);
    }

    @Override
    public Map<String, Long> getStats(String status, LocalDate from, LocalDate to, String payment) {
        long completed = 0, cancelled = 0, pending = 0;
        for (Object[] row : hoaDonRepository.countByStatus("", status, startOf(from), endOf(to), payment)) {
            long count = (Long) row[1];
            if (TrangThaiDonHang.HOAN_THANH.equals(row[0])) {
                completed += count;
            } else if (TrangThaiDonHang.DA_HUY.equals(row[0])) {
                cancelled += count;
            } else {
                pending += count;
            }
        }
        return Map.of("completed", completed, "cancelled", cancelled, "pending", pending);
    }

    private static Date startOf(LocalDate from) {
        LocalDate date = from == null ? LocalDate.of(2000, 1, 1) : from;
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    private static Date endOf(LocalDate to) {
        LocalDate date = to == null ? LocalDate.of(9999, 1, 1) : to.plusDays(1);
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    @Override
    @Transactional
    public void deleteHoaDon(Long idHoaDon) {
        HoaDonEntity hoaDon = hoaDonRepository.findByIdForUpdate(idHoaDon)
                .orElseThrow(() -> new ApplicationException(ErrorCode.ORDER_NOT_EXIST));
        if (!hoaDon.coTheXoa()) {
            throw new ApplicationException(ErrorCode.ORDER_NOT_DELETABLE);
        }
        tieuHaoRepository.deleteAll(tieuHaoRepository.findByIdHoaDonOrderByIdNguyenLieu(idHoaDon));
        hoaDonRepository.delete(hoaDon);
    }

    private String phuongThucThanhToan(String paymentMethod) {
        if ("COD".equals(paymentMethod)) {
            return PhuongThucThanhToan.TIEN_MAT;
        }
        if ("VNPAY".equals(paymentMethod) && vnPayService.isEnabled()) {
            return PhuongThucThanhToan.VNPAY;
        }
        throw new ApplicationException(ErrorCode.PAYMENT_METHOD_INVALID);
    }


}
