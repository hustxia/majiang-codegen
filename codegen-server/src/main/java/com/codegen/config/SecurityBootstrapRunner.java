package com.codegen.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.List;

/**
 * 首次启动管理员一次性随机口令引导（Issue #11）。
 *
 * <p>历史上 docs/sql/V1.0__init.sql 写死了 admin/admin123 的 BCrypt 哈希，
 * 任何拿到仓库的人都能直接登录后台并篡改模板、触发代码生成与 Maven 构建。
 * 现在 SQL 种子只写入一个「明文未知」的哨兵哈希；本组件在应用启动时检测
 * admin 账号是否仍为哨兵哈希或历史公开 admin123 哈希，若是则生成 16 位随机
 * 强口令、用 BCrypt 覆盖，并将一次性口令打印到启动日志（仅此一次）。
 *
 * <p>使用条件更新（WHERE ... AND password=?）保证并发/重复启动时不会覆盖
 * 用户已经自行修改过的密码；表不存在（如纯契约测试库）时静默跳过。
 */
@Component
public class SecurityBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SecurityBootstrapRunner.class);

    /** 历史公开默认口令 admin123 对应的 BCrypt 哈希，用于升级旧部署。 */
    static final String LEGACY_ADMIN123_HASH =
            "$2a$10$nBtf8GMTgvqaZpSotLFpROi8.Z0LRUmFpHhYj9E2wcqUHvYGhVKhW";

    /** docs/sql/V1.0__init.sql 中的哨兵哈希，明文为启动期生成并立即丢弃的随机串。 */
    static final String UNKNOWN_SEED_HASH =
            "$2a$10$Ygi4s3I.r9YtCHdddDtazuf1Ci9nWlwAe1R.BhcX.hQ.tL7EF7D/u";

    /** 去掉易混淆字符 0/O/1/I/l。 */
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
    private static final int PASSWORD_LENGTH = 16;

    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private static final SecureRandom RANDOM = new SecureRandom();

    public SecurityBootstrapRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String currentHash;
        try {
            List<String> hashes = jdbcTemplate.queryForList(
                    "SELECT password FROM sys_user WHERE id=1 AND username='admin' AND deleted=0 LIMIT 1",
                    String.class);
            if (hashes.isEmpty()) {
                return;
            }
            currentHash = hashes.get(0);
        } catch (DataAccessException e) {
            // 测试库等不含 sys_user 的场景：无需引导
            log.debug("跳过初始管理员口令引导（sys_user 不可读）：{}", e.getMessage());
            return;
        }
        if (currentHash == null
                || (!LEGACY_ADMIN123_HASH.equals(currentHash) && !UNKNOWN_SEED_HASH.equals(currentHash))) {
            return;
        }
        String password = randomPassword();
        String newHash = encoder.encode(password);
        int updated = jdbcTemplate.update(
                "UPDATE sys_user SET password=?, update_time=NOW() "
                        + "WHERE id=1 AND username='admin' AND deleted=0 AND password=?",
                newHash, currentHash);
        if (updated == 1) {
            log.warn("============================================================");
            log.warn("检测到初始管理员仍使用公开默认口令，已生成一次性随机口令并覆盖：");
            log.warn("  username = admin");
            log.warn("  password = {}", password);
            log.warn("请立即登录并修改密码；该口令仅显示一次，可用 "
                    + "`docker compose logs codegen-server | grep 一次性随机口令` 查看");
            log.warn("============================================================");
        }
    }

    static String randomPassword() {
        StringBuilder sb = new StringBuilder(PASSWORD_LENGTH);
        for (int i = 0; i < PASSWORD_LENGTH; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
