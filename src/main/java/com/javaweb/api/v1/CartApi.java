package com.javaweb.api.v1;

import com.javaweb.dto.reponse.CartResponse;
import com.javaweb.service.GioHangService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@Tag(name = "Cart", description = "Giỏ hàng của người đang đăng nhập")
@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
public class CartApi {

    public record NewItem(@NotNull(message = "Bắt buộc") Long productId, @NotNull(message = "Bắt buộc") Long sizeId,
                          @Min(value = 1, message = "Từ 1 đến 99") @Max(value = 99, message = "Từ 1 đến 99") int quantity,
                          @Size(max = 255, message = "Tối đa 255 ký tự") String note) {
    }

    public record Quantity(@Min(value = 1, message = "Từ 1 đến 99") @Max(value = 99, message = "Từ 1 đến 99") int quantity) {
    }

    public record Item(Long productId, String name, Long sizeId, String size, Long price, Long quantity, String note) {
        static Item of(CartResponse item) {
            return new Item(item.getIdMon(), item.getTenMon(), item.getIdSize(), item.getTenSize(),
                    item.getGiaBan(), item.getSoLuong(), item.getGhiChu());
        }
    }

    public record Cart(List<Item> items, long subtotal) {
    }

    private final GioHangService gioHangService;

    @GetMapping
    Cart get(Principal principal) {
        List<Item> items = gioHangService.list(principal.getName()).stream().map(Item::of).toList();
        return new Cart(items, items.stream().mapToLong(item -> item.price() * item.quantity()).sum());
    }

    @PostMapping("/items")
    Cart add(@Valid @RequestBody NewItem body, Principal principal) {
        gioHangService.add(principal.getName(), body.productId(), body.sizeId(), body.quantity(), body.note());
        return get(principal);
    }

    @PatchMapping("/items/{productId}/{sizeId}")
    Cart setQuantity(@PathVariable Long productId, @PathVariable Long sizeId, @Valid @RequestBody Quantity body, Principal principal) {
        gioHangService.setQuantity(principal.getName(), productId, sizeId, body.quantity());
        return get(principal);
    }

    @DeleteMapping("/items/{productId}/{sizeId}")
    Cart remove(@PathVariable Long productId, @PathVariable Long sizeId, Principal principal) {
        gioHangService.remove(principal.getName(), productId, sizeId);
        return get(principal);
    }
}
