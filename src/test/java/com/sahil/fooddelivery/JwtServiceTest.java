package com.sahil.fooddelivery;

import com.sahil.fooddelivery.security.JwtService;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private final JwtService jwtService = new JwtService(
            "dGVzdF9zZWNyZXRfa2V5X2Zvcl9mb29kX2RlbGl2ZXJ5X2JhY2tlbmQ=",
            3_600_000L);

    @Test
    void generatesAndParsesToken() {
        String token = jwtService.generateToken("owner@example.com", "RESTAURANT_OWNER");
        assertThat(token).isNotBlank();
        assertThat(jwtService.extractEmail(token)).isEqualTo("owner@example.com");
        assertThat(jwtService.isTokenValid(token, "owner@example.com")).isTrue();
    }

    @Test
    void rejectsTokenForWrongUser() {
        String token = jwtService.generateToken("owner@example.com", "RESTAURANT_OWNER");
        assertThat(jwtService.isTokenValid(token, "someone@example.com")).isFalse();
    }
}
