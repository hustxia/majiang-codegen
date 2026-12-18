package com.codegen.service.impl;

import java.util.ArrayList;
import java.util.List;

/**
 * V10.5 隔离式多 Agent 编排：4 组 Writer 的静态目录与文件域（事前切分，冲突不靠事后检测）。
 *
 * <p>文件域以「相对目标根的前缀」表达，{pkg} 在运行期替换为包名路径（com.demo → com/demo）。
 * 四组前缀两两不互为前缀，故域重叠数恒为 0；任一 Writer 写出域外路径即被拒（fail-closed）。
 */
final class AgentWriterCatalog {

    private AgentWriterCatalog() {
    }

    /** Writer 规格：编码 / 名称 / 职责说明 / 域说明 / 域前缀模板 */
    record WriterSpec(String code, String name, String desc, String domainDesc, List<String> domainTemplates) {
    }

    static final List<WriterSpec> WRITERS = List.of(
            new WriterSpec("W_OPS", "运维交付 Writer", "Dockerfile / docker-compose / CI 流水线", "ops/",
                    List.of("ops/")),
            new WriterSpec("W_OBS", "可观测性 Writer", "链路追踪 / 线程上下文装饰 / MQ 追踪 / Feign 追踪拦截", "backend/src/main/java/{pkg}/observability/",
                    List.of("backend/src/main/java/{pkg}/observability/")),
            new WriterSpec("W_CLOUD", "微服务联通 Writer", "Feign 客户端 / Fallback / 超时配置 / 网关鉴权过滤器 / 用户上下文透传", "backend/src/main/java/{pkg}/feign|gateway|common/context/",
                    List.of("backend/src/main/java/{pkg}/feign/",
                            "backend/src/main/java/{pkg}/gateway/",
                            "backend/src/main/java/{pkg}/common/context/")),
            new WriterSpec("W_FRONT", "前端框架 Writer", "登录页 / 请求封装 / 路由 / 状态仓库 / Vite 配置", "frontend/",
                    List.of("frontend/"))
    );

    /** 把域前缀模板中的 {pkg} 替换为包名路径 */
    static List<String> resolveDomains(WriterSpec spec, String pkg) {
        String pkgPath = pkg == null ? "" : pkg.replace('.', '/');
        List<String> out = new ArrayList<>();
        for (String t : spec.domainTemplates()) {
            out.add(t.replace("{pkg}", pkgPath));
        }
        return out;
    }

    /** 两两域重叠（互为前缀）对数；正常恒为 0 */
    static int overlapPairs(String pkg) {
        List<String> all = new ArrayList<>();
        for (WriterSpec s : WRITERS) {
            all.addAll(resolveDomains(s, pkg));
        }
        int pairs = 0;
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                String a = all.get(i);
                String b = all.get(j);
                if (a.startsWith(b) || b.startsWith(a)) {
                    pairs++;
                }
            }
        }
        return pairs;
    }
}
