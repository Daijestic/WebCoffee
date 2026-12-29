package com.javaweb.service;

import org.springframework.security.authentication.InternalAuthenticationServiceException;
import com.javaweb.entity.RefreshTokenEntity;
import com.javaweb.entity.UserEntity;
import com.javaweb.exception.ApplicationException;
import com.javaweb.exception.ErrorCode;
import com.javaweb.repository.RefreshTokenRepository;
import com.javaweb.repository.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Đăng nhập cho REST API: access token (JWT) hạn ngắn và refresh token dùng một lần.
 */
@Service
public class TokenService {
    public static final String ISSUER = "webcoffee";

    private final AuthenticationConfiguration authenticationConfiguration;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtEncoder jwtEncoder;
    private final Duration accessTokenTtl;
    private final Duration refreshTokenTtl;
    private final SecureRandom random = new SecureRandom();

    public record Tokens(String accessToken, String refreshToken, long expiresInSeconds) {
    }

    public TokenService(AuthenticationConfiguration authenticationConfiguration, UserRepository userRepository,
                        RefreshTokenRepository refreshTokenRepository,
                        @Value("${jwt.signerKey}") String signerKey,
                        @Value("${jwt.access-token-ttl:15m}") Duration accessTokenTtl,
                        @Value("${jwt.refresh-token-ttl:7d}") Duration refreshTokenTtl) {
        this.authenticationConfiguration = authenticationConfiguration;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(signerKey.getBytes(StandardCharsets.UTF_8)));
        this.accessTokenTtl = accessTokenTtl;
        this.refreshTokenTtl = refreshTokenTtl;
    }

    @Transactional
    public Tokens login(String username, String password) {
        authenticate(username, password);
        UserEntity user = userRepository.findByDangNhap(username)
                .orElseThrow(() -> new ApplicationException(ErrorCode.INVALID_CREDENTIALS));
        refreshTokenRepository.deleteExpiredOfUser(user.getIdUser(), new Date());
        return issue(user, UUID.randomUUID().toString());
    }

    /**
     * Đổi refresh token lấy cặp mới. Token cũ được dùng lại nghĩa là có thể đã bị lộ,
     * nên thu hồi cả phiên. Không rollback khi ném lỗi để việc thu hồi được lưu lại.
     */
    @Transactional(noRollbackFor = ApplicationException.class)
    public Tokens refresh(String refreshToken) {
        String hash = hash(refreshToken);
        Date now = new Date();
        RefreshTokenEntity current = refreshTokenRepository.findByMaBam(hash)
                .orElseThrow(() -> new ApplicationException(ErrorCode.INVALID_REFRESH_TOKEN));
        // Đổi mật khẩu cũng khóa dòng này, nên không có token mới nào lọt ra sau khi đã thu hồi
        UserEntity user = userRepository.findByIdForUpdate(current.getIdUser())
                .orElseThrow(() -> new ApplicationException(ErrorCode.INVALID_REFRESH_TOKEN));
        boolean consumed = refreshTokenRepository.consume(hash, now) == 1;
        if (!consumed) {
            refreshTokenRepository.revokeSession(current.getPhienDangNhap(), now);
            throw new ApplicationException(ErrorCode.INVALID_REFRESH_TOKEN);
        }
        return issue(user, current.getPhienDangNhap());
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByMaBam(hash(refreshToken))
                .ifPresent(token -> refreshTokenRepository.revokeSession(token.getPhienDangNhap(), new Date()));
    }

    private void authenticate(String username, String password) {
        try {
            authenticationConfiguration.getAuthenticationManager()
                    .authenticate(UsernamePasswordAuthenticationToken.unauthenticated(username, password));
        } catch (InternalAuthenticationServiceException e) {
            throw e; // lỗi hệ thống (ví dụ mất kết nối cơ sở dữ liệu), không phải sai mật khẩu
        } catch (AuthenticationException e) {
            // Một lỗi chung cho sai tài khoản và sai mật khẩu, để không dò được tài khoản nào tồn tại
            throw new ApplicationException(ErrorCode.INVALID_CREDENTIALS);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private Tokens issue(UserEntity user, String session) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.getDangNhap())
                .claim("scope", user.getLoaiUser())
                .issuedAt(now)
                .expiresAt(now.plus(accessTokenTtl))
                .build();
        String accessToken = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS512).build(), claims)).getTokenValue();

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String refreshToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        RefreshTokenEntity entity = new RefreshTokenEntity();
        entity.setMaBam(hash(refreshToken));
        entity.setPhienDangNhap(session);
        entity.setIdUser(user.getIdUser());
        entity.setHetHan(Date.from(now.plus(refreshTokenTtl)));
        refreshTokenRepository.save(entity);
        return new Tokens(accessToken, refreshToken, accessTokenTtl.toSeconds());
    }

    // Token đã là 256 bit ngẫu nhiên nên SHA-256 là đủ, không cần hàm băm chậm như với mật khẩu
    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
