package com.javaweb;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.javaweb.entity.UserEntity;
import com.javaweb.repository.ChiTietGioHangRepository;
import com.javaweb.repository.HoaDonRepository;
import com.javaweb.repository.MonRepository;
import com.javaweb.repository.NguyenLieuRepository;
import com.javaweb.repository.RefreshTokenRepository;
import com.javaweb.repository.SizeRepository;
import com.javaweb.repository.TieuHaoNguyenLieuRepository;
import com.javaweb.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Gọi REST API đúng như client thật: đăng nhập lấy JWT rồi gửi trong header Authorization. */
@SpringBootTest(properties = {
        "spring.config.location=optional:classpath:/none/",
        "spring.datasource.url=jdbc:h2:mem:api;MODE=MySQL",
        "spring.flyway.enabled=false", // migration viết cho MySQL, test dùng H2
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.hibernate.naming.physical-strategy=org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl",
        "spring.jpa.properties.hibernate.enable_lazy_load_no_trans=true",
        "spring.jpa.properties.hibernate.default_batch_fetch_size=50",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=warn",
        "springdoc.paths-to-match=/api/v1/**",
        "jwt.signerKey=test-only-key-test-only-key-test-only-key-test-only-key-test-only-key",
        "app.vnpay.tmn-code=TESTCODE",
        "app.vnpay.hash-secret=test-only-vnpay-secret",
        "app.demo-data=true"
})
@AutoConfigureMockMvc
abstract class ApiTestBase {
    static final String DELIVERY = "\"receiverName\":\"Nguyen A\",\"receiverPhone\":\"0912345678\",\"address\":\"1 Pho Hue\"";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired UserRepository userRepository;
    @Autowired MonRepository monRepository;
    @Autowired SizeRepository sizeRepository;
    @Autowired ChiTietGioHangRepository cartRepository;
    @Autowired HoaDonRepository orderRepository;
    @Autowired RefreshTokenRepository refreshTokenRepository;
    @Autowired NguyenLieuRepository ingredientRepository;
    @Autowired TieuHaoNguyenLieuRepository consumptionRepository;

    Long coffeeId;
    Long sizeS;
    Long coffeeBeans;

    @BeforeEach
    void cleanUp() {
        consumptionRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        cartRepository.deleteAll();
        orderRepository.deleteAll();
        userRepository.deleteAll();
        createUser("buyer", "USER");
        createUser("other", "USER");
        createUser("boss1", "ADMIN");
        coffeeId = monRepository.findByTenMon("Phin Đen Đá").get(0).getIdMon();
        sizeS = sizeRepository.findByTenSize("S").orElseThrow().getIdSize();
        coffeeBeans = ingredientRepository.findByTenNguyenLieu("Cà phê hạt").getIdNguyenLieu();
        setStock(1000);
    }

    UserEntity createUser(String username, String role) {
        UserEntity user = new UserEntity();
        user.setDangNhap(username);
        user.setHoTen(username);
        user.setLoaiUser(role);
        user.setMatKhau(passwordEncoder.encode("password1"));
        return userRepository.save(user);
    }

    long stock() {
        return ingredientRepository.findById(coffeeBeans).orElseThrow().getSoLuong();
    }

    void setStock(long quantity) {
        var ingredient = ingredientRepository.findById(coffeeBeans).orElseThrow();
        ingredient.setSoLuong(quantity);
        ingredientRepository.save(ingredient);
    }

    ResultActions call(HttpMethod method, String path, String token, String body) throws Exception {
        MockHttpServletRequestBuilder builder = request(method, "/api/v1" + path);
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mvc.perform(builder);
    }

    JsonNode json(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }

    JsonNode login(String username) throws Exception {
        return json(call(HttpMethod.POST, "/auth/login", null,
                "{\"username\":\"" + username + "\",\"password\":\"password1\"}").andExpect(status().isOk()));
    }

    String token(String username) throws Exception {
        return login(username).get("accessToken").asText();
    }

    /** Thêm món vào giỏ rồi đặt hàng, trả về cả nội dung phản hồi. */
    JsonNode order(String token, int quantity, String paymentMethod) throws Exception {
        call(HttpMethod.POST, "/cart/items", token,
                "{\"productId\":" + coffeeId + ",\"sizeId\":" + sizeS + ",\"quantity\":" + quantity + "}").andExpect(status().isOk());
        return json(call(HttpMethod.POST, "/orders", token, "{" + DELIVERY + ",\"paymentMethod\":\"" + paymentMethod + "\"}")
                .andExpect(status().isCreated()));
    }

    ResultActions setStatus(String adminToken, long orderId, String newStatus) throws Exception {
        return call(HttpMethod.PATCH, "/admin/orders/" + orderId + "/status", adminToken, "{\"status\":\"" + newStatus + "\"}");
    }
}
