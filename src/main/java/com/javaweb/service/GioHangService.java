package com.javaweb.service;

import com.javaweb.dto.reponse.CartResponse;
import com.javaweb.entity.ChiTietGioHangEntity;
import com.javaweb.entity.ChiTietGioHangEntity.ChiTietGioHangId;
import com.javaweb.entity.GiaMonSizeEntity;
import com.javaweb.entity.SizeEntity;
import com.javaweb.entity.UserEntity;
import com.javaweb.exception.ApplicationException;
import com.javaweb.exception.ErrorCode;
import com.javaweb.repository.ChiTietGioHangRepository;
import com.javaweb.repository.GiaMonSizeRepository;
import com.javaweb.repository.SizeRepository;
import com.javaweb.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Giỏ hàng dùng chung cho trang web và REST API. Các thao tác ghi khóa dòng user giống lúc
 * đặt hàng, nên không thể thêm món vào giỏ khi giỏ đó đang được chuyển thành đơn.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class GioHangService {
    public static final long MAX_QUANTITY = 99;

    private final ChiTietGioHangRepository chiTietGioHangRepository;
    private final GiaMonSizeRepository giaMonSizeRepository;
    private final SizeRepository sizeRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ChiTietGioHangEntity> getGioHangByUserId(Long userId) {
        return chiTietGioHangRepository.findByIdUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<CartResponse> list(String username) {
        UserEntity user = userRepository.findByDangNhap(username)
                .orElseThrow(() -> new ApplicationException(ErrorCode.USER_NOT_EXIST));
        return chiTietGioHangRepository.findByIdUserId(user.getIdUser()).stream().map(this::toResponse).toList();
    }

    public void add(String username, Long monId, Long sizeId, long quantity, String note) {
        requireQuantity(quantity);
        UserEntity user = lockUser(username);
        GiaMonSizeEntity price = giaMonSizeRepository.findById(new GiaMonSizeEntity.GiaMonSizeId(monId, sizeId))
                .orElseThrow(() -> new ApplicationException(ErrorCode.MON_NOT_EXIST));

        ChiTietGioHangId id = new ChiTietGioHangId(monId, sizeId, user.getIdUser());
        ChiTietGioHangEntity item = chiTietGioHangRepository.findById(id).orElseGet(() -> {
            ChiTietGioHangEntity created = new ChiTietGioHangEntity(id, 0L, null);
            created.setMon(price.getMon());
            created.setSize(price.getSize());
            created.setUser(user);
            return created;
        });
        requireQuantity(item.getSoLuong() + quantity);
        item.setSoLuong(item.getSoLuong() + quantity);
        item.setGhiChu(note);
        chiTietGioHangRepository.save(item);
    }

    public void setQuantity(String username, Long monId, Long sizeId, long quantity) {
        requireQuantity(quantity);
        find(lockUser(username), monId, sizeId).setSoLuong(quantity);
    }

    public void remove(String username, Long monId, Long sizeId) {
        chiTietGioHangRepository.delete(find(lockUser(username), monId, sizeId));
    }

    /** Trang web gửi lượng thay đổi (+1, -1); giảm về 0 thì bỏ món khỏi giỏ. */
    public void changeQuantity(String username, Long monId, String tenSize, long delta) {
        ChiTietGioHangEntity item = find(lockUser(username), monId, sizeId(tenSize));
        long quantity = item.getSoLuong() + delta;
        if (quantity <= 0) {
            chiTietGioHangRepository.delete(item);
        } else {
            requireQuantity(quantity);
            item.setSoLuong(quantity);
        }
    }

    public void remove(String username, Long monId, String tenSize) {
        remove(username, monId, sizeId(tenSize));
    }

    private UserEntity lockUser(String username) {
        return userRepository.findByDangNhapForUpdate(username)
                .orElseThrow(() -> new ApplicationException(ErrorCode.USER_NOT_EXIST));
    }

    private ChiTietGioHangEntity find(UserEntity user, Long monId, Long sizeId) {
        return chiTietGioHangRepository.findById(new ChiTietGioHangId(monId, sizeId, user.getIdUser()))
                .orElseThrow(() -> new ApplicationException(ErrorCode.CART_ITEM_NOT_EXIST));
    }

    private Long sizeId(String tenSize) {
        return sizeRepository.findByTenSize(tenSize).map(SizeEntity::getIdSize)
                .orElseThrow(() -> new ApplicationException(ErrorCode.CART_ITEM_NOT_EXIST));
    }

    private static void requireQuantity(long quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new ApplicationException(ErrorCode.QUANTITY_INVALID);
        }
    }

    private CartResponse toResponse(ChiTietGioHangEntity item) {
        CartResponse response = new CartResponse();
        response.setIdMon(item.getMon().getIdMon());
        response.setTenMon(item.getMon().getTenMon());
        response.setIdSize(item.getSize().getIdSize());
        response.setTenSize(item.getSize().getTenSize());
        response.setHinhAnh("/images/" + item.getMon().getPath());
        response.setGiaBan(item.getMon().getGiaMonSizeEntities().stream()
                .filter(gia -> gia.getId().getSizeId().equals(item.getSize().getIdSize()))
                .findFirst()
                .map(GiaMonSizeEntity::getGiaBan)
                .orElse(0L));
        response.setSoLuong(item.getSoLuong());
        response.setGhiChu(item.getGhiChu());
        return response;
    }
}
