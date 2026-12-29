package com.javaweb.api.v1;

import com.javaweb.dto.request.HoaDonRequest;
import com.javaweb.entity.CongThucEntity;
import com.javaweb.service.CongThucService;
import com.javaweb.service.HoaDonService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "Admin", description = "Đơn hàng và công thức, chỉ dành cho ADMIN")
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminApi {

    public record NewStatus(@NotBlank(message = "Bắt buộc") String status) {
    }

    public record Ingredient(@NotNull(message = "Bắt buộc") Long ingredientId,
                             @Min(value = 1, message = "Phải lớn hơn 0") long quantity) {
        static Ingredient of(CongThucEntity dong) {
            return new Ingredient(dong.getIdNguyenLieu(), dong.getSoLuong());
        }
    }

    public record Recipe(@NotNull(message = "Bắt buộc") List<@Valid @NotNull(message = "Bắt buộc") Ingredient> ingredients) {
        static Recipe of(List<CongThucEntity> congThuc) {
            return new Recipe(congThuc.stream().map(Ingredient::of).toList());
        }
    }

    private final HoaDonService hoaDonService;
    private final CongThucService congThucService;

    @Operation(description = "Mới nhất trước, mỗi trang 6 đơn. Lọc theo trạng thái nếu có.")
    @GetMapping("/orders")
    PageResponse<OrderView> orders(@RequestParam(defaultValue = "0") @Min(0) int page,
                                   @RequestParam(defaultValue = "") String status) {
        return PageResponse.of(hoaDonService.filter("", status, null, null, "", page + 1), OrderView::of);
    }

    @Operation(description = "Chỉ nhận các giá trị có trong nextStatuses của đơn. Xác nhận đơn sẽ trừ nguyên liệu theo công thức.")
    @PatchMapping("/orders/{id}/status")
    OrderView updateStatus(@PathVariable Long id, @Valid @RequestBody NewStatus body) {
        HoaDonRequest request = new HoaDonRequest();
        request.setIdHoaDon(id);
        request.setTrangThai(body.status());
        return OrderView.of(hoaDonService.updateStatus(request));
    }

    @GetMapping("/products/{productId}/sizes/{sizeId}/recipe")
    Recipe recipe(@PathVariable Long productId, @PathVariable Long sizeId) {
        return Recipe.of(congThucService.get(productId, sizeId));
    }

    @Operation(description = "Thay toàn bộ công thức; danh sách rỗng để bỏ công thức. Số lượng tính theo đơn vị của nguyên liệu.")
    @PutMapping("/products/{productId}/sizes/{sizeId}/recipe")
    Recipe replaceRecipe(@PathVariable Long productId, @PathVariable Long sizeId, @Valid @RequestBody Recipe body) {
        Map<Long, Long> soLuong = new LinkedHashMap<>();
        body.ingredients().forEach(dong -> soLuong.merge(dong.ingredientId(), dong.quantity(), Long::sum));
        return Recipe.of(congThucService.replace(productId, sizeId, soLuong));
    }
}
