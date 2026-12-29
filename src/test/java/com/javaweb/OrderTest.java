package com.javaweb;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javaweb.entity.GiaMonSizeEntity;
import com.javaweb.entity.HoaDonEntity;
import com.javaweb.entity.MonEntity;
import com.javaweb.entity.UserEntity;
import com.javaweb.repository.ChiTietGioHangRepository;
import com.javaweb.repository.GiaMonSizeRepository;
import com.javaweb.repository.HoaDonRepository;
import com.javaweb.repository.MonRepository;
import com.javaweb.repository.SizeRepository;
import com.javaweb.repository.TieuHaoNguyenLieuRepository;
import com.javaweb.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.config.location=optional:classpath:/none/",
        "spring.datasource.url=jdbc:h2:mem:order;MODE=MySQL",
        "spring.flyway.enabled=false", // migration viết cho MySQL, test dùng H2
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.hibernate.naming.physical-strategy=org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl",
        "spring.jpa.properties.hibernate.enable_lazy_load_no_trans=true",
        "jwt.signerKey=test-only-key-test-only-key-test-only-key-test-only-key-test-only-key",
        "app.demo-data=true"
})
@AutoConfigureMockMvc
class OrderTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired MonRepository monRepository;
    @Autowired SizeRepository sizeRepository;
    @Autowired GiaMonSizeRepository giaMonSizeRepository;
    @Autowired ChiTietGioHangRepository cartRepository;
    @Autowired HoaDonRepository orderRepository;
    @Autowired TieuHaoNguyenLieuRepository consumptionRepository;

    private UserEntity buyer;
    private MonEntity coffee;
    private Long sizeS;

    @BeforeEach
    void setUp() {
        consumptionRepository.deleteAll();
        cartRepository.deleteAll();
        orderRepository.deleteAll();
        userRepository.deleteAll();
        buyer = createUser("buyer");
        coffee = monRepository.findByTenMon("Phin Đen Đá").get(0);
        sizeS = sizeRepository.findByTenSize("S").orElseThrow().getIdSize();
    }

    private UserEntity createUser(String username) {
        UserEntity user = new UserEntity();
        user.setDangNhap(username);
        user.setHoTen(username);
        user.setLoaiUser("USER");
        return userRepository.save(user);
    }

    private void addToCart(String username, int quantity) throws Exception {
        mvc.perform(post("/api/cart/add").with(user(username).roles("USER")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"monId\":" + coffee.getIdMon() + ",\"sizeId\":" + sizeS + ",\"soLuong\":" + quantity + "}"))
                .andExpect(status().isOk());
    }

    private ResultActions checkout(String username, String payment, String extraCustomerFields) throws Exception {
        // Cố ý gửi giá, phí ship và món sai để kiểm tra server bỏ qua
        String body = "{\"paymentMethod\":\"" + payment + "\",\"customerInfo\":{" + extraCustomerFields
                + "\"fullName\":\"Nguyen A\",\"phone\":\"0912345678\",\"address\":\"1 Pho Hue\"},"
                + "\"orderDetails\":{\"shippingFee\":\"0\",\"totalAmount\":\"1\","
                + "\"items\":[{\"id\":\"1\",\"quantity\":\"99\",\"price\":\"1\",\"size\":\"S\"}]}}";
        return mvc.perform(post("/thanhtoan/orders").with(user(username).roles("USER")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private JsonNode orderDetail(Long id) throws Exception {
        return objectMapper.readTree(mvc.perform(get("/admin/donhang/" + id).with(user("a").roles("ADMIN")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
    }

    @Test
    void orderUsesServerCartAndPrices() throws Exception {
        addToCart("buyer", 1);
        addToCart("buyer", 1);
        checkout("buyer", "COD", "").andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));

        HoaDonEntity order = orderRepository.findAll().get(0);
        assertThat(order.getUser().getIdUser()).isEqualTo(buyer.getIdUser());
        assertThat(order.getTrangThai()).isEqualTo("CHỜ XÁC NHẬN");
        assertThat(order.getPhiShip()).isEqualTo(20000L);
        assertThat(order.getChiTietHoaDons()).hasSize(1);
        assertThat(order.getChiTietHoaDons().get(0).getSoLuong()).isEqualTo(2L);
        assertThat(order.getChiTietHoaDons().get(0).getDonGia()).isEqualTo(29000L);
        assertThat(cartRepository.count()).isZero();
    }

    @Test
    void cannotOrderOnBehalfOfAnotherUser() throws Exception {
        UserEntity victim = createUser("victim");
        addToCart("victim", 1);
        addToCart("buyer", 1);
        checkout("buyer", "COD", "\"id\":\"" + victim.getIdUser() + "\",").andExpect(status().isOk());

        assertThat(orderRepository.findAll().get(0).getUser().getIdUser()).isEqualTo(buyer.getIdUser());
        assertThat(cartRepository.findByIdUserId(victim.getIdUser())).hasSize(1);
    }

    @Test
    void rejectsEmptyCartAndUnsupportedPayment() throws Exception {
        checkout("buyer", "COD", "").andExpect(status().isBadRequest());
        addToCart("buyer", 1);
        checkout("buyer", "MOMO", "").andExpect(status().isBadRequest());
        assertThat(orderRepository.count()).isZero();
        assertThat(cartRepository.count()).isEqualTo(1);
    }

    @Test
    void simultaneousCheckoutsCreateOnlyOneOrder() throws Exception {
        addToCart("buyer", 1);
        Callable<Integer> request = () -> checkout("buyer", "COD", "").andReturn().getResponse().getStatus();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Integer>> results = pool.invokeAll(List.of(request, request));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(200, 400);
        } finally {
            pool.shutdown();
        }
        assertThat(orderRepository.count()).isEqualTo(1);
    }

    @Test
    void oldOrderKeepsPriceAfterMenuChange() throws Exception {
        addToCart("buyer", 1);
        checkout("buyer", "COD", "").andExpect(status().isOk());
        Long orderId = orderRepository.findAll().get(0).getIdHoaDon();

        GiaMonSizeEntity price = giaMonSizeRepository
                .findById(new GiaMonSizeEntity.GiaMonSizeId(coffee.getIdMon(), sizeS)).orElseThrow();
        price.setGiaBan(99000L);
        giaMonSizeRepository.save(price);
        try {
            assertThat(orderDetail(orderId).get("tongTien").asLong()).isEqualTo(29000L);
        } finally {
            price.setGiaBan(29000L);
            giaMonSizeRepository.save(price);
        }
    }

    @Test
    void completedOrdersAppearInReportsAndFilter() throws Exception {
        addToCart("buyer", 2);
        checkout("buyer", "COD", "").andExpect(status().isOk());
        Long orderId = orderRepository.findAll().get(0).getIdHoaDon();
        String today = LocalDate.now().toString();
        String range = "?startDate=" + today + "&endDate=" + today;

        mvc.perform(get("/admin/api/reports/summary" + range).with(user("a").roles("ADMIN")))
                .andExpect(jsonPath("$.totalOrders").value(1)).andExpect(jsonPath("$.totalRevenue").value(0));
        updateStatus(orderId, "KHÔNG CÓ").andExpect(status().isBadRequest());
        updateStatus(orderId, "HOÀN THÀNH").andExpect(status().isBadRequest());
        for (String next : List.of("ĐÃ XÁC NHẬN", "ĐANG GIAO", "HOÀN THÀNH")) {
            updateStatus(orderId, next).andExpect(status().isOk());
        }

        mvc.perform(get("/admin/api/reports/summary" + range).with(user("a").roles("ADMIN")))
                .andExpect(jsonPath("$.totalRevenue").value(58000));
        mvc.perform(get("/admin/api/reports/sales" + range).with(user("a").roles("ADMIN")))
                .andExpect(jsonPath("$[0].date").value(today)).andExpect(jsonPath("$[0].revenue").value(58000));
        mvc.perform(get("/admin/api/reports/categories" + range).with(user("a").roles("ADMIN")))
                .andExpect(jsonPath("$[0].name").value("Cà phê phin")).andExpect(jsonPath("$[0].percentage").value(100.0));
        mvc.perform(get("/admin/api/reports/top-products" + range).with(user("a").roles("ADMIN")))
                .andExpect(jsonPath("$[0].quantity").value(2));
        mvc.perform(get("/admin/donhang/filter").param("search", "nguyen").with(user("a").roles("ADMIN")))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/admin/donhang/filter").param("status", "ĐÃ HỦY").with(user("a").roles("ADMIN")))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/admin/donhang/stats").with(user("a").roles("ADMIN")))
                .andExpect(jsonPath("$.completed").value(1));
    }

    private ResultActions updateStatus(Long orderId, String newStatus) throws Exception {
        return mvc.perform(post("/admin/donhang/update-status").with(user("a").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idHoaDon\":" + orderId + ",\"trangThai\":\"" + newStatus + "\"}"));
    }

    @Test
    void productAndUserWithOrdersCannotBeDeleted() throws Exception {
        addToCart("buyer", 1);
        checkout("buyer", "COD", "").andExpect(status().isOk());
        mvc.perform(delete("/products/delete/" + coffee.getIdMon()).with(user("a").roles("ADMIN")).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/admin/users/" + buyer.getIdUser()).with(user("a").roles("ADMIN")).with(csrf()))
                .andExpect(status().isBadRequest());
        assertThat(orderRepository.count()).isEqualTo(1);
    }
}
