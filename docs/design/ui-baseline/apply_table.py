"""主表页 UI 增量改造：品牌横幅压细带 + 长 alert 变三步路径 + 状态色点编码。
只改 template 的两段 + style 区追加覆盖样式，其余 template/script 一字不动。"""
from pathlib import Path

P = Path("D:/workspace/xyh-devbranch/codegen-web/src/views/gen/table/index.vue")
t = P.read_text(encoding="utf-8-sig")  # 去 BOM 读取，最后写回时补 BOM

# --- 1. 品牌横幅：保留全部原文案，结构压缩为细带 ---
old_banner = '''    <!-- 品牌横幅：码匠 CodeGen -->
    <div class="brand-banner">
      <BrandLogo :size="44" class="banner-logo" />
      <div class="banner-text">
        <div class="banner-title">码匠 <span class="banner-en">CodeGen</span></div>
        <div class="banner-tagline">输入数据库表结构，一键生成可编译、可运行的 Spring Boot 3 + Vue3 全栈业务系统</div>
      </div>
      <a
        class="banner-star"
        href="https://github.com/hustxia/majiang-codegen"
        target="_blank"
        rel="noopener"
      >
        <span class="star-icon">★</span> 点个 Star，让更多开发者少写一天 CRUD
      </a>
    </div>

    <el-alert
      type="info"
      :closable="false"
      class="tip-bar"
      title="操作路径：从数据库导入（或粘贴 DDL）→ 配置字段与生成开关 → 一键生成（自检→备份写盘→编译→注册菜单→重建路由）。想单步看效果时再用「生成预览 / 自检 / 注册菜单」。"
    />'''

new_banner = '''    <!-- 品牌细带：文案原样保留，视觉从大渐变横幅收敛为一条带 -->
    <div class="brand-banner">
      <BrandLogo :size="30" class="banner-logo" />
      <div class="banner-text">
        <span class="banner-title">码匠 <span class="banner-en">CodeGen</span></span>
        <span class="banner-divider"></span>
        <span class="banner-tagline">输入数据库表结构，一键生成可编译、可运行的 Spring Boot 3 + Vue3 全栈业务系统</span>
      </div>
      <a
        class="banner-star"
        href="https://github.com/hustxia/majiang-codegen"
        target="_blank"
        rel="noopener"
      >
        <span class="star-icon">★</span> 点个 Star，让更多开发者少写一天 CRUD
      </a>
    </div>

    <!-- 长 alert → 编号三步路径；原文案拆进节点，不新增营销语 -->
    <div class="pathbar">
      <span class="path-label">操作路径</span>
      <span class="path-step"><b>1</b>从数据库导入（或粘贴 DDL）</span><span class="path-arrow">→</span>
      <span class="path-step"><b>2</b>配置字段与生成开关</span><span class="path-arrow">→</span>
      <span class="path-step"><b>3</b>一键生成（自检→备份写盘→编译→注册菜单→重建路由）</span>
      <span class="path-tail">单步操作见「更多」</span>
    </div>'''

assert old_banner in t, "品牌横幅段未找到"
t = t.replace(old_banner, new_banner, 1)

# --- 2. 状态列：el-tag → 色点 + 文字徽标（文案保留）---
old_target = '''            <el-tag v-if="row.targetModule" size="mini" type="success" plain>{{ row.targetModule }}</el-tag>'''
new_target = '''            <span v-if="row.targetModule" class="cell-chip">{{ row.targetModule }}</span>'''
assert old_target in t
t = t.replace(old_target, new_target, 1)

old_gen = '''            <el-tag v-if="row.lastGenTime" type="success" size="mini">已生成</el-tag>
            <span v-else class="muted">未生成</span>'''
new_gen = '''            <span v-if="row.lastGenTime" class="cell-status gen"><span class="cs-dot"></span>已生成</span>
            <span v-else class="cell-status un"><span class="cs-dot"></span>未生成</span>'''
assert old_gen in t
t = t.replace(old_gen, new_gen, 1)

old_drift = '''              <el-tag type="warning" size="mini">漂移 {{ row.driftCount }}</el-tag>'''
new_drift = '''              <span class="cell-status drift"><span class="cs-dot"></span>漂移 {{ row.driftCount }}</span>'''
assert old_drift in t
t = t.replace(old_drift, new_drift, 1)

old_consistent = '''            <el-tag v-else type="info" size="mini" plain>一致</el-tag>'''
new_consistent = '''            <span v-else class="cell-status ok"><span class="cs-dot"></span>一致</span>'''
assert old_consistent in t
t = t.replace(old_consistent, new_consistent, 1)

old_menu = '''            <el-tag v-if="row.menuId" type="success" size="mini">已注册</el-tag>
            <span v-else class="muted">未注册</span>'''
new_menu = '''            <span v-if="row.menuId" class="cell-status gen"><span class="cs-dot"></span>已注册</span>
            <span v-else class="cell-status un"><span class="cs-dot"></span>未注册</span>'''
assert old_menu in t
t = t.replace(old_menu, new_menu, 1)

# --- 3. style 区：重写品牌横幅/提示条样式，追加状态编码 ---
old_styles = '''.brand-banner {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 20px;
  margin-bottom: 14px;
  border-radius: var(--cg-radius-lg, 12px);
  background: linear-gradient(120deg, rgba(59, 106, 239, 0.10), rgba(59, 106, 239, 0.03) 60%, transparent);
  border: 1px solid rgba(59, 106, 239, 0.18);
}

.banner-logo {
  border-radius: 11px;
  box-shadow: 0 6px 16px rgba(59, 106, 239, 0.35);
}

.banner-text {
  flex: 1;
  min-width: 0;
}

.banner-title {
  font-size: 18px;
  font-weight: 800;
  color: var(--cg-text);
  letter-spacing: 1.5px;
}

.banner-en {
  font-size: 14px;
  font-weight: 700;
  color: var(--cg-primary);
  letter-spacing: 0;
}

.banner-tagline {
  margin-top: 3px;
  font-size: 13px;
  color: var(--cg-text-secondary);
}

.banner-star {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 8px 16px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
  text-decoration: none;
  color: #b8860b;
  background: linear-gradient(135deg, #fff7e0, #ffe9b3);
  border: 1px solid #ffd35c;
  transition: all 0.2s ease;
}

.banner-star:hover {
  color: #a67400;
  box-shadow: 0 6px 16px rgba(255, 179, 64, 0.35);
  transform: translateY(-1px);
}

.star-icon {
  font-size: 15px;
  color: #ffb340;
}

.tip-bar {
  margin-bottom: 16px;
}'''

new_styles = '''/* 品牌横幅 → 细带：文案不动，去掉大渐变与发光阴影 */
.brand-banner {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 0 14px;
  margin-bottom: 0;
  border-bottom: 1px solid var(--cg-border);
  background: transparent;
  border-radius: 0;
}
.banner-logo { border-radius: 7px; box-shadow: none; }
.banner-text { flex: 1; min-width: 0; display: flex; align-items: center; gap: 10px; }
.banner-title { font-size: 15px; font-weight: 750; color: var(--cg-text); letter-spacing: 0.3px; white-space: nowrap; }
.banner-en { font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 11px; font-weight: 600; color: var(--cg-primary); letter-spacing: 0; margin-left: 4px; }
.banner-divider { width: 1px; height: 18px; background: var(--cg-border); flex: none; }
.banner-tagline { font-size: 11px; color: var(--cg-text-secondary); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.banner-star {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 6px 11px; border-radius: var(--cg-radius-sm);
  font-size: 11px; font-weight: 600; white-space: nowrap; text-decoration: none;
  color: var(--cg-text-regular); background: var(--cg-bg-container);
  border: 1px solid var(--cg-border); transition: background 0.2s, transform 0.2s;
}
.banner-star:hover { background: var(--cg-bg-hover); transform: translateY(-1px); }
.star-icon { font-size: 13px; color: var(--cg-warning); }

/* 长 alert → 编号三步路径 */
.pathbar {
  display: flex; align-items: center; flex-wrap: wrap; gap: 0;
  margin-top: 16px; padding: 10px 16px;
  border: 1px solid var(--cg-border); border-radius: var(--cg-radius);
  background: var(--cg-bg-container);
}
.path-label { font-size: 11px; font-weight: 650; color: var(--cg-text); margin-right: 18px; white-space: nowrap; }
.path-step { display: inline-flex; align-items: center; gap: 8px; font-size: 11px; color: var(--cg-text-secondary); white-space: nowrap; }
.path-step b {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 10px; color: var(--cg-primary);
  border: 1px solid var(--cg-primary); background: var(--cg-primary-soft);
  width: 18px; height: 18px; border-radius: 4px; display: inline-grid; place-items: center;
}
.path-arrow { color: var(--cg-text-placeholder); margin: 0 14px; font-size: 12px; }
.path-tail { margin-left: auto; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; font-size: 10px; color: var(--cg-text-placeholder); }

/* 状态三重编码：色点 + 文字 + 边框 */
.cell-chip {
  display: inline-block; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 10px; color: var(--cg-primary);
  border: 1px solid var(--cg-primary); border-radius: var(--cg-radius-tag);
  padding: 2px 7px; background: var(--cg-primary-soft);
}
.cell-status { display: inline-flex; align-items: center; gap: 6px; font-size: 11px; font-weight: 600; }
.cs-dot { width: 6px; height: 6px; border-radius: 50%; background: currentColor; }
.cell-status.gen { color: var(--cg-success); }
.cell-status.drift { color: var(--cg-warning); }
.cell-status.ok { color: var(--cg-primary); }
.cell-status.un { color: var(--cg-text-placeholder); }'''

assert old_styles in t, "品牌横幅样式段未找到"
t = t.replace(old_styles, new_styles, 1)

P.write_text("\ufeff" + t, encoding="utf-8")
print("table page updated, chars:", len(t))
