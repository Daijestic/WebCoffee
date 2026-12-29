package com.javaweb;

import com.fasterxml.jackson.databind.JsonNode;
import com.javaweb.dto.request.PasswordChangeRequest;
import com.javaweb.entity.UserEntity;
import com.javaweb.service.UsersService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiTest extends ApiTestBase {

    @Autowired UsersService usersService;
    @Autowired EntityManagerFactory entityManagerFactory;

    @Test
    void productsArePublicPagedAndFiltered() throws Exception {
        call(GET, "/products?size=5", null, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(5)).andExpect(jsonPath("$.totalItems").value(11))
                .andExpect(jsonPath("$.totalPages").value(3)).andExpect(jsonPath("$.items[0].prices[0].price").value(29000));
        call(GET, "/products?category=Freeze", null, null).andExpect(jsonPath("$.totalItems").value(2));
        call(GET, "/products/" + coffeeId, null, null).andExpect(jsonPath("$.name").value("Phin Đen Đá"));
    }

    @Test
    void errorsShareOneJsonFormat() throws Exception {
        call(GET, "/products/999999", null, null).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("MON_NOT_EXIST")).andExpect(jsonPath("$.path").value("/api/v1/products/999999"));
        call(GET, "/products?size=51", null, null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields.size").exists());
        call(GET, "/products/abc", null, null).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        call(POST, "/auth/login", null, "{bad json").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("BAD_REQUEST"));
        call(GET, "/khong-co", token("buyer"), null).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        call(POST, "/auth/register", null, "{\"username\":\"abc\",\"password\":\"123\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.username").exists()).andExpect(jsonPath("$.fields.password").exists())
                .andExpect(jsonPath("$.fields.fullName").exists());
    }

    @Test
    void unknownWebPageReturns404() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/khong-co-trang-nay"))
                .andExpect(status().isNotFound());
    }

    @Test
    void registerThenLogin() throws Exception {
        String body = "{\"username\":\"newbie\",\"password\":\"password1\",\"fullName\":\"New\",\"roles\":[\"ADMIN\"]}";
        call(POST, "/auth/register", null, body).andExpect(status().isCreated()).andExpect(jsonPath("$.password").doesNotExist());
        call(POST, "/auth/register", null, body).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("USER_EXIST"));
        call(GET, "/admin/orders", token("newbie"), null).andExpect(status().isForbidden());
    }

    @Test
    void wrongUsernameAndWrongPasswordLookTheSame() throws Exception {
        JsonNode wrongPassword = json(call(POST, "/auth/login", null, "{\"username\":\"buyer\",\"password\":\"wrong-one\"}")
                .andExpect(status().isUnauthorized()));
        JsonNode wrongUser = json(call(POST, "/auth/login", null, "{\"username\":\"nobody\",\"password\":\"wrong-one\"}")
                .andExpect(status().isUnauthorized()));
        assertThat(wrongUser.get("code")).isEqualTo(wrongPassword.get("code"));
        assertThat(wrongUser.get("message")).isEqualTo(wrongPassword.get("message"));
    }

    @Test
    void accountWithoutPasswordCannotLogIn() throws Exception {
        UserEntity social = new UserEntity();
        social.setDangNhap("social");
        social.setLoaiUser("USER");
        userRepository.save(social);
        call(POST, "/auth/login", null, "{\"username\":\"social\",\"password\":\"password1\"}").andExpect(status().isUnauthorized());
    }

    @Test
    void apiRequiresJwtAndIgnoresWebSession() throws Exception {
        call(GET, "/cart", null, null).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        call(GET, "/cart", "abc.def.ghi", null).andExpect(status().isUnauthorized());
        String token = token("buyer");
        call(GET, "/cart", token.substring(0, token.length() - 4) + "AAAA", null).andExpect(status().isUnauthorized());
        call(GET, "/admin/orders", token, null).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCESS_DENIED"));
        call(GET, "/cart", token("boss1"), null).andExpect(status().isForbidden());

        // Đăng nhập bằng form ở trang web rồi dùng cookie đó gọi API
        var session = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/datdouong")
                .with(user("buyer").roles("USER"))).andReturn().getRequest().getSession();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/v1/cart")
                .session((org.springframework.mock.web.MockHttpSession) session)).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokenWorksOnceAndReuseRevokesSession() throws Exception {
        String first = login("buyer").get("refreshToken").asText();
        assertThat(refreshTokenRepository.findAll().get(0).getMaBam()).isNotEqualTo(first).hasSize(64);

        String second = json(refresh(first).andExpect(status().isOk())).get("refreshToken").asText();
        assertThat(second).isNotEqualTo(first);
        refresh(first).andExpect(status().isUnauthorized());
        refresh(second).andExpect(status().isUnauthorized());
        refresh("khong-ton-tai").andExpect(status().isUnauthorized());
    }

    @Test
    void simultaneousRefreshesIssueOnlyOneToken() throws Exception {
        String token = login("buyer").get("refreshToken").asText();
        Callable<Integer> request = () -> refresh(token).andReturn().getResponse().getStatus();
        try (var pool = Executors.newFixedThreadPool(2)) {
            var results = pool.invokeAll(List.of(request, request));
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(200, 401);
        }
    }

    @Test
    void logoutAndPasswordChangeRevokeRefreshTokens() throws Exception {
        String laptop = login("buyer").get("refreshToken").asText();
        String phone = login("buyer").get("refreshToken").asText();
        call(POST, "/auth/logout", null, "{\"refreshToken\":\"" + laptop + "\"}").andExpect(status().isNoContent());
        refresh(laptop).andExpect(status().isUnauthorized());
        phone = json(refresh(phone).andExpect(status().isOk())).get("refreshToken").asText();

        PasswordChangeRequest change = new PasswordChangeRequest();
        change.setUsername("buyer");
        change.setCurrentPassword("password1");
        change.setNewPassword("password2");
        usersService.changePassword(change);
        refresh(phone).andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions refresh(String token) throws Exception {
        return call(POST, "/auth/refresh", null, "{\"refreshToken\":\"" + token + "\"}");
    }

    @Test
    void cartEnforcesQuantityAndOwnership() throws Exception {
        String token = token("buyer");
        String item = "{\"productId\":" + coffeeId + ",\"sizeId\":" + sizeS + ",\"quantity\":%d}";
        String path = "/cart/items/" + coffeeId + "/" + sizeS;
        call(POST, "/cart/items", token, item.formatted(98)).andExpect(status().isOk()).andExpect(jsonPath("$.subtotal").value(98 * 29000));
        call(POST, "/cart/items", token, item.formatted(2)).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("QUANTITY_INVALID"));
        call(POST, "/cart/items", token, item.formatted(0)).andExpect(status().isBadRequest());
        call(PATCH, path, token("other"), "{\"quantity\":1}").andExpect(status().isNotFound());
        call(PATCH, path, token, "{\"quantity\":3}").andExpect(jsonPath("$.items[0].quantity").value(3));
        call(DELETE, path, token, null).andExpect(jsonPath("$.items.length()").value(0));
        // Tiramisu chỉ bán size S
        Long tiramisu = monRepository.findByTenMon("Tiramisu").get(0).getIdMon();
        call(POST, "/cart/items", token, "{\"productId\":" + tiramisu + ",\"sizeId\":" + (sizeS + 1) + ",\"quantity\":1}")
                .andExpect(status().isNotFound());
    }

    @Test
    void ordersAreVisibleOnlyToTheirOwner() throws Exception {
        String buyer = token("buyer");
        call(POST, "/orders", buyer, "{" + DELIVERY + ",\"paymentMethod\":\"COD\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CART_EMPTY"));
        call(POST, "/cart/items", buyer, "{\"productId\":" + coffeeId + ",\"sizeId\":" + sizeS + ",\"quantity\":2}");
        JsonNode created = json(call(POST, "/orders", buyer, "{" + DELIVERY + ",\"paymentMethod\":\"COD\"}")
                .andExpect(status().isCreated()).andExpect(header().string("Location", startsWith("/api/v1/orders/")))
                .andExpect(jsonPath("$.order.total").value(2 * 29000 + 20000)));
        long id = created.get("order").get("id").asLong();

        call(GET, "/orders/" + id, buyer, null).andExpect(status().isOk());
        call(GET, "/orders/" + id, token("other"), null).andExpect(status().isNotFound());
        call(GET, "/orders", token("other"), null).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void openApiListsOnlyRestEndpoints() throws Exception {
        JsonNode paths = json(mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/v3/api-docs"))
                .andExpect(status().isOk())).get("paths");
        assertThat(paths.fieldNames()).toIterable().isNotEmpty().allMatch(path -> path.startsWith("/api/v1/"));
    }

    /** Số câu SQL không được tăng theo số đơn hàng (lỗi N+1). */
    @Test
    void queryCountDoesNotGrowWithOrders() throws Exception {
        String buyer = token("buyer");
        order(buyer, 1, "COD");
        long usersPage = countQueries("/admin/users");
        long summary = countQueries("/admin/api/reports/summary?startDate=2020-01-01&endDate=2099-12-31");
        for (int i = 0; i < 5; i++) {
            order(token("other"), 1, "COD");
            order(buyer, 1, "COD");
        }
        assertThat(countQueries("/admin/users")).isEqualTo(usersPage).isLessThanOrEqualTo(3);
        assertThat(countQueries("/admin/api/reports/summary?startDate=2020-01-01&endDate=2099-12-31")).isEqualTo(summary).isLessThanOrEqualTo(4);
        assertThat(countQueries("/admin/donhang")).isLessThanOrEqualTo(12);
    }

    private long countQueries(String url) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(url).with(user("boss1").roles("ADMIN")))
                .andExpect(status().isOk());
        return statistics.getPrepareStatementCount();
    }
}
