package com.javaweb.api.v1;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.javaweb.dto.request.CustomerInfoRequest;
import com.javaweb.dto.request.InvoiceRequest;
import com.javaweb.service.HoaDonService;
import com.javaweb.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.security.Principal;

@Tag(name = "Orders", description = "Đơn hàng của người đang đăng nhập")
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderApi {

    public enum PaymentMethod { COD, VNPAY }

    public record NewOrder(@NotBlank(message = "Không được để trống") @Size(max = 100, message = "Tối đa 100 ký tự") String receiverName,
                           @NotBlank(message = "Không được để trống") @Size(max = 20, message = "Tối đa 20 ký tự") String receiverPhone,
                           @NotBlank(message = "Không được để trống") @Size(max = 255, message = "Tối đa 255 ký tự") String address,
                           @Size(max = 255, message = "Tối đa 255 ký tự") String note,
                           @NotNull(message = "Bắt buộc") PaymentMethod paymentMethod) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CreatedOrder(OrderView order, String paymentUrl) {
    }

    public record PaymentLink(String paymentUrl) {
    }

    private final HoaDonService hoaDonService;
    private final PaymentService paymentService;

    @Operation(description = "Tạo đơn từ giỏ hàng trên server. Giá và phí ship do server tính.")
    @PostMapping
    ResponseEntity<CreatedOrder> create(@Valid @RequestBody NewOrder body, Principal principal, HttpServletRequest request) {
        CustomerInfoRequest info = new CustomerInfoRequest();
        info.setFullName(body.receiverName());
        info.setPhone(body.receiverPhone());
        info.setAddress(body.address());
        info.setNote(body.note());
        Long id = hoaDonService.createInvoice(principal.getName(),
                InvoiceRequest.builder().customerInfo(info).paymentMethod(body.paymentMethod().name()).build());
        String paymentUrl = body.paymentMethod() == PaymentMethod.VNPAY
                ? paymentService.createPaymentUrl(principal.getName(), id, request.getRemoteAddr()) : null;
        return ResponseEntity.created(URI.create("/api/v1/orders/" + id))
                .body(new CreatedOrder(get(id, principal), paymentUrl));
    }

    @GetMapping
    PageResponse<OrderView> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                 @RequestParam(defaultValue = "10") @Min(1) @Max(50) int size, Principal principal) {
        return PageResponse.of(hoaDonService.findOwn(principal.getName(),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "idHoaDon"))), OrderView::of);
    }

    @GetMapping("/{id}")
    OrderView get(@PathVariable Long id, Principal principal) {
        return OrderView.of(hoaDonService.findOwn(principal.getName(), id));
    }

    @Operation(description = "Tạo lại đường dẫn VNPAY cho đơn chưa thanh toán")
    @PostMapping("/{id}/payment-link")
    PaymentLink pay(@PathVariable Long id, Principal principal, HttpServletRequest request) {
        return new PaymentLink(paymentService.createPaymentUrl(principal.getName(), id, request.getRemoteAddr()));
    }
}
