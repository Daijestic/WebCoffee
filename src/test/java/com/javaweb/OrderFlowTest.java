package com.javaweb;

import com.fasterxml.jackson.databind.JsonNode;
import com.javaweb.dto.request.ChiTietNhapKhoRequest;
import com.javaweb.dto.request.ChiTietXuatKhoRequest;
import com.javaweb.dto.request.PhieuNhapKhoRequest;
import com.javaweb.dto.request.PhieuXuatKhoRequest;
import com.javaweb.exception.ApplicationException;
import com.javaweb.repository.NhaCungCapRepository;
import com.javaweb.service.NguyenLieuService;
import com.javaweb.service.PhieuNhapKhoService;
import com.javaweb.service.PhieuXuatKhoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Trạng thái đơn, tồn kho và thanh toán. Công thức mẫu: một ly Phin Đen Đá size S dùng 20 g cà phê. */
class OrderFlowTest extends ApiTestBase {

    @Autowired PhieuNhapKhoService importService;
    @Autowired PhieuXuatKhoService exportService;
    @Autowired NguyenLieuService ingredientService;
    @Autowired NhaCungCapRepository supplierRepository;

    private long newOrder(int quantity, String payment) throws Exception {
        return order(token("buyer"), quantity, payment).get("order").get("id").asLong();
    }

    @Test
    void statusMustFollowTheWorkflow() throws Exception {
        String admin = token("boss1");
        long id = newOrder(1, "COD");
        setStatus(admin, id, "ĐANG GIAO").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ORDER_STATUS_TRANSITION_INVALID"));
        setStatus(admin, id, "LẠ").andExpect(status().isBadRequest());
        setStatus(token("buyer"), id, "ĐÃ XÁC NHẬN").andExpect(status().isForbidden());
        setStatus(admin, id, "ĐÃ XÁC NHẬN").andExpect(status().isOk()).andExpect(jsonPath("$.nextStatuses[0]").value("ĐANG GIAO"));
        setStatus(admin, id, "ĐANG GIAO").andExpect(jsonPath("$.paidAt").doesNotExist());
        setStatus(admin, id, "HOÀN THÀNH").andExpect(jsonPath("$.paidAt").exists());
        setStatus(admin, id, "ĐÃ HỦY").andExpect(status().isConflict());
    }

    @Test
    void confirmingDeductsStockAndCancellingReturnsIt() throws Exception {
        String admin = token("boss1");
        long id = newOrder(3, "COD");
        assertThat(stock()).isEqualTo(1000);
        setStatus(admin, id, "ĐÃ XÁC NHẬN").andExpect(status().isOk());
        assertThat(stock()).isEqualTo(940);

        // Đổi công thức sau khi xác nhận không làm sai số lượng hoàn lại
        String recipe = "/admin/products/" + coffeeId + "/sizes/" + sizeS + "/recipe";
        call(PUT, recipe, admin, "{\"ingredients\":[{\"ingredientId\":" + coffeeBeans + ",\"quantity\":500}]}").andExpect(status().isOk());
        try {
            setStatus(admin, id, "ĐÃ HỦY").andExpect(status().isOk());
            assertThat(stock()).isEqualTo(1000);
        } finally {
            call(PUT, recipe, admin, "{\"ingredients\":[{\"ingredientId\":" + coffeeBeans + ",\"quantity\":20}]}").andExpect(status().isOk());
        }

        long delivering = newOrder(1, "COD");
        setStatus(admin, delivering, "ĐÃ XÁC NHẬN");
        setStatus(admin, delivering, "ĐANG GIAO");
        setStatus(admin, delivering, "ĐÃ HỦY").andExpect(status().isOk());
        assertThat(stock()).isEqualTo(980);
    }

    @Test
    void notEnoughStockKeepsOrderAndStockUnchanged() throws Exception {
        setStock(30);
        long id = newOrder(2, "COD");
        setStatus(token("boss1"), id, "ĐÃ XÁC NHẬN").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OUT_OF_STOCK"));
        assertThat(stock()).isEqualTo(30);
        assertThat(orderRepository.findById(id).orElseThrow().getTrangThai()).isEqualTo("CHỜ XÁC NHẬN");
    }

    @Test
    void simultaneousConfirmationsNeverOversell() throws Exception {
        String admin = token("boss1");
        setStock(50); // đủ cho 2 ly
        List<Callable<Integer>> requests = new java.util.ArrayList<>();
        for (int i = 0; i < 4; i++) {
            long id = newOrder(1, "COD");
            requests.add(() -> setStatus(admin, id, "ĐÃ XÁC NHẬN").andReturn().getResponse().getStatus());
        }
        assertThat(runTogether(requests)).containsExactlyInAnyOrder(200, 200, 409, 409);
        assertThat(stock()).isEqualTo(10);
    }

    @Test
    void confirmingTheSameOrderTwiceDeductsOnce() throws Exception {
        String admin = token("boss1");
        long id = newOrder(1, "COD");
        Callable<Integer> confirm = () -> setStatus(admin, id, "ĐÃ XÁC NHẬN").andReturn().getResponse().getStatus();
        assertThat(runTogether(List.of(confirm, confirm))).containsExactlyInAnyOrder(200, 409);
        assertThat(stock()).isEqualTo(980);
    }

    private List<Integer> runTogether(List<Callable<Integer>> requests) throws Exception {
        try (var pool = Executors.newFixedThreadPool(requests.size())) {
            List<Integer> result = new java.util.ArrayList<>();
            for (var future : pool.invokeAll(requests)) {
                result.add(future.get());
            }
            return result;
        }
    }

    @Test
    void recipeRejectsUnknownIngredientAndProtectsUsedOnes() throws Exception {
        String admin = token("boss1");
        String path = "/admin/products/" + coffeeId + "/sizes/" + sizeS + "/recipe";
        call(PUT, path, admin, "{\"ingredients\":[{\"ingredientId\":999999,\"quantity\":1}]}").andExpect(status().isNotFound());
        call(PUT, path, admin, "{\"ingredients\":[{\"ingredientId\":" + coffeeBeans + ",\"quantity\":0}]}").andExpect(status().isBadRequest());
        call(GET, path, admin, null).andExpect(jsonPath("$.ingredients[0].quantity").value(20));
        assertThatThrownBy(() -> ingredientService.deleteById(coffeeBeans)).isInstanceOf(ApplicationException.class);
    }

    @Test
    void stockSlipsApplyOnlyTheDifferenceWhenEdited() {
        Long staff = createUser("staff1", "STAFF").getIdUser();
        PhieuNhapKhoRequest in = new PhieuNhapKhoRequest();
        in.setNgayNhap(new Date());
        in.setIdNhanVien(staff);
        in.setIdNhaCungCap(supplierRepository.findAll().get(0).getIdNhaCungCap());
        in.setChiTietNhapKhoList(List.of(importLine(100)));
        Long inId = importService.savePhieuNhapKho(in).getIdPhieuNhapKho();
        assertThat(stock()).isEqualTo(1100);
        in.setIdPhieuNhapKho(inId);
        in.setChiTietNhapKhoList(List.of(importLine(70)));
        importService.savePhieuNhapKho(in);
        assertThat(stock()).isEqualTo(1070);

        PhieuXuatKhoRequest out = new PhieuXuatKhoRequest();
        out.setNgayXuat(new Date());
        out.setIdNhanVien(staff);
        out.setChiTietXuatKhoList(List.of(exportLine(70)));
        Long outId = exportService.savePhieuXuatKho(out).getIdPhieuXuatKho();
        assertThat(stock()).isEqualTo(1000);
        out.setIdPhieuXuatKho(outId);
        out.setChiTietXuatKhoList(List.of(exportLine(100)));
        exportService.savePhieuXuatKho(out);
        assertThat(stock()).isEqualTo(970);

        out.setIdPhieuXuatKho(null);
        out.setChiTietXuatKhoList(List.of(exportLine(5000)));
        long slips = exportService.findAll(1).getTotalElements();
        assertThatThrownBy(() -> exportService.savePhieuXuatKho(out)).isInstanceOf(ApplicationException.class);
        assertThat(exportService.findAll(1).getTotalElements()).isEqualTo(slips);
        assertThat(stock()).isEqualTo(970);
        exportService.deletePhieuXuatKho(outId);
        importService.deletePhieuNhapKho(inId);
    }

    private ChiTietNhapKhoRequest importLine(long quantity) {
        ChiTietNhapKhoRequest line = new ChiTietNhapKhoRequest();
        line.setIdNguyenLieu(coffeeBeans);
        line.setSoLuong(quantity);
        line.setGiaTien(1000L);
        return line;
    }

    private ChiTietXuatKhoRequest exportLine(long quantity) {
        ChiTietXuatKhoRequest line = new ChiTietXuatKhoRequest();
        line.setIdNguyenLieu(coffeeBeans);
        line.setSoLuong(quantity);
        return line;
    }

    // ----- VNPAY: test đóng vai VNPAY, tự ký dữ liệu bằng khóa thử -----

    private Map<String, String> vnpayAnswer(String paymentUrl, String responseCode) {
        Map<String, String> sent = UriComponentsBuilder.fromUriString(paymentUrl).build().getQueryParams().toSingleValueMap();
        Map<String, String> answer = new TreeMap<>();
        answer.put("vnp_TmnCode", "TESTCODE");
        answer.put("vnp_Amount", sent.get("vnp_Amount"));
        answer.put("vnp_TxnRef", sent.get("vnp_TxnRef"));
        answer.put("vnp_OrderInfo", "Thanh toan don hang");
        answer.put("vnp_ResponseCode", responseCode);
        answer.put("vnp_TransactionStatus", responseCode);
        answer.put("vnp_TransactionNo", "14422574");
        return answer;
    }

    private static String signedQuery(Map<String, String> params) throws Exception {
        String query = new TreeMap<>(params).entrySet().stream()
                .map(e -> e.getKey() + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8)).collect(Collectors.joining("&"));
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec("test-only-vnpay-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
        // MockMvc không đổi "+" thành dấu cách như Tomcat
        return query.replace("+", "%20") + "&vnp_SecureHash=" + HexFormat.of().formatHex(mac.doFinal(query.getBytes(StandardCharsets.UTF_8)));
    }

    private void expectIpn(String query, String code) throws Exception {
        mvc.perform(get(URI.create("/api/v1/payments/vnpay/ipn?" + query))).andExpect(status().isOk())
                .andExpect(jsonPath("$.RspCode").value(code));
    }

    @Test
    void vnpayOrderIsConfirmableOnlyAfterSignedPayment() throws Exception {
        String admin = token("boss1");
        JsonNode created = order(token("buyer"), 1, "VNPAY");
        long id = created.get("order").get("id").asLong();
        String url = created.get("paymentUrl").asText();
        assertThat(url).startsWith("https://sandbox.vnpayment.vn/").contains("vnp_Amount=4900000");
        setStatus(admin, id, "ĐÃ XÁC NHẬN").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ORDER_UNPAID"));

        Map<String, String> paid = vnpayAnswer(url, "00");
        expectIpn(signedQuery(paid).replace("vnp_Amount=4900000", "vnp_Amount=100"), "97");
        Map<String, String> wrongAmount = new TreeMap<>(paid);
        wrongAmount.put("vnp_Amount", "100");
        expectIpn(signedQuery(wrongAmount), "04");
        Map<String, String> wrongOrder = new TreeMap<>(paid);
        wrongOrder.put("vnp_TxnRef", "999999T1");
        expectIpn(signedQuery(wrongOrder), "01");
        expectIpn("vnp_TxnRef=" + id, "97");
        assertThat(orderRepository.findById(id).orElseThrow().getNgayThanhToan()).isNull();

        expectIpn(signedQuery(paid), "00");
        expectIpn(signedQuery(paid), "02");
        assertThat(orderRepository.findById(id).orElseThrow().getMaGiaoDich()).isEqualTo("14422574");
        setStatus(admin, id, "ĐÃ XÁC NHẬN").andExpect(status().isOk());
    }

    @Test
    void failedPaymentCanBeRetriedByOwnerOnly() throws Exception {
        String buyer = token("buyer");
        JsonNode created = order(buyer, 1, "VNPAY");
        long id = created.get("order").get("id").asLong();
        mvc.perform(get(URI.create("/vnpay-return?" + signedQuery(vnpayAnswer(created.get("paymentUrl").asText(), "24")))))
                .andExpect(redirectedUrl("/ho-so"));
        assertThat(orderRepository.findById(id).orElseThrow().getNgayThanhToan()).isNull();

        call(POST, "/orders/" + id + "/payment-link", token("other"), null).andExpect(status().isNotFound());
        String retry = json(call(POST, "/orders/" + id + "/payment-link", buyer, null).andExpect(status().isOk())).get("paymentUrl").asText();
        mvc.perform(get(URI.create("/vnpay-return?" + signedQuery(vnpayAnswer(retry, "00")))));
        assertThat(orderRepository.findById(id).orElseThrow().getNgayThanhToan()).isNotNull();
        call(POST, "/orders/" + id + "/payment-link", buyer, null).andExpect(status().isConflict());
    }
}
