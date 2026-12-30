package com.codegen.config;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.boot.DefaultApplicationArguments;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Issue #11：初始管理员不得保留 admin/admin123 或任何公开默认口令。
 */
class SecurityBootstrapRunnerTest {

    private final DefaultApplicationArguments args = new DefaultApplicationArguments();

    @Test
    void replacesLegacyAdmin123HashWithRandomOneTimePassword() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of(SecurityBootstrapRunner.LEGACY_ADMIN123_HASH));
        when(jdbc.update(anyString(), any(), any())).thenReturn(1);

        new SecurityBootstrapRunner(jdbc).run(args);

        ArgumentCaptor<String> newHash = ArgumentCaptor.forClass(String.class);
        verify(jdbc).update(anyString(), newHash.capture(), eq(SecurityBootstrapRunner.LEGACY_ADMIN123_HASH));
        assertFalse(new BCryptPasswordEncoder().matches("admin123", newHash.getValue()),
                "旧默认口令 admin123 必须立即失效");
    }

    @Test
    void replacesUnknownSeedHash() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForList(anyString(), eq(String.class)))
                .thenReturn(List.of(SecurityBootstrapRunner.UNKNOWN_SEED_HASH));
        when(jdbc.update(anyString(), any(), any())).thenReturn(1);

        new SecurityBootstrapRunner(jdbc).run(args);

        verify(jdbc).update(anyString(), any(), eq(SecurityBootstrapRunner.UNKNOWN_SEED_HASH));
    }

    @Test
    void leavesCustomPasswordUntouched() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        String custom = new BCryptPasswordEncoder().encode("my-own-strong-pass");
        when(jdbc.queryForList(anyString(), eq(String.class))).thenReturn(List.of(custom));

        new SecurityBootstrapRunner(jdbc).run(args);

        verify(jdbc, never()).update(anyString(), any(), any());
    }

    @Test
    void skipsWhenSecurityTableMissing() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForList(anyString(), eq(String.class))).thenThrow(new DataAccessException("no such table") {});

        assertDoesNotThrow(() -> new SecurityBootstrapRunner(jdbc).run(args));
        verify(jdbc, never()).update(anyString(), any(), any());
    }

    @Test
    void generatedPasswordIsStrongAndVaries() {
        String a = SecurityBootstrapRunner.randomPassword();
        String b = SecurityBootstrapRunner.randomPassword();
        assertTrue(a.matches("[A-HJ-NP-Za-km-z2-9]{16}"), "16 位无歧义字符");
        assertNotEquals(a, b);
    }
}
