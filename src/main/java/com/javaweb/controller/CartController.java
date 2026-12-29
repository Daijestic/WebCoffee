package com.javaweb.controller;

import com.javaweb.dto.reponse.CartResponse;
import com.javaweb.dto.request.AddToCartRequest;
import com.javaweb.dto.request.CartRemoveRequest;
import com.javaweb.dto.request.CartUpdateRequest;
import com.javaweb.exception.ApplicationException;
import com.javaweb.service.GioHangService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/** Giỏ hàng cho JavaScript của trang web (session + CSRF). REST API nằm ở com.javaweb.api.v1. */
@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final GioHangService gioHangService;

    @GetMapping
    public List<CartResponse> getCartItems(Principal principal) {
        return gioHangService.list(principal.getName());
    }

    @PostMapping("/add")
    public String addToCart(@RequestBody AddToCartRequest request, Principal principal) {
        gioHangService.add(principal.getName(), request.getMonId(), request.getSizeId(),
                request.getSoLuong() == null ? 0 : request.getSoLuong(), request.getGhiChu());
        return "Đã thêm sản phẩm vào giỏ hàng thành công";
    }

    @PostMapping("/update")
    public String updateCartQuantity(@RequestBody CartUpdateRequest request, Principal principal) {
        gioHangService.changeQuantity(principal.getName(), request.getIdMon(), request.getTenSize(), request.getSoLuongThayDoi());
        return "Đã cập nhật giỏ hàng thành công";
    }

    @PostMapping("/remove")
    public String removeFromCart(@RequestBody CartRemoveRequest request, Principal principal) {
        gioHangService.remove(principal.getName(), request.getIdMon(), request.getTenSize());
        return "Đã xóa sản phẩm khỏi giỏ hàng";
    }

    // Trang web hiển thị thẳng nội dung trả về
    @ExceptionHandler(ApplicationException.class)
    ResponseEntity<String> handle(ApplicationException e) {
        return ResponseEntity.badRequest().body(e.getErrorCode().getMessage());
    }
}
