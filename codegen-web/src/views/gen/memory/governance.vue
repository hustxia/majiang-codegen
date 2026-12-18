<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">记忆治理</span>
      <span class="page-desc">三层记忆的权限边界：写入白名单（fail-closed）+ 凭据不采集 + 物理清理与清空验证 + 全量审计</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>写入前：来源白名单判定（项目级覆盖 &gt; 全局默认 &gt; 无策略行拒绝）+ 凭据模式扫描（密码 / 密钥 / 令牌命中即拒）→ 写入、读取、拒绝全部记审计 → 清理走物理删除，删后按 ID 回查 + 同口径召回复查，结论 CLEARED / LEAKED 落库。</span></template>
    </el-alert>

    <div class="stats">
      <div class="stat"><div class="k">白名单允许</div><div class="v ok">{{ summary.allowedTotal }} / {{ summary.policyTotal }}</div><div class="sub">拒绝 {{ summary.deniedTotal }} 类来源（无策略行默认拒绝）</div></div>
      <div class="stat"><div class="k">审计记录</div><div class="v blue">{{ summary.auditTotal }}</div><div class="sub">写入 {{ summary.writeCount }} · 读取 {{ summary.readCount }} · 拒绝 {{ summary.denyCount }}</div></div>
      <div class="stat"><div class="k">清理次数</div><div class="v warn">{{ summary.purgeCount }}</div><div class="sub">CLEARED {{ summary.clearedCount }} · LEAKED {{ summary.leakedCount }}</div></div>
      <div class="stat"><div class="k">最近清空结论</div><div class="v" :class="summary.lastVerdict === 'LEAKED' ? 'dan' : 'ok'">{{ summary.lastVerdict || '—' }}</div><div class="sub">{{ summary.lastPurgeTime || '尚无清理记录' }}</div></div>
    </div>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>写入白名单 <small>项目 {{ policyProject }} · 判定顺序 项目级覆盖 &gt; 全局默认 &gt; 无策略行拒绝（fail-closed）</small></span>
          <div class="head-ops">
            <el-select v-model="policyProject" size="small" filterable class="proj" @change="loadAll">
              <el-option v-for="p in projects" :key="p.id" :label="p.projectName" :value="p.id" />
            </el-select>
            <el-button size="small" @click="loadAll"><el-icon><Refresh /></el-icon>刷新</el-button>
          </div>
        </div>
      </template>
      <el-table :data="policies" size="small" border v-loading="loadingPolicy">
        <el-table-column label="来源类型" width="210">
          <template #default="{ row }">
            <span class="mono">{{ row.sourceType }}</span>
            <span class="cn">{{ SOURCE_NAMES[row.sourceType] || '' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="判定" width="84">
          <template #default="{ row }">
            <el-tag size="mini" :type="row.allowed ? 'success' : 'danger'">{{ row.allowed ? '允许' : '拒绝' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="作用域" width="146">
          <template #default="{ row }">
            <el-tag size="mini" :type="row.scope === 'PROJECT' ? 'warning' : (row.scope === 'GLOBAL' ? 'info' : 'danger')">{{ SCOPE_NAMES[row.scope] || row.scope }}</el-tag>
            <span v-if="row.override" class="ov">覆盖</span>
          </template>
        </el-table-column>
        <el-table-column prop="scopeDesc" label="采集范围声明" min-width="240" show-overflow-tooltip />
        <el-table-column prop="reason" label="理由" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="226" fixed="right">
          <template #default="{ row }">
            <el-button type="text" size="mini" @click="overridePolicy(row, true)">项目级允许</el-button>
            <el-button type="text" size="mini" class="danger" @click="overridePolicy(row, false)">项目级拒绝</el-button>
            <el-button type="text" size="mini" :disabled="!row.override" @click="resetPolicyRow(row)">恢复全局</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-row :gutter="12">
      <el-col :span="10">
        <el-card shadow="never" class="box">
          <template #header><div class="card-header"><span>白名单校验 <small>模拟一次写入前判定</small></span></div></template>
          <div class="op-bar">
            <span class="op-label">来源</span>
            <el-select v-model="checkForm.sourceType" size="small" class="sel">
              <el-option v-for="s in SOURCE_TYPES" :key="s" :label="s + '（' + SOURCE_NAMES[s] + '）'" :value="s" />
            </el-select>
            <el-button size="small" type="primary" @click="doCheck">校验</el-button>
          </div>
          <div v-if="checkResult" class="check-box">
            <el-tag size="small" :type="checkResult.allowed ? 'success' : 'danger'">{{ checkResult.allowed ? '允许写入' : '拒绝写入' }}</el-tag>
            <span class="ck-meta">作用域 {{ SCOPE_NAMES[checkResult.scope] || checkResult.scope }} · 项目 {{ checkResult.projectId }}</span>
            <div class="ck-reason">{{ checkResult.reason }}</div>
            <div v-if="checkResult.scopeDesc" class="ck-scope">采集范围：{{ checkResult.scopeDesc }}</div>
          </div>
          <div class="tip-line">无策略行的来源一律拒绝（fail-closed）；保存 / 重置策略都会写 POLICY_SAVE 审计。</div>
        </el-card>
      </el-col>
      <el-col :span="14">
        <el-card shadow="never" class="box">
          <template #header><div class="card-header"><span>清理并验证 <small>物理删除 → 按 ID 回查 → 同口径召回复查</small></span></div></template>
          <div class="op-bar">
            <span class="op-label">方式</span>
            <el-radio-group v-model="purgeForm.scope" size="small">
              <el-radio-button label="KEYWORD">按关键字</el-radio-button>
              <el-radio-button label="LAYER">按层</el-radio-button>
              <el-radio-button label="IDS">按条目 ID</el-radio-button>
            </el-radio-group>
            <el-select v-if="purgeForm.scope === 'LAYER'" v-model="purgeForm.layer" size="small" class="sel-sm">
              <el-option v-for="(l, k) in LAYERS" :key="k" :label="l" :value="k" />
            </el-select>
            <el-input v-else v-model="purgeForm.value" size="small" class="kw" :placeholder="purgeForm.scope === 'KEYWORD' ? '关键字（标题 / 正文 / 标签 LIKE）' : '条目 ID，逗号分隔'" />
          </div>
          <div class="op-bar mt8">
            <span class="op-label">原因</span>
            <el-input v-model="purgeForm.reason" size="small" class="kw-sm" placeholder="必填：如 隐私演练 / 清理临时数据" />
            <el-button size="small" type="danger" :loading="busy" @click="doPurge">清理并验证</el-button>
          </div>
          <div class="op-bar mt8">
            <span class="op-label">验证查询</span>
            <el-input v-model="purgeForm.verifyQuery" size="small" class="kw" placeholder="可选：删除后用于召回复查的查询，缺省用被删标题" />
          </div>
          <div v-if="purgeResult" class="purge-box">
            <div class="pg-head">
              <el-tag size="small" :type="purgeResult.verdict === 'CLEARED' ? 'success' : 'danger'">{{ purgeResult.verdict === 'CLEARED' ? '已清空（CLEARED）' : '存在泄漏（LEAKED）' }}</el-tag>
              <span class="pg-meta">范围 {{ purgeResult.scope }} · 目标 {{ purgeResult.targetCount }} 条 · 物理删除 {{ purgeResult.purgedCount }} 条 · 回查剩余 {{ purgeResult.remainingCount }} · 召回命中 {{ purgeResult.recallHits }} · {{ purgeResult.costMs }} ms</span>
            </div>
            <div class="pg-line"><span class="k">验证查询</span><span>{{ purgeResult.verifyQuery || '（空）' }}</span></div>
            <div class="pg-line"><span class="k">泄漏 ID</span><span class="mono">{{ leakedText }}</span></div>
            <div v-if="purgeResult.purgeId" class="pg-line"><span class="k">清理记录</span><span class="mono">#{{ purgeResult.purgeId }}</span></div>
          </div>
          <div class="tip-line">清理为物理删除（绕过逻辑删除），删除后召回与详情均不再命中；结论与明细写入清理记录和审计。</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header"><span>审计台账 <small>写入 / 读取 / 拒绝 / 清理 / 策略变更 全部可追溯</small></span></div>
      </template>
      <div class="filter-bar">
        <el-select v-model="auditQuery.action" size="small" clearable placeholder="全部动作" class="sel" @change="reloadAudit">
          <el-option v-for="(l, k) in ACTIONS" :key="k" :label="k + ' · ' + l" :value="k" />
        </el-select>
        <el-select v-model="auditQuery.result" size="small" clearable placeholder="全部结果" class="sel-sm" @change="reloadAudit">
          <el-option v-for="r in RESULTS" :key="r" :label="r" :value="r" />
        </el-select>
        <el-select v-model="auditQuery.sourceType" size="small" clearable placeholder="全部来源" class="sel" @change="reloadAudit">
          <el-option v-for="s in SOURCE_TYPES" :key="s" :label="s" :value="s" />
        </el-select>
        <el-button size="small" @click="reloadAudit"><el-icon><Search /></el-icon>查询</el-button>
      </div>
      <el-table :data="audits" size="small" border v-loading="loadingAudit">
        <el-table-column prop="createTime" label="时间" width="168" />
        <el-table-column label="动作" width="118">
          <template #default="{ row }"><el-tag size="mini" :type="actionType(row.action)">{{ row.action }}</el-tag></template>
        </el-table-column>
        <el-table-column label="结果" width="98">
          <template #default="{ row }"><el-tag size="mini" :type="resultType(row.result)">{{ row.result }}</el-tag></template>
        </el-table-column>
        <el-table-column label="来源" width="136">
          <template #default="{ row }"><span class="mono">{{ row.sourceType || '—' }}</span></template>
        </el-table-column>
        <el-table-column prop="targetId" label="目标" width="150" show-overflow-tooltip />
        <el-table-column prop="detail" label="可追溯说明" min-width="320" show-overflow-tooltip />
      </el-table>
      <el-pagination class="pager" background layout="total, sizes, prev, pager, next" :current-page="auditQuery.pageNum"
        :page-sizes="[10, 20, 50]" :page-size="auditQuery.pageSize" :total="auditTotal"
        @current-change="p => { auditQuery.pageNum = p; loadAudits() }" @size-change="n => { auditQuery.pageSize = n; reloadAudit() }" />
    </el-card>
  </div>
</template>

<script>
import { listProject } from '@/api/gen'
import {
  memoryPolicies, saveMemoryPolicy, resetMemoryPolicy, checkMemoryWhitelist,
  memoryAuditPage, memoryGovernanceSummary, purgeMemory
} from '@/api/memoryGovernance'

const SOURCE_TYPES = ['CONSTITUTION', 'GATE_REPORT', 'INSPECT_SIGN', 'RELEASE_CHAIN', 'MANUAL']
const SOURCE_NAMES = {
  CONSTITUTION: '宪法切片',
  GATE_REPORT: '门禁报告',
  INSPECT_SIGN: '验收签名',
  RELEASE_CHAIN: '发布链',
  MANUAL: '手工录入'
}
const SCOPE_NAMES = { PROJECT: '项目级覆盖', GLOBAL: '全局默认', DEFAULT_DENY: '无策略（默认拒绝）' }
const LAYERS = { FACT: 'FACT 长期事实', EPISODE: 'EPISODE 历史事件', WORKING: 'WORKING 短期' }
const ACTIONS = {
  CAPTURE: '自动捕获',
  CREATE: '新增',
  UPDATE: '修改',
  TOGGLE: '启停',
  DELETE: '软删',
  RECALL: '召回读取',
  PURGE: '清理',
  VERIFY: '清空复查',
  POLICY_SAVE: '策略变更',
  DENY: '拒绝'
}
const RESULTS = ['OK', 'DENY', 'FAIL', 'CLEARED', 'LEAKED']

export default {
  name: 'GenMemoryGovernance',
  data() {
    return {
      SOURCE_TYPES, SOURCE_NAMES, SCOPE_NAMES, LAYERS, ACTIONS, RESULTS,
      projects: [], policyProject: 1,
      summary: {},
      policies: [], loadingPolicy: false,
      checkForm: { sourceType: 'CONSTITUTION' }, checkResult: null,
      purgeForm: { scope: 'KEYWORD', layer: 'FACT', value: '', reason: '', verifyQuery: '' },
      purgeResult: null, busy: false,
      audits: [], auditTotal: 0, loadingAudit: false,
      auditQuery: { pageNum: 1, pageSize: 10, action: '', result: '', sourceType: '' }
    }
  },
  computed: {
    leakedText() {
      const ids = (this.purgeResult && this.purgeResult.leakedIds) || []
      return ids.length ? ids.join(', ') : '无'
    }
  },
  created() {
    listProject().then(res => { this.projects = res.data || [] }).catch(() => {})
    this.loadAll()
  },
  methods: {
    loadAll() {
      this.loadPolicies()
      this.loadSummary()
      this.reloadAudit()
    },
    loadPolicies() {
      this.loadingPolicy = true
      memoryPolicies(this.policyProject).then(res => { this.policies = res.data || [] })
        .finally(() => { this.loadingPolicy = false })
    },
    loadSummary() {
      memoryGovernanceSummary(this.policyProject).then(res => { this.summary = res.data || {} })
    },
    overridePolicy(row, allowed) {
      saveMemoryPolicy({
        projectId: this.policyProject,
        sourceType: row.sourceType,
        allowed,
        scopeDesc: row.scopeDesc,
        reason: allowed ? '项目级放开（记忆治理页手工覆盖）' : '项目级拒绝（记忆治理页手工覆盖）'
      }).then(() => {
        this.$message.success(`项目 ${this.policyProject} 的 ${row.sourceType} 已设为${allowed ? '允许' : '拒绝'}`)
        this.loadPolicies()
        this.loadSummary()
        this.reloadAudit()
      })
    },
    resetPolicyRow(row) {
      resetMemoryPolicy(this.policyProject, row.sourceType).then(() => {
        this.$message.success(`${row.sourceType} 已清除项目级覆盖，恢复全局判定`)
        this.loadPolicies()
        this.loadSummary()
        this.reloadAudit()
      })
    },
    doCheck() {
      checkMemoryWhitelist(this.policyProject, this.checkForm.sourceType).then(res => { this.checkResult = res.data || null })
    },
    doPurge() {
      const f = this.purgeForm
      if (!f.reason || !f.reason.trim()) {
        this.$message.warning('请填写清理原因')
        return
      }
      const body = { projectId: this.policyProject, reason: f.reason.trim() }
      if (f.scope === 'KEYWORD') {
        if (!f.value || !f.value.trim()) {
          this.$message.warning('请填写清理关键字')
          return
        }
        body.keyword = f.value.trim()
      } else if (f.scope === 'LAYER') {
        body.layer = f.layer
      } else {
        const ids = String(f.value || '').split(/[,，\s]+/).map(s => s.trim()).filter(Boolean)
        if (!ids.length || ids.some(s => !/^\d+$/.test(s))) {
          this.$message.warning('请填写数字条目 ID，逗号分隔')
          return
        }
        body.itemIds = ids.map(Number)
      }
      if (f.verifyQuery && f.verifyQuery.trim()) body.verifyQuery = f.verifyQuery.trim()
      this.busy = true
      purgeMemory(body).then(res => {
        const r = res.data || {}
        this.purgeResult = r
        if (r.verdict === 'CLEARED') {
          this.$message.success(`清空验证通过：物理删除 ${r.purgedCount} 条，回查剩余 ${r.remainingCount}，召回命中 ${r.recallHits}`)
        } else {
          this.$message.error(`清空验证未通过（LEAKED）：剩余 ${r.remainingCount}，泄漏 ${(r.leakedIds || []).length}`)
        }
        this.loadSummary()
        this.reloadAudit()
      }).finally(() => { this.busy = false })
    },
    reloadAudit() {
      this.auditQuery.pageNum = 1
      this.loadAudits()
    },
    loadAudits() {
      this.loadingAudit = true
      const q = { ...this.auditQuery, projectId: this.policyProject }
      memoryAuditPage(q).then(res => {
        const d = res.data || {}
        this.audits = d.records || []
        this.auditTotal = d.total || 0
      }).finally(() => { this.loadingAudit = false })
    },
    actionType(a) {
      if (a === 'DENY') return 'danger'
      if (a === 'PURGE' || a === 'VERIFY') return 'warning'
      if (a === 'POLICY_SAVE') return 'primary'
      if (a === 'RECALL') return 'info'
      return 'success'
    },
    resultType(r) {
      if (r === 'OK' || r === 'CLEARED') return 'success'
      if (r === 'DENY' || r === 'LEAKED' || r === 'FAIL') return 'danger'
      return 'info'
    }
  }
}
</script>

<style scoped>
.page-alert { margin-bottom: 14px; }
.stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-bottom: 14px; }
.stat { background: var(--cg-bg-container); border: 1px solid var(--cg-border-light); border-radius: 7px; padding: 11px 12px; }
.stat .k { font-size: 10.5px; color: var(--cg-text-secondary); }
.stat .v { font-size: 22px; font-weight: 700; margin: 4px 0 2px; }
.stat .v.blue { color: var(--cg-primary); }
.stat .v.dan { color: var(--cg-danger); }
.stat .v.warn { color: var(--cg-warning); }
.stat .v.ok { color: var(--cg-success); }
.stat .sub { font-size: 9.5px; color: var(--cg-text-secondary); }
.box { margin-bottom: 14px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.head-ops { display: flex; align-items: center; gap: 8px; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 12px; }
.cn { font-size: 11px; color: var(--cg-text-secondary); margin-left: 6px; }
.ov { font-size: 10.5px; color: var(--cg-warning); margin-left: 4px; }
.sel { width: 190px; }
.sel-sm { width: 130px; }
.proj { width: 170px; }
.kw { width: 300px; }
.kw-sm { width: 300px; }
.op-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.mt8 { margin-top: 8px; }
.op-label { font-size: 12px; color: var(--cg-text-secondary); }
.check-box { margin-top: 12px; border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 10px 12px; background: var(--cg-bg-container); }
.ck-meta { font-size: 11px; color: var(--cg-text-secondary); margin-left: 8px; }
.ck-reason { margin-top: 7px; font-size: 12px; color: var(--cg-text-regular); }
.ck-scope { margin-top: 4px; font-size: 11px; color: var(--cg-text-secondary); }
.tip-line { margin-top: 10px; font-size: 11px; color: var(--cg-text-secondary); line-height: 1.7; }
.purge-box { margin-top: 12px; border: 1px solid var(--cg-border-light); border-radius: 6px; padding: 10px 12px; background: var(--cg-bg-container); }
.pg-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.pg-meta { font-size: 11px; color: var(--cg-text-secondary); }
.pg-line { margin-top: 6px; font-size: 11.5px; color: var(--cg-text-regular); }
.pg-line .k { display: inline-block; width: 62px; color: var(--cg-text-secondary); }
.filter-bar { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-bottom: 10px; }
.pager { margin-top: 10px; text-align: right; }
.danger { color: var(--cg-danger); }
</style>
