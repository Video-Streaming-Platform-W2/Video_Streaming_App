package com.videostreaming.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.videostreaming.entity.Role;
import com.videostreaming.entity.User;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    @Test
    void generatesAndValidatesToken() {
        JwtService jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtSecret",
                "test-secret-that-is-long-enough-for-hmac-signing-123456");
        ReflectionTestUtils.setField(jwtService, "expirationMs", 60_000L);

        User user = new User();
        user.setUserId(10);
        user.setEmail("viewer@example.com");
        user.setRole(Role.USER);

        String token = jwtService.generateToken(user);
        UserDetails details = new org.springframework.security.core.userdetails.User(
                user.getEmail(), "unused", List.of(new SimpleGrantedAuthority("ROLE_USER")));

        assertThat(jwtService.extractEmail(token)).isEqualTo(user.getEmail());
        assertThat(jwtService.isTokenValid(token, details)).isTrue();
    }
}
