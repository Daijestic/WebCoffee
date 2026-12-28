package com.javaweb;

import com.javaweb.dto.request.UserRequest;
import com.javaweb.entity.TaiKhoanEntity;
import com.javaweb.exception.ApplicationException;
import com.javaweb.model.FileUploads;
import com.javaweb.repository.KhachHangRepository;
import com.javaweb.repository.TaiKhoanRespository;
import com.javaweb.service.KhachHangService;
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
        "spring.datasource.url=jdbc:h2:mem:test;MODE=MySQL",
        "spring.jpa.hibernate.ddl-auto=create-drop",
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
    @Autowired KhachHangService khachHangService;
    @Autowired KhachHangRepository khachHangRepository;
    @Autowired TaiKhoanRespository taiKhoanRespository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired FileUploads fileUploads;
    @Autowired ObjectMapper objectMapper;

    private void register(String json) throws Exception {
        mvc.perform(post("/dangky").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());
    }

    @Test
    void noDefaultAccounts() {
        assertThat(taiKhoanRespository.existsByUsername("admin")).isFalse();
        assertThat(taiKhoanRespository.existsByUsername("user")).isFalse();
    }

    @Test
    void registerIgnoresPrivilegedFields() throws Exception {
        register("{\"username\":\"victim\",\"password\":\"password1\",\"hoTen\":\"Victim\"}");
        Long victimId = taiKhoanRespository.findByUsername("victim").orElseThrow().getKhachHang().getId();

        register("{\"id\":\"" + victimId + "\",\"username\":\"attacker\",\"password\":\"password1\","
                + "\"hoTen\":\"Attacker\",\"roles\":[\"ADMIN\"],\"diemTichLuy\":9999}");

        TaiKhoanEntity attacker = taiKhoanRespository.findByUsername("attacker").orElseThrow();
        assertThat(attacker.getRoles()).containsExactly("USER");
        assertThat(attacker.getKhachHang().getDiemTichLuy()).isNull();
        assertThat(khachHangRepository.findById(victimId).orElseThrow().getHoTen()).isEqualTo("Victim");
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
        mvc.perform(delete("/api/mon/1").with(user("u").roles("USER")).with(csrf())).andExpect(status().isForbidden());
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
        request.setId(taiKhoanRespository.findByUsername("editme").orElseThrow().getKhachHang().getId().toString());
        request.setUsername("editme");
        request.setPassword("");
        request.setRoles(Set.of("USER"));
        khachHangService.update(request);

        String hash = taiKhoanRespository.findByUsername("editme").orElseThrow().getPassword();
        assertThat(passwordEncoder.matches("password1", hash)).isTrue();
        assertThat(passwordEncoder.matches("", hash)).isFalse();
    }

    @Test
    void passwordHashIsNeverSerialized() throws Exception {
        TaiKhoanEntity taiKhoan = new TaiKhoanEntity();
        taiKhoan.setPassword("secret-hash");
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
