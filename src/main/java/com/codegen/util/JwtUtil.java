package com.codegen.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;

/**
 * JWT 工具类
 *
 * <p>Issue #11：历史上 application.yml 内置了公开默认密钥且只打 WARN，
 * 任何人都可用它签发 userId=1 的管理员 token。现在默认密钥彻底移除：
 * 未提供安全 JWT_SECRET 时直接拒绝启动，仅本机开发/测试 profile 允许
 * 生成进程内随机临时密钥（重启即失效，不写入日志、不可跨进程复用）。
 */
@Component
public class JwtUtil {

    private static final Logger log = LoggerFactory.getLogger(JwtUtil.class);

    /** 历史公开默认值，显式拉黑：即使被注入也不允许用于签发 token。 */
    static final String LEGACY_PUBLIC_SECRET = "codegen-platform-jwt-secret-key-2026-very-long";

    /** HS256 至少需要 256 bit（32 字节）密钥。 */
    private static final int MIN_SECRET_BYTES = 32;

    @Autowired(required = false)
    private Environment environment;

    @Value("${jwt.secret:}")
    private String secret;

    @Value("${jwt.expire-hours:24}")
    private Long expireHours;

    @PostConstruct
    void validateSecret() {
        String current = secret == null ? "" : secret.trim();
        boolean devOnly = isDevOnlyProfile();
        if (current.isEmpty() || LEGACY_PUBLIC_SECRET.equals(current)) {
            if (devOnly) {
                this.secret = ephemeralSecret();
                log.warn("jwt.secret 未配置或命中历史公开默认值；当前为开发/测试 profile，"
                        + "已改用进程内随机临时密钥（重启后所有 token 失效，禁止用于任何共享环境）");
                return;
            }
            throw new IllegalStateException("拒绝启动：JWT_SECRET 未设置或使用了公开默认密钥。"
                    + "请设置至少 32 字符的随机密钥（例如 openssl rand -hex 32），"
                    + "详见 docs/quick-start-docker.md");
        }
        if (current.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("拒绝启动：JWT_SECRET 长度不足 32 字节（HS256 要求），"
                    + "请更换足够长的随机密钥");
        }
    }

    /** 仅 test/h2/local/dev profile 允许临时密钥；一旦含 prod/production 即视为生产环境。 */
    boolean isDevOnlyProfile() {
        if (environment == null) {
            return false;
        }
        String[] active = environment.getActiveProfiles();
        if (active == null || active.length == 0) {
            active = environment.getDefaultProfiles();
        }
        boolean dev = false;
        for (String p : active) {
            if (p == null) {
                continue;
            }
            String lower = p.toLowerCase(Locale.ROOT);
            if (lower.contains("prod")) {
                return false;
            }
            if ("test".equals(lower) || "h2".equals(lower) || "local".equals(lower)
                    || "dev".equals(lower) || "development".equals(lower)) {
                dev = true;
            }
        }
        return dev;
    }

    private String ephemeralSecret() {
        byte[] bytes = new byte[48];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * 生成 token（HS256）
     */
    public String generateToken(Long userId, String username) {
        Date now = new Date();
        Date expireAt = new Date(now.getTime() + expireHours * 3600_000L);
        return Jwts.builder()
                .claim("userId", userId)
                .claim("username", username)
                .issuedAt(now)
                .expiration(expireAt)
                .signWith(secretKey())
                .compact();
    }

    /**
     * 解析 token，无效或过期时抛异常
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 从 token 取用户 ID。
     *
     * <p>不能用 {@code claims.get("userId", Long.class)}：Jackson 会把小整数反序列化成 Integer，
     * 传 Long.class 时 JJWT 会抛 RequiredTypeException（"Cannot convert existing claim value of
     * type Integer to Long"），被上层兜底成「token 无效」——用户 ID 是 1 这种小数字时必现。
     */
    public Long userIdOf(String token) {
        Object value = parseToken(token).get("userId");
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(String.valueOf(value));
    }

    /**
     * 从 token 取用户名（可能为空）
     */
    public String usernameOf(String token) {
        Object value = parseToken(token).get("username");
        return value == null ? null : String.valueOf(value);
    }

    private SecretKey secretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
