package com.javaweb.api.v1;

import com.javaweb.dto.reponse.ProductResponse;
import com.javaweb.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Products", description = "Thực đơn, không cần đăng nhập")
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductApi {

    public record Price(Long sizeId, String size, Long price) {
    }

    public record Product(Long id, String name, String category, String description, String imageUrl, List<Price> prices) {
        static Product of(ProductResponse p) {
            return new Product(p.getIdMon(), p.getTenMon(), p.getLoaiMon(), p.getMoTa(), p.getPath(),
                    p.getGiaMonSizeResponses().stream()
                            .map(gia -> new Price(gia.getIdSize(), gia.getTenSize(), gia.getGiaBan())).toList());
        }
    }

    private final ProductService productService;

    @GetMapping
    PageResponse<Product> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                               @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
                               @RequestParam(required = false) String category) {
        return PageResponse.of(productService.findAll(category, PageRequest.of(page, size, Sort.by("idMon"))), Product::of);
    }

    @GetMapping("/{id}")
    Product get(@PathVariable Long id) {
        return Product.of(productService.getProductById(id));
    }
}
