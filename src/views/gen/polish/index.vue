<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">枚举与关联后处理</span>
      <span class="page-desc">
        M2.3：自动识别 dictType / refTable 候选，一键同步后端枚举、前端字典、数据字典表三处
      </span>
    </div>

    <!-- 质量看板：数值全部来自 /gen/polish/dashboard，前端不另算命中率 -->
    <el-row :gutter="12" class="stats">
      <el-col :span="6">
        <el-card shadow="never">
          <div class="stat-k">枚举命中率</div>
          <div class="stat-v" :class="rateClass(dashboard.enumRate, thresholds.enum)">{{ fmtRate(dashboard.enumRate) }}</div>
          <div class="stat-sub">{{ dashboard.enumHit || 0 }} / {{ dashboard.enumTotal || 0 }} 字段 · 待人工 {{ dashboard.enumPending || 0 }} · 误判 {{ dashboard.enumFalsePositive || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never">
          <div class="stat-k">关联命中率</div>
          <div class="stat-v" :class="rateClass(dashboard.refRate, thresholds.ref)">{{ fmtRate(dashboard.refRate) }}</div>
          <div class="stat-sub">{{ dashboard.refHit || 0 }} / {{ dashboard.refTotal || 0 }} 字段 · 待人工 {{ dashboard.refPending || 0 }} · 误判 {{ dashboard.refFalsePositive || 0 }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never">
          <div class="stat-k">待人工</div>
          <div class="stat-v">{{ pendingTotal }}</div>
          <div class="stat-sub">未识别/低置信，不自动写入</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="never">
          <div class="stat-k">误判</div>
          <div class="stat-v">{{ falsePositiveTotal }}</div>
          <div class="stat-sub">已标记误判，不计入命中</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="filter-card">
      <span class="label">项目</span>
      <el-select v-model="projectId" size="small" filterable placeholder="选择项目" class="sel" @change="reload">
        <el-option v-for="p in projects" :key="p.id" :label="p.projectName" :value="p.id" />
      </el-select>
      <span class="label">类型</span>
      <el-select v-model="query.targetKind" size="small" clearable placeholder="全部" class="sel-sm" @change="loadCandidates">
        <el-option v-for="(label, key) in KIND" :key="key" :label="label" :value="key" />
      </el-select>
      <span class="label">状态</span>
      <el-select v-model="query.status" size="small" clearable placeholder="全部" class="sel-sm" @change="loadCandidates">
        <el-option v-for="(label, key) in STATUS" :key="key" :label="label" :value="key" />
      </el-select>
      <el-button size="small" icon="el-icon-search" @click="loadCandidates">查询</el-button>
      <div class="spacer" />
      <el-tooltip content="默认开启，只预览不写盘" placement="top">
        <el-switch v-model="dryRun" active-text="dryRun 预览" />
      </el-tooltip>
      <el-button size="small" icon="el-icon-refresh" :loading="scanning" @click="scan">扫描候选</el-button>
      <el-button size="small" type="primary" icon="el-icon-upload2" :loading="applying" @click="apply">一键应用</el-button>
    </el-card>

    <el-card shadow="never">
      <el-tabs v-model="tab" @tab-click="onTab">
        <el-tab-pane label="候选预览" name="candidates">
          <el-table :data="candidates" size="small" v-loading="loading" border
                    :row-key="r => r.id" @selection-change="onSelect">
            <el-table-column type="selection" width="42" reserve-selection />
            <el-table-column prop="tableName" label="表名" width="130" />
            <el-table-column prop="columnName" label="列名" width="140" />
            <el-table-column label="类型" width="80">
              <template slot-scope="s">
                <el-tag size="mini" :type="s.row.targetKind === 'ENUM' ? 'primary' : 'success'">
                  {{ KIND[s.row.targetKind] || s.row.targetKind }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="candidate" label="候选值" min-width="150" show-overflow-tooltip />
            <el-table-column label="置信度" width="120">
              <template slot-scope="s">
                <el-tag size="mini" :type="confType(s.row.confidence)">{{ confText(s.row.confidence) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="来源" width="80">
              <template slot-scope="s">
                <el-tag size="mini" :type="s.row.source === 'MANUAL' ? 'warning' : 'info'">
                  {{ SOURCE[s.row.source] || s.row.source }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="90">
              <template slot-scope="s">
                <el-tag size="mini" :type="statusTag(s.row.status)">{{ STATUS[s.row.status] || s.row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="reason" label="推断依据" min-width="200" show-overflow-tooltip />
            <el-table-column label="操作" width="190" fixed="right">
              <template slot-scope="s">
                <el-button type="text" size="mini" @click="openCorrect(s.row)">纠正</el-button>
                <el-button type="text" size="mini" :disabled="s.row.source === 'MANUAL'" @click="manualRow(s.row)">转人工</el-button>
                <el-button type="text" size="mini" :disabled="s.row.status === 'APPLIED'" @click="falsePositiveRow(s.row)">误判</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager">
            <el-pagination small layout="total,prev,pager,next" :total="candTotal"
                           :current-page="query.pageNum" :page-size="query.pageSize"
                           @current-change="p => { query.pageNum = p; loadCandidates() }" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="同步留痕" name="logs">
          <el-table :data="logs" size="small" v-loading="logLoading" border>
            <el-table-column prop="target" label="目标" min-width="150" />
            <el-table-column label="类型" width="80">
              <template slot-scope="s">{{ KIND[s.row.targetKind] || s.row.targetKind }}</template>
            </el-table-column>
            <el-table-column label="dryRun" width="80">
              <template slot-scope="s">
                <el-tag size="mini" :type="s.row.dryRun ? 'info' : 'success'">{{ s.row.dryRun ? '预览' : '写盘' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="后端" width="70"><template slot-scope="s">{{ yes(s.row.backendOk) }}</template></el-table-column>
            <el-table-column label="前端" width="70"><template slot-scope="s">{{ yes(s.row.frontendOk) }}</template></el-table-column>
            <el-table-column label="字典" width="70"><template slot-scope="s">{{ yes(s.row.dictOk) }}</template></el-table-column>
            <el-table-column label="结果" width="90">
              <template slot-scope="s">
                <el-tag size="mini" :type="resultTag(s.row.result)">{{ RESULT[s.row.result] || s.row.result }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="errorMsg" label="说明" min-width="180" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" width="150" />
          </el-table>
          <div class="pager">
            <el-pagination small layout="total,prev,pager,next" :total="logTotal"
                           :current-page="logQuery.pageNum" :page-size="logQuery.pageSize"
                           @current-change="p => { logQuery.pageNum = p; loadLogs() }" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="规则配置" name="rules">
          <div class="rule-bar">
            <el-button size="small" type="primary" icon="el-icon-plus" @click="openRule(null)">新增规则</el-button>
            <span class="rule-tip">规则优先于内置识别；停用后下一次扫描立即生效</span>
          </div>
          <el-table :data="rules" size="small" v-loading="ruleLoading" border>
            <el-table-column prop="ruleName" label="规则名" min-width="140" />
            <el-table-column label="类型" width="90">
              <template slot-scope="s">{{ RULE_TYPE[s.row.ruleType] || s.row.ruleType }}</template>
            </el-table-column>
            <el-table-column label="匹配字段" width="110">
              <template slot-scope="s">{{ MATCH_FIELD[s.row.matchField] || s.row.matchField }}</template>
            </el-table-column>
            <el-table-column prop="matchPattern" label="正则" min-width="150" show-overflow-tooltip />
            <el-table-column prop="targetConfig" label="目标配置" min-width="180" show-overflow-tooltip />
            <el-table-column prop="priority" label="优先级" width="80" />
            <el-table-column label="状态" width="80">
              <template slot-scope="s">
                <el-tag size="mini" :type="s.row.enabled === 1 ? 'success' : 'info'">
                  {{ s.row.enabled === 1 ? '启用' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template slot-scope="s">
                <el-button type="text" size="mini" @click="openRule(s.row)">编辑</el-button>
                <el-button type="text" size="mini" @click="toggleRow(s.row)">{{ s.row.enabled === 1 ? '停用' : '启用' }}</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog title="手动纠正候选" :visible.sync="correctVisible" width="480px">
      <el-form :model="correctForm" label-width="90px" size="small">
        <el-form-item label="当前候选">{{ correcting ? correcting.candidate : '' }}</el-form-item>
        <el-form-item label="目标值" required>
          <el-input v-model="correctForm.target" placeholder="dictType 编码或目标表名" />
        </el-form-item>
        <el-form-item label="原因">
          <el-input v-model="correctForm.reason" type="textarea" :rows="2" placeholder="为什么改（可选）" />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button size="small" @click="correctVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="correcting2" @click="submitCorrect">确定</el-button>
      </div>
    </el-dialog>

    <el-dialog :title="ruleForm.id ? '编辑规则' : '新增规则'" :visible.sync="ruleVisible" width="560px">
      <el-form :model="ruleForm" label-width="90px" size="small">
        <el-form-item label="规则名" required>
          <el-input v-model="ruleForm.ruleName" placeholder="如：状态列统一字典" />
        </el-form-item>
        <el-form-item label="类型" required>
          <el-select v-model="ruleForm.ruleType" class="full">
            <el-option label="枚举 DICT" value="DICT" />
            <el-option label="关联 REF" value="REF" />
          </el-select>
        </el-form-item>
        <el-form-item label="匹配字段" required>
          <el-select v-model="ruleForm.matchField" class="full">
            <el-option label="列名" value="COLUMN_NAME" />
            <el-option label="列注释" value="COLUMN_COMMENT" />
            <el-option label="列类型" value="COLUMN_TYPE" />
          </el-select>
        </el-form-item>
        <el-form-item label="正则" required>
          <el-input v-model="ruleForm.matchPattern" placeholder="Java 正则，如 status$" />
        </el-form-item>
        <el-form-item :label="ruleForm.ruleType === 'REF' ? 'refTable' : 'dictCode'" required>
          <el-input v-model="ruleForm.targetValue"
                    :placeholder="ruleForm.ruleType === 'REF' ? '目标表名，如 sys_user' : '字典编码，如 cm_order_status'" />
        </el-form-item>
        <el-form-item label="优先级">
          <el-input-number v-model="ruleForm.priority" :min="0" :max="999" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="ruleForm.enabled" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <div slot="footer">
        <el-button size="small" @click="ruleVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="ruleSaving" @click="submitRule">保存</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import {
  candidatePage, scanCandidates, applyPolish, correctCandidate,
  polishMetric, syncLogPage, polishThresholds,
  polishDashboard, markManual, markFalsePositive,
  ruleList, saveRule, toggleRule
} from '@/api/polish'
import { listProject } from '@/api/gen'

const KIND = { ENUM: '枚举', REF: '关联' }
const STATUS = { PENDING: '待确认', APPLIED: '已同步', SKIPPED: '已跳过', REJECTED: '已拒绝' }
const SOURCE = { AUTO: 'AUTO', MANUAL: 'MANUAL' }
const RESULT = { SUCCESS: '成功', SKIPPED: '跳过', FAILED: '失败' }
const RULE_TYPE = { DICT: '枚举', REF: '关联' }
const MATCH_FIELD = { COLUMN_NAME: '列名', COLUMN_COMMENT: '列注释', COLUMN_TYPE: '列类型' }

function num(v) { const n = Number(v); return Number.isFinite(n) ? n : 0 }

export default {
  name: 'Polish',
  data() {
    return {
      KIND, STATUS, SOURCE, RESULT, RULE_TYPE, MATCH_FIELD,
      projects: [],
      projectId: null,
      tab: 'candidates',
      metric: {},
      dashboard: {},
      rules: [], ruleLoading: false,
      ruleVisible: false, ruleSaving: false,
      ruleForm: { id: null, ruleName: '', ruleType: 'DICT', matchField: 'COLUMN_NAME', matchPattern: '', targetValue: '', priority: 0, enabled: 1 },
      thresholds: { enum: 0.85, ref: 0.75 },
      candidates: [], candTotal: 0,
      logs: [], logTotal: 0,
      selected: [],
      dryRun: true,
      loading: false, scanning: false, applying: false, logLoading: false,
      query: { pageNum: 1, pageSize: 10, projectId: null, targetKind: '', status: '' },
      logQuery: { pageNum: 1, pageSize: 10, projectId: null },
      correctVisible: false, correcting: null, correcting2: false,
      correctForm: { target: '', reason: '' }
    }
  },
  computed: {
    // 统计口径与后端 metric 一致（全量候选），不随分页变化
    candidateTotal() { return num(this.metric.enumTotal) + num(this.metric.refTotal) },
    enumCount() { return num(this.metric.enumTotal) },
    refCount() { return num(this.metric.refTotal) },
    appliedCount() { return num(this.metric.enumHit) + num(this.metric.refHit) },
    pendingTotal() { return num(this.dashboard.enumPending) + num(this.dashboard.refPending) },
    falsePositiveTotal() { return num(this.dashboard.enumFalsePositive) + num(this.dashboard.refFalsePositive) }
  },
  created() {
    this.loadProjects()
    this.loadThresholds()
  },
  methods: {
    loadProjects() {
      // 复用平台项目列表 api（与 clarify/converge 页面同源）
      listProject().then(res => {
        this.projects = (res && res.data) || []
        if (!this.projectId && this.projects.length) {
          // 优先默认系统（isDefault），否则取第一项——与 clarify/converge 的默认口径一致
          const preferred = this.projects.find(p => p.isDefault === 1 || p.isDefault === true) || this.projects[0]
          this.projectId = preferred.id
          this.reload()
        }
      }).catch(() => {})
    },
    loadThresholds() {
      polishThresholds().then(res => {
        if (res && res.code === 200 && res.data) {
          this.thresholds = { enum: num(res.data.enum), ref: num(res.data.ref) }
        }
      }).catch(() => {})
    },
    reload() {
      if (!this.projectId) return
      this.query.projectId = this.projectId
      this.logQuery.projectId = this.projectId
      this.query.pageNum = 1
      this.logQuery.pageNum = 1
      this.loadMetric()
      this.loadDashboard()
      this.loadCandidates()
      this.loadLogs()
      this.loadRules()
    },
    loadMetric() {
      if (!this.projectId) return
      polishMetric(this.projectId).then(res => {
        if (res && res.code === 200) this.metric = res.data || {}
      }).catch(() => {})
    },
    loadDashboard() {
      if (!this.projectId) return
      polishDashboard(this.projectId).then(res => {
        if (res && res.code === 200) this.dashboard = res.data || {}
      }).catch(() => {})
    },
    loadRules() {
      if (!this.projectId) return
      this.ruleLoading = true
      ruleList(this.projectId).then(res => {
        if (res && res.code === 200) this.rules = res.data || []
      }).finally(() => { this.ruleLoading = false })
    },
    loadCandidates() {
      if (!this.projectId) return
      this.loading = true
      this.query.projectId = this.projectId
      candidatePage(this.query).then(res => {
        if (res && res.code === 200 && res.data) {
          this.candidates = res.data.records || []
          this.candTotal = res.data.total || 0
        }
      }).finally(() => { this.loading = false })
    },
    loadLogs() {
      if (!this.projectId) return
      this.logLoading = true
      this.logQuery.projectId = this.projectId
      syncLogPage(this.logQuery).then(res => {
        if (res && res.code === 200 && res.data) {
          this.logs = res.data.records || []
          this.logTotal = res.data.total || 0
        }
      }).finally(() => { this.logLoading = false })
    },
    onTab() { if (this.tab === 'logs') this.loadLogs() },
    scan() {
      if (!this.projectId) return this.$message.warning('请先选择项目')
      this.scanning = true
      scanCandidates({ projectId: this.projectId }).then(res => {
        if (res && res.code === 200) {
          this.$message.success(`扫描完成：枚举 ${res.data.enumCount} / 关联 ${res.data.refCount}`)
          this.reload()
        } else {
          this.$message.error(res && res.msg || '扫描失败')
        }
      }).finally(() => { this.scanning = false })
    },
    apply() {
      if (!this.projectId) return this.$message.warning('请先选择项目')
      if (!this.selected.length) return this.$message.warning('请先勾选候选')
      const ids = this.selected.map(r => r.id)
      this.applying = true
      applyPolish({ projectId: this.projectId, candidateIds: ids, dryRun: this.dryRun }).then(res => {
        if (res && res.code === 200) {
          const d = res.data || {}
          this.$message.success(`${d.dryRun ? '预览' : '应用'}完成：成功 ${d.success} / 跳过 ${d.skipped} / 失败 ${d.failed}`)
          this.reload()
        } else {
          this.$message.error(res && res.msg || '应用失败')
        }
      }).finally(() => { this.applying = false })
    },
    openCorrect(row) {
      this.correcting = row
      this.correctForm = { target: row.candidate, reason: '' }
      this.correctVisible = true
    },
    submitCorrect() {
      if (!this.correctForm.target) return this.$message.warning('目标值不能为空')
      this.correcting2 = true
      correctCandidate({ id: this.correcting.id, target: this.correctForm.target, reason: this.correctForm.reason })
        .then(res => {
          if (res && res.code === 200) {
            this.$message.success('已纠正')
            this.correctVisible = false
            this.reload()
          } else {
            this.$message.error(res && res.msg || '纠正失败')
          }
        }).finally(() => { this.correcting2 = false })
    },
    onSelect(rows) { this.selected = rows },
    openRule(row) {
      if (row) {
        let targetValue = ''
        try {
          const cfg = JSON.parse(row.targetConfig || '{}')
          targetValue = row.ruleType === 'REF' ? (cfg.refTable || '') : (cfg.dictCode || '')
        } catch (e) { targetValue = '' }
        this.ruleForm = {
          id: row.id, ruleName: row.ruleName, ruleType: row.ruleType,
          matchField: row.matchField, matchPattern: row.matchPattern,
          targetValue, priority: row.priority || 0, enabled: row.enabled === 1 ? 1 : 0
        }
      } else {
        this.ruleForm = { id: null, ruleName: '', ruleType: 'DICT', matchField: 'COLUMN_NAME', matchPattern: '', targetValue: '', priority: 0, enabled: 1 }
      }
      this.ruleVisible = true
    },
    submitRule() {
      const f = this.ruleForm
      if (!this.projectId) return this.$message.warning('请先选择项目')
      if (!f.ruleName || !f.matchPattern || !f.targetValue) {
        return this.$message.warning('规则名、正则、目标值不能为空')
      }
      const targetConfig = f.ruleType === 'REF'
        ? JSON.stringify({ refTable: f.targetValue, refLabel: 'name' })
        : JSON.stringify({ dictCode: f.targetValue })
      this.ruleSaving = true
      saveRule({
        id: f.id, projectId: this.projectId, ruleName: f.ruleName, ruleType: f.ruleType,
        matchField: f.matchField, matchPattern: f.matchPattern, targetConfig,
        priority: f.priority, enabled: f.enabled
      }).then(res => {
        if (res && res.code === 200) {
          this.$message.success('已保存')
          this.ruleVisible = false
          this.loadRules()
        } else {
          this.$message.error(res && res.msg || '保存失败')
        }
      }).finally(() => { this.ruleSaving = false })
    },
    toggleRow(row) {
      toggleRule(row.id).then(res => {
        if (res && res.code === 200) {
          this.$message.success('已切换')
          this.loadRules()
        } else {
          this.$message.error(res && res.msg || '切换失败')
        }
      }).catch(() => {})
    },
    manualRow(row) {
      markManual(row.id).then(res => {
        if (res && res.code === 200) {
          this.$message.success('已转人工')
          this.loadCandidates()
          this.loadDashboard()
        } else {
          this.$message.error(res && res.msg || '操作失败')
        }
      }).catch(() => {})
    },
    falsePositiveRow(row) {
      this.$confirm('标记误判后不计入命中，确认？', '提示', { type: 'warning' }).then(() => {
        markFalsePositive(row.id).then(res => {
          if (res && res.code === 200) {
            this.$message.success('已标记误判')
            this.reload()
          } else {
            this.$message.error(res && res.msg || '操作失败')
          }
        }).catch(() => {})
      }).catch(() => {})
    },
    fmtRate(v) { return v == null ? '—' : (num(v) * 100).toFixed(1) + '%' },
    pct(v) { return (num(v) * 100).toFixed(0) + '%' },
    rateClass(v, threshold) {
      if (v == null) return ''
      return num(v) >= num(threshold) ? 'ok' : 'bad'
    },
    confText(v) { return v == null ? '—' : num(v).toFixed(2) },
    confType(v) { const n = num(v); return n >= 0.85 ? 'success' : n >= 0.75 ? 'warning' : 'danger' },
    statusTag(s) {
      return ({ PENDING: 'warning', APPLIED: 'success', SKIPPED: 'info', REJECTED: 'danger' })[s] || 'info'
    },
    resultTag(r) { return ({ SUCCESS: 'success', SKIPPED: 'info', FAILED: 'danger' })[r] || 'info' },
    yes(v) { return v ? '✓' : '—' }
  }
}
</script>

<style scoped>
/* 主题化项目：颜色一律走 --cg-* token，禁止硬编码色值 */
.page-head { margin-bottom: 14px; }
.page-title { font-size: 18px; font-weight: 700; }
.page-desc { margin-left: 12px; color: var(--cg-text-secondary); font-size: 12px; }
.stats { margin-bottom: 12px; }
.stat-k { color: var(--cg-text-secondary); font-size: 12px; }
.stat-v { font-size: 26px; font-weight: 700; margin: 6px 0 2px; }
.stat-v.ok { color: var(--cg-success); }
.stat-v.bad { color: var(--cg-danger); }
.stat-sub { color: var(--cg-text-secondary); font-size: 11px; }
.filter-card { margin-bottom: 12px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.filter-card .label { color: var(--cg-text-regular); font-size: 12px; }
.filter-card .sel { width: 170px; }
.filter-card .sel-sm { width: 100px; }
.spacer { flex: 1; }
.pager { margin-top: 12px; text-align: right; }
.rule-bar { margin-bottom: 10px; display: flex; align-items: center; gap: 10px; }
.rule-tip { color: var(--cg-text-secondary); font-size: 12px; }
.full { width: 100%; }
</style>
