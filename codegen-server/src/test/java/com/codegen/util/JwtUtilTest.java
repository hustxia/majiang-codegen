package com.codegen.util;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Issue #11：默认 JWT 密钥不得再以 WARN 放行，必须拒绝启动。
 */
class JwtUtilTest {

    private static final String STRONG_SECRET = "unit-test-only-strong-secret-0123456789abcdef";

    private JwtUtil util(String secret, String... activeProfiles) {
        JwtUtil util = new JwtUtil();
        MockEnvironment env = new MockEnvironment();
        env.setActiveProfiles(activeProfiles);
        ReflectionTestUtils.setField(util, "environment", env);
        ReflectionTestUtils.setField(util, "secret", secret);
        ReflectionTestUtils.setField(util, "expireHours", 2L);
        return util;
    }

    @Test
    void rejectsBlankSecretWithoutDevProfile() {
        JwtUtil util = util("");
        IllegalStateException ex = assertThrows(IllegalStateException.class, util::validateSecret);
        assertTrue(ex.getMessage().contains("JWT_SECRET"));
    }

    @Test
    void rejectsLegacyPublicSecretInProd() {
        JwtUtil util = util(JwtUtil.LEGACY_PUBLIC_SECRET, "prod");
        assertThrows(IllegalStateException.class, util::validateSecret);
    }

    @Test
    void rejectsShortSecret() {
        JwtUtil util = util("too-short-secret", "prod");
        assertThrows(IllegalStateException.class, util::validateSecret);
    }

    @Test
    void prodAcceptsStrongCustomSecret() {
        JwtUtil util = util(STRONG_SECRET, "prod");
        util.validateSecret();
        String token = util.generateToken(1L, "admin");
        assertEquals(1L, util.userIdOf(token));
        assertEquals("admin", util.usernameOf(token));
    }

    @Test
    void devProfileUsesEphemeralSecretAndNeverThePublicOne() {
        JwtUtil a = util("", "test");
        JwtUtil b = util(JwtUtil.LEGACY_PUBLIC_SECRET, "h2");
        a.validateSecret();
        b.validateSecret();
        assertNotEquals(JwtUtil.LEGACY_PUBLIC_SECRET, ReflectionTestUtils.getField(a, "secret"));
        assertNotEquals(JwtUtil.LEGACY_PUBLIC_SECRET, ReflectionTestUtils.getField(b, "secret"));
        assertNotEquals(ReflectionTestUtils.getField(a, "secret"),
                ReflectionTestUtils.getField(b, "secret"));
        assertEquals(7L, a.userIdOf(a.generateToken(7L, "alice")));
        assertThrows(Exception.class, () -> b.parseToken(a.generateToken(7L, "alice")));
    }
}
