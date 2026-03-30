package com.ecommerce.userservice;

import com.ecommerce.userservice.security.JwtUtil;
import org.junit.jupiter.api.*;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JwtUtil Unit Tests")
class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "4b5e6a7b8c9d0e1f2a3b4c5d6e7f8a9b0c1d2e3f4a5b6c7d8e9f0a1b2c3d4e5f");
    }

    @Test
    @DisplayName("Should generate a non-null token")
    void generateToken_ReturnsToken() {
        String token = jwtUtil.generateToken("rahul@example.com", "USER");
        assertThat(token).isNotNull().isNotBlank();
    }

    @Test
    @DisplayName("Should extract correct email from token")
    void extractEmail_ReturnsCorrectEmail() {
        String token = jwtUtil.generateToken("rahul@example.com", "USER");
        String email = jwtUtil.extractEmail(token);
        assertThat(email).isEqualTo("rahul@example.com");
    }

    @Test
    @DisplayName("Should extract correct role from token")
    void extractRole_ReturnsCorrectRole() {
        String token = jwtUtil.generateToken("rahul@example.com", "ADMIN");
        String role = jwtUtil.extractRole(token);
        assertThat(role).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("Should validate a valid token")
    void isTokenValid_ValidToken_ReturnsTrue() {
        String token = jwtUtil.generateToken("rahul@example.com", "USER");
        assertThat(jwtUtil.isTokenValid(token)).isTrue();
    }

    @Test
    @DisplayName("Should reject a tampered token")
    void isTokenValid_TamperedToken_ReturnsFalse() {
        String token = jwtUtil.generateToken("rahul@example.com", "USER");
        String tampered = token + "tampered";
        assertThat(jwtUtil.isTokenValid(tampered)).isFalse();
    }

    @Test
    @DisplayName("Should reject a blank token")
    void isTokenValid_BlankToken_ReturnsFalse() {
        assertThat(jwtUtil.isTokenValid("")).isFalse();
    }

    @Test
    @DisplayName("Two tokens for same email should be different (different issued-at time)")
    void generateToken_TwoTokens_AreDifferent() throws InterruptedException {
        String token1 = jwtUtil.generateToken("rahul@example.com", "USER");
        Thread.sleep(1000);
        String token2 = jwtUtil.generateToken("rahul@example.com", "USER");
        assertThat(token1).isNotEqualTo(token2);
    }
}
