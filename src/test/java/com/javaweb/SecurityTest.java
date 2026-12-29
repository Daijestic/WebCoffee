package com.javaweb;

import com.javaweb.dto.request.UserRequest;
import com.javaweb.entity.UserEntity;
import com.javaweb.exception.ApplicationException;
import com.javaweb.model.FileUploads;
import com.javaweb.repository.UserRepository;
import com.javaweb.service.UsersService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.config.location=optional:classpath:/none/",
        "spring.datasource.url=jdbc:h2:mem:security;MODE=MySQL",
        "spring.flyway.enabled=false", // migration viết cho MySQL, test dùng H2
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.hibernate.naming.physical-strategy=org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl",
        "spring.jpa.properties.hibernate.enable_lazy_load_no_trans=true",
        "jwt.signerKey=test-only-key-test-only-key-test-only-key-test-only-key-test-only-key"
})
@AutoConfigureMockMvc
class SecurityTest {

    @TempDir
    static Path uploadDir;

    @DynamicPropertySource
    static void uploadPath(DynamicPropertyRegistry registry) {
        registry.add("upload.path", () -> uploadDir.resolve("img").toString());
    }

    @Autowired MockMvc mvc;
    @Autowired UsersService usersService;
    @Autowired UserRepository userRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired FileUploads fileUploads;
    @Autowired ObjectMapper objectMapper;

    private void register(String json) throws Exception {
        mvc.perform(post("/dangky").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());
    }

    @Test
    void noDefaultAccounts() {
        assertThat(userRepository.findByDangNhap("admin").isPresent()).isFalse();
        assertThat(userRepository.findByDangNhap("user").isPresent()).isFalse();
    }

    @Test
    void registerIgnoresPrivilegedFields() throws Exception {
        register("{\"username\":\"victim\",\"password\":\"password1\",\"hoTen\":\"Victim\"}");
        Long victimId = userRepository.findByDangNhap("victim").orElseThrow().getIdUser();

        register("{\"id\":\"" + victimId + "\",\"username\":\"attacker\",\"password\":\"password1\","
                + "\"hoTen\":\"Attacker\",\"roles\":[\"ADMIN\"],\"diemTichLuy\":9999}");

        UserEntity attacker = userRepository.findByDangNhap("attacker").orElseThrow();
        assertThat(attacker.getLoaiUser()).isEqualTo("USER");
        assertThat(attacker.getDiemTichLuy()).isNull();
        assertThat(userRepository.findById(victimId).orElseThrow().getHoTen()).isEqualTo("Victim");
    }

    @Test
    void registerRequiresPassword() throws Exception {
        mvc.perform(post("/dangky").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"nopassword\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void staffAndProductDeletionAreAdminOnly() throws Exception {
        mvc.perform(get("/staff").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/staff")).andExpect(status().isUnauthorized());
        mvc.perform(get("/staff").with(user("u").roles("USER"))).andExpect(status().isForbidden());
        mvc.perform(get("/staff").with(user("a").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(delete("/products/delete/1").with(user("u").roles("USER")).with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    void checkoutRequiresLoginButPublicPagesDoNot() throws Exception {
        mvc.perform(get("/thanhtoan").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/dangky")).andExpect(status().isOk());
        mvc.perform(get("/muangay")).andExpect(status().isOk());
    }

    @Test
    void addingUserRequiresCsrfToken() throws Exception {
        String body = "{\"username\":\"byadmin\",\"password\":\"password1\",\"roles\":[\"USER\"]}";
        mvc.perform(post("/admin/users/add").with(user("a").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(post("/admin/users/add").with(user("a").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
    }

    @Test
    void blankPasswordOnUpdateKeepsOldPassword() throws Exception {
        register("{\"username\":\"editme\",\"password\":\"password1\"}");
        UserRequest request = new UserRequest();
        request.setId(userRepository.findByDangNhap("editme").orElseThrow().getIdUser().toString());
        request.setUsername("editme");
        request.setPassword("");
        request.setRoles(Set.of("USER"));
        usersService.update(request);

        String hash = userRepository.findByDangNhap("editme").orElseThrow().getMatKhau();
        assertThat(passwordEncoder.matches("password1", hash)).isTrue();
        assertThat(passwordEncoder.matches("", hash)).isFalse();
    }

    @Test
    void profileChangesOnlyAffectLoggedInUser() throws Exception {
        register("{\"username\":\"owner1\",\"password\":\"password1\",\"hoTen\":\"Owner\"}");
        register("{\"username\":\"other1\",\"password\":\"password1\",\"hoTen\":\"Other\"}");
        String ownerId = userRepository.findByDangNhap("owner1").orElseThrow().getIdUser().toString();

        mvc.perform(post("/cap-nhat-ho-so").with(user("other1").roles("USER")).with(csrf())
                .param("id", ownerId).param("username", "owner1").param("hoTen", "Hacked"));
        mvc.perform(post("/doi-mat-khau").with(user("other1").roles("USER")).with(csrf())
                .param("id", ownerId).param("username", "owner1").param("currentPassword", "password1")
                .param("newPassword", "password2").param("confirmPassword", "password2"));

        UserEntity owner = userRepository.findByDangNhap("owner1").orElseThrow();
        assertThat(owner.getHoTen()).isEqualTo("Owner");
        assertThat(passwordEncoder.matches("password1", owner.getMatKhau())).isTrue();
        assertThat(userRepository.findByDangNhap("other1").orElseThrow().getHoTen()).isEqualTo("Hacked");
    }

    @Test
    void adminFormRoleIsStoredWithoutPrefixAndUnknownRoleIsRejected() throws Exception {
        mvc.perform(post("/admin/users/add").with(user("a").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"staff1\",\"password\":\"password1\",\"roles\":[\"ROLE_STAFF\"]}"))
                .andExpect(status().isCreated());
        assertThat(userRepository.findByDangNhap("staff1").orElseThrow().getLoaiUser()).isEqualTo("STAFF");

        mvc.perform(post("/admin/users/add").with(user("a").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"staff2\",\"password\":\"password1\",\"roles\":[\"BOSS\"]}"))
                .andExpect(status().isBadRequest());
        assertThat(userRepository.findByDangNhap("staff2")).isEmpty();
    }

    @Test
    void passwordHashIsNeverSerialized() throws Exception {
        UserEntity taiKhoan = new UserEntity();
        taiKhoan.setMatKhau("secret-hash");
        assertThat(objectMapper.writeValueAsString(taiKhoan)).doesNotContain("secret-hash");
    }

    @Test
    void uploadIgnoresClientFileNameAndRejectsNonImages() throws Exception {
        String name = fileUploads.fileUpload(new MockMultipartFile("file", "../evil.png", "image/png", new byte[]{1}));
        assertThat(name).matches("[0-9a-f-]{36}\\.png");
        assertThat(Files.exists(uploadDir.resolve("img").resolve(name))).isTrue();
        assertThat(Files.exists(uploadDir.resolve("evil.png"))).isFalse();
        assertThatThrownBy(() -> fileUploads.fileUpload(
                new MockMultipartFile("file", "x.html", "text/html", new byte[]{1})))
                .isInstanceOf(ApplicationException.class);
    }
}
