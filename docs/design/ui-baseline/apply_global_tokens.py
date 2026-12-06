"""全站 42 页硬编码色值 → --cg-* token 批量收敛。
规则：
- 只改 <style> 区
- 跳过代码高亮/IDE 语义色页面（这些颜色是「内容」不是「UI 主题」）
- Element 经典色（#409eff/#67c23a 等）映射到 --cg-* 语义 token
- 每页不备份（git 可回滚），但输出逐文件替换统计
"""
from pathlib import Path
import re

ROOT = Path("D:/workspace/xyh-devbranch/codegen-web/src/views")
# 内容语义色页面：代码高亮、图表、diff，颜色是内容本身，跳过
SKIP = {
    "gen/aibuild/index.vue",          # 代码预览 IDE 配色
    "gen/table/GenDiffDialog.vue",    # diff 红绿语义
    "monitor/index.vue",               # 图表系列色（已 token 化大部分，剩余是图表色）
}

# 大小写不敏感映射（Element 经典色 + 项目历史色）
MAP = {
    # 文本
    "#303133": "var(--cg-text)", "#1f2937": "var(--cg-text)", "#111827": "var(--cg-text)",
    "#606266": "var(--cg-text-regular)", "#5a6478": "var(--cg-text-regular)",
    "#909399": "var(--cg-text-secondary)", "#7c87a3": "var(--cg-text-secondary)",
    "#8492a6": "var(--cg-text-secondary)", "#c0c4cc": "var(--cg-text-placeholder)",
    "#9fa8bd": "var(--cg-text-placeholder)", "#a0a6b0": "var(--cg-text-placeholder)",
    "#8a94a6": "var(--cg-text-placeholder)", "#909399": "var(--cg-text-secondary)",
    # 主色
    "#409eff": "var(--cg-primary)", "#409EFF": "var(--cg-primary)",
    "#3d6df5": "var(--cg-primary)", "#4d7cfe": "var(--cg-primary)",
    "#3b6aef": "var(--cg-primary-solid)", "#345ed3": "var(--cg-primary-active)",
    # 成功/警告/危险
    "#67c23a": "var(--cg-success)", "#0f9d58": "var(--cg-success)", "#13a463": "var(--cg-success)",
    "#e6a23c": "var(--cg-warning)", "#d97706": "var(--cg-warning)",
    "#f56c6c": "var(--cg-danger)", "#e5484d": "var(--cg-danger)", "#d64545": "var(--cg-danger)",
    # 背景/边框
    "#ebeef5": "var(--cg-border-light)", "#e4e7ed": "var(--cg-border-light)",
    "#dcdfe6": "var(--cg-border)", "#dde5f2": "var(--cg-border)",
    "#f5f7fa": "var(--cg-bg-hover)", "#fafafa": "var(--cg-bg-hover)",
    "#f7f9fc": "var(--cg-bg-hover)", "#f5f8fe": "var(--cg-bg-hover)",
    "#ecf5ff": "var(--cg-primary-soft)", "#ecf0fe": "var(--cg-primary-soft)",
    "#d9ecff": "var(--cg-primary-soft)",
    "#fef0f0": "var(--cg-danger-bg)", "#fdf6ec": "var(--cg-warning-bg)",
    "#f0f9eb": "var(--cg-success-bg)",
    "#ffffff": "var(--cg-bg-container)", "#fff": "var(--cg-bg-container)",
}

# 已改的三页跳过
CHANGED = {"login/index.vue", "gen/workbench/index.vue", "gen/table/index.vue"}

def map_lower(hexval):
    return MAP.get(hexval) or MAP.get(hexval.upper()) or MAP.get(hexval.lower())

total_repl = 0
files_changed = []
unmapped = {}

for f in sorted(ROOT.rglob("*.vue")):
    rel = str(f).replace("\\", "/").replace("src/views/", "")
    if rel in CHANGED or rel in SKIP:
        continue
    text = f.read_text(encoding="utf-8-sig")
    has_bom = f.read_bytes()[:3] == b"\xef\xbb\xbf"
    if "<style" not in text:
        continue
    # 定位 style 区（可能多个 style 块，全部处理）
    parts = re.split(r'(<style[^>]*>)', text)
    counter = [0]
    local_unmapped = set()
    for idx in range(1, len(parts), 2):
        style_body = parts[idx+1] if idx+1 < len(parts) else ""
        def repl(m):
            hexv = m.group(0)
            token = map_lower(hexv)
            if token:
                counter[0] += 1
                return token
            local_unmapped.add(hexv.lower())
            return hexv
        parts[idx+1] = re.sub(r'#[0-9a-fA-F]{3,8}\b', repl, style_body)
    n = counter[0]
    if n:
        new_text = "".join(parts)
        f.write_text(("\ufeff" if has_bom else "") + new_text, encoding="utf-8")
        total_repl += n
        files_changed.append((rel, n))
        if local_unmapped:
            unmapped[rel] = sorted(local_unmapped)

print(f"修改文件: {len(files_changed)}, 替换次数: {total_repl}")
for rel, n in files_changed:
    print(f"  {n:3d}  {rel}")
print("\n=== 未映射色值（保留） ===")
for rel, cols in unmapped.items():
    print(f"  {rel}: {cols[:8]}")
