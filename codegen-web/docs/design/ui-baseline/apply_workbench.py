"""工作台 UI 改造：只改 template 顶部展示区 + style 区，script 与其他 template 部分不动。"""
from pathlib import Path

P = Path("D:/workspace/xyh-devbranch/codegen-web/src/views/gen/workbench/index.vue")
t = P.read_text(encoding="utf-8")

# --- 1. 替换 template 顶部：page-head + alert + stats ---
old_head = '''    <div class="page-head">
      <span class="page-title">AI 生成工作台</span>
      <span class="page-desc">全流程编排 · 3 人工卡点 · 团队协作 · 交付看板</span>
      <div class="spacer" />
      <el-button size="small" type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新建运行</el-button>
    </div>

    <el-alert type="info" :closable="false" show-icon class="tip">
      编排链：Spec → 护栏 → 生成 → 后处理 → 质量门禁 → 截图验收 → Converge 对账 → 验收签名。护栏/门禁/签名为人工卡点，门禁命中 BLOCKER 自动暂停等复核。
    </el-alert>

    <el-row :gutter="12" class="stats">
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">运行总数</div><div class="stat-v">{{ d.runTotal || 0 }}</div><div class="stat-sub">成功 {{ d.runSuccess || 0 }} / 失败 {{ d.runFailed || 0 }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">进行中 / 等人工</div><div class="stat-v blue">{{ d.runRunning || 0 }} / <span class="warn">{{ d.runWaiting || 0 }}</span></div><div class="stat-sub">WAIT_* 态需人工介入</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">人工卡点触发</div><div class="stat-v">{{ d.humanGateHits || 0 }}</div><div class="stat-sub">护栏+门禁+签名累计</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">平均复用率</div><div class="stat-v ok">{{ d.reuseRate || 0 }}%</div><div class="stat-sub">人日 / 基准 {{ d.baselineManDay }} 人日</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">评审评论</div><div class="stat-v">{{ d.commentTotal || 0 }}</div><div class="stat-sub">未解决 {{ d.commentOpen || 0 }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">授权</div><div class="stat-v" :class="lic.status === 'ACTIVE' ? 'ok' : 'warn'">{{ lic.plan === 'ENTERPRISE' ? '企业版' : lic.plan }}</div><div class="stat-sub">{{ lic.status }} · 席位 {{ lic.seatsUsed }}/{{ lic.seatsTotal }} · 至 {{ lic.expiresAt }}</div></el-card></el-col>
    </el-row>'''

new_head = '''    <div class="page-head">
      <div class="ph-left">
        <span class="page-title">AI 生成工作台</span>
        <span class="page-desc">全流程编排 · 3 人工卡点 · 团队协作 · 交付看板</span>
      </div>
      <div class="spacer" />
      <el-button size="small" type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新建运行</el-button>
    </div>

    <!-- 长 alert → 可扫读状态链；3 个人工卡点用橙色标记 -->
    <div class="statebar">
      <div class="state-lead"><span class="state-dot"></span>编排链就绪</div>
      <div class="chain">
        <span class="chain-node">Spec</span><span class="chain-sep">→</span>
        <span class="chain-node gate">护栏</span><span class="chain-sep">→</span>
        <span class="chain-node">生成</span><span class="chain-sep">→</span>
        <span class="chain-node">后处理</span><span class="chain-sep">→</span>
        <span class="chain-node gate">质量门禁</span><span class="chain-sep">→</span>
        <span class="chain-node">截图验收</span><span class="chain-sep">→</span>
        <span class="chain-node">Converge</span><span class="chain-sep">→</span>
        <span class="chain-node gate">验收签名</span>
      </div>
      <div class="state-tail">门禁命中 BLOCKER 自动暂停等复核</div>
    </div>

    <!-- 6 指标卡 → 无阴影数字带；状态用色点+文字双编码 -->
    <div class="metrics">
      <div class="metric"><div class="mk">运行总数</div><div class="mv">{{ d.runTotal || 0 }}</div><div class="ms">成功 <b>{{ d.runSuccess || 0 }}</b> / 失败 <b>{{ d.runFailed || 0 }}</b></div></div>
      <div class="metric"><div class="mk">进行中 / 等人工</div><div class="mv"><span class="blue">{{ d.runRunning || 0 }}</span> <span class="slash">/</span> <span class="warn">{{ d.runWaiting || 0 }}</span></div><div class="ms">WAIT_* 态需人工介入</div></div>
      <div class="metric"><div class="mk">人工卡点触发</div><div class="mv">{{ d.humanGateHits || 0 }}</div><div class="ms">护栏 + 门禁 + 签名</div></div>
      <div class="metric"><div class="mk">平均复用率</div><div class="mv ok">{{ d.reuseRate || 0 }}%</div><div class="ms">基准 <b>{{ d.baselineManDay }}</b> 人日</div></div>
      <div class="metric"><div class="mk">评审评论</div><div class="mv">{{ d.commentTotal || 0 }}</div><div class="ms">未解决 <b>{{ d.commentOpen || 0 }}</b></div></div>
      <div class="metric"><div class="mk">授权</div><div class="mv license" :class="lic.status === 'ACTIVE' ? 'ok' : 'warn'">{{ lic.plan === 'ENTERPRISE' ? '企业版' : lic.plan }}</div><div class="ms">{{ lic.status }} · 席位 <b>{{ lic.seatsUsed }}/{{ lic.seatsTotal }}</b></div></div>
    </div>'''

assert old_head in t, "page-head 段未找到"
t = t.replace(old_head, new_head, 1)

# --- 2. 状态列：el-tag → 色点 + 文字徽标（保留 statusTag/statusText 逻辑）---
old_status = '''            <template #default="s"><el-tag size="mini" :type="statusTag(s.row.status)">{{ statusText(s.row.status) }}</el-tag></template>'''
new_status = '''            <template #default="s"><span class="run-badge" :class="statusClass(s.row.status)"><span class="badge-dot"></span>{{ statusText(s.row.status) }}</span></template>'''
assert old_status in t, "状态列未找到"
t = t.replace(old_status, new_status, 1)

# --- 3. 替换整个 style 区 ---
i = t.index("<style scoped>")
j = t.index("</style>", i) + len("</style>")
new_style = '''<style scoped>
/* 克制专业·工程感：分隔线建层级、状态三重编码、等宽只给数据。全部走 --cg-* token。 */
.page-head { display: flex; align-items: flex-start; gap: 16px; margin-bottom: 18px; }
.ph-left { display: flex; flex-direction: column; }
.page-title { font-size: 21px; font-weight: 750; color: var(--cg-text); letter-spacing: -0.3px; }
.page-desc { color: var(--cg-text-secondary); font-size: 12px; margin-top: 6px; }
.spacer { flex: 1; }

/* 状态条：长 alert → 可扫读链路 */
.statebar {
  display: flex; align-items: center; flex-wrap: wrap;
  border: 1px solid var(--cg-border); border-radius: var(--cg-radius);
  background: var(--cg-bg-container); overflow: hidden; margin-bottom: 18px;
}
.state-lead {
  padding: 12px 16px; font-size: 12px; font-weight: 650; color: var(--cg-text);
  border-right: 1px solid var(--cg-border-light); display: flex; align-items: center; gap: 8px; white-space: nowrap;
}
.state-dot { width: 7px; height: 7px; border-radius: 50%; background: var(--cg-success); box-shadow: 0 0 0 3px var(--cg-success-bg); }
.chain { display: flex; flex: 1; align-items: center; flex-wrap: wrap; padding: 10px 16px; gap: 6px; }
.chain-node {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 11px; color: var(--cg-text-secondary);
  border: 1px solid var(--cg-border-light); border-radius: var(--cg-radius-tag);
  padding: 4px 8px; white-space: nowrap;
}
.chain-node.gate { color: var(--cg-warning); border-color: var(--cg-warning); background: var(--cg-warning-bg); }
.chain-sep { color: var(--cg-text-placeholder); font-size: 11px; }
.state-tail { padding: 0 16px; font-size: 11px; color: var(--cg-text-placeholder); white-space: nowrap; }

/* 指标带：无卡片阴影，分隔线切分 */
.metrics {
  display: grid; grid-template-columns: repeat(6, 1fr);
  border: 1px solid var(--cg-border); border-radius: var(--cg-radius);
  background: var(--cg-bg-container); margin-bottom: 22px;
}
.metric { padding: 16px 18px; position: relative; }
.metric + .metric { border-left: 1px solid var(--cg-border-light); }
.mk { font-size: 11px; color: var(--cg-text-secondary); letter-spacing: 0.3px; }
.mv {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 28px; font-weight: 600; color: var(--cg-text);
  margin-top: 10px; line-height: 1; letter-spacing: -1px;
}
.mv.ok { color: var(--cg-success); }
.mv.warn { color: var(--cg-warning); }
.mv.blue { color: var(--cg-primary); }
.mv.license { font-size: 18px; padding-top: 8px; letter-spacing: 0; }
.slash { color: var(--cg-text-placeholder); }
.ms { font-size: 10px; color: var(--cg-text-placeholder); margin-top: 9px; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; }
.ms b { color: var(--cg-text-regular); font-weight: 600; }

/* Tabs */
.tabs { margin-bottom: 4px; }

/* 运行表格：状态徽标色点 + 文字双编码 */
.run-badge {
  display: inline-flex; align-items: center; gap: 6px;
  font-size: 11px; border-radius: var(--cg-radius-tag); padding: 4px 9px; font-weight: 600;
}
.badge-dot { width: 6px; height: 6px; border-radius: 50%; background: currentColor; }
.run-badge.running { color: var(--cg-primary); background: var(--cg-primary-soft); }
.run-badge.wait { color: var(--cg-warning); background: var(--cg-warning-bg); }
.run-badge.success { color: var(--cg-success); background: var(--cg-success-bg); }
.run-badge.fail { color: var(--cg-danger); background: var(--cg-danger-bg); }
.run-badge.info { color: var(--cg-info); background: var(--cg-info-bg); }
.sub { color: var(--cg-text-secondary); font-size: 11px; }
.danger-text { color: var(--cg-danger); }

/* 评审协作 / 团队授权 */
.review-bar { display: flex; gap: 8px; margin-bottom: 12px; }
.review-bar .sel { width: 320px; }
.comments { max-height: 520px; overflow-y: auto; padding-right: 8px; }
.c-head { display: flex; align-items: center; gap: 8px; }
.quote-file { color: var(--cg-primary); font-size: 12px; font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; }
.c-content { margin: 6px 0; white-space: pre-wrap; }
.c-quote pre { background: var(--cg-bg-hover); padding: 6px 10px; border-radius: 4px; font-size: 12px; margin: 0; overflow-x: auto; }
.c-reply { background: var(--cg-primary-soft); padding: 6px 10px; border-radius: 4px; font-size: 12px; margin-top: 6px; }
.c-mentions { color: var(--cg-warning); font-size: 12px; margin-top: 4px; }

/* 详情抽屉 */
.detail-box { padding: 0 16px; }
.d-status { display: flex; align-items: center; gap: 10px; margin-bottom: 14px; }
.d-msg { color: var(--cg-text-regular); font-size: 13px; }
.d-steps { margin: 10px 0 18px; }
.d-steps .step-msg { line-height: 1.6; }
.d-steps .step-msg.memory-recall {
  background: var(--cg-bg-hover); border-left: 3px solid var(--cg-text-placeholder);
  padding: 6px 10px; border-radius: 3px; margin-top: 4px; font-size: 12px; color: var(--cg-text-secondary);
}
.ai-suggestion { background: var(--cg-primary-soft); border: 1px dashed var(--cg-primary); border-radius: 6px; padding: 8px 12px; margin-top: 8px; }
.ai-sug-label { font-size: 12px; color: var(--cg-primary); font-weight: 600; margin-bottom: 4px; }
.ai-sug-body { font-size: 13px; color: var(--cg-text); white-space: pre-wrap; line-height: 1.6; }
.d-actions { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; border-top: 1px solid var(--cg-border-light); padding-top: 14px; }
.act-input { width: 200px; }
.act-input-sug { width: 360px; }
.act-suggestion-box { flex-basis: 100%; background: var(--cg-success-bg); border: 1px solid var(--cg-success); border-radius: 6px; padding: 10px 14px; margin-bottom: 4px; }
.act-sug-title { font-size: 12px; color: var(--cg-success); font-weight: 600; margin-bottom: 4px; }
.act-sug-text { font-size: 13px; color: var(--cg-text); white-space: pre-wrap; line-height: 1.6; }
.lic-row { display: flex; margin-bottom: 10px; font-size: 13px; }
.lic-row > span:first-child { width: 80px; color: var(--cg-text-secondary); flex-shrink: 0; }
.features { color: var(--cg-text-regular); }

@media (max-width: 1200px) { .metrics { grid-template-columns: repeat(3, 1fr); } .metric:nth-child(4) { border-left: none; border-top: 1px solid var(--cg-border-light); } }
</style>'''
t = t[:i] + new_style + t[j:]

# --- 4. 加 statusClass 方法（保留 statusTag 兼容）---
old_method = '''    statusTag(s) {
      return { SUCCESS: 'success', FAILED: 'danger', STOPPED: 'info' }[s]
        || (s && s.startsWith('WAIT') ? 'warning' : '')
    },'''
new_method = '''    statusTag(s) {
      return { SUCCESS: 'success', FAILED: 'danger', STOPPED: 'info' }[s]
        || (s && s.startsWith('WAIT') ? 'warning' : '')
    },
    // 工程感徽标：色点 + 文字双编码
    statusClass(s) {
      if (s === 'SUCCESS') return 'success'
      if (s === 'FAILED') return 'fail'
      if (s === 'STOPPED') return 'info'
      if (s === 'RUNNING') return 'running'
      if (s && s.startsWith('WAIT')) return 'wait'
      return 'info'
    },'''
assert old_method in t, "statusTag 方法未找到"
t = t.replace(old_method, new_method, 1)

P.write_text(t, encoding="utf-8")
print("workbench updated, chars:", len(t))
