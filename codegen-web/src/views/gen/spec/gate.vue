<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">Spec-First 工作台</span>
      <span class="page-desc">先写规格再生成：五类工件全部 CONFIRMED 才放行；看板可视化工件状态与阻断项。</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>规格是人与 AI 的契约（SDD）。未配置卡点时默认五类工件全必需（fail-closed）；取「最新 CONFIRMED 版本」判定，后续 DRAFT 不影响已确认状态。</span></template>
    </el-alert>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>项目放行看板 <small>IDEA：CONSTITUTION → SPEC → PLAN → TABLES → TASKS</small></span>
          <div>
            <el-select v-model="projectId" size="small" filterable placeholder="选择项目" class="p-sel" @change="loadStatus">
              <el-option v-for="p in projects" :key="p.id" :label="p.name" :value="p.id" />
            </el-select>
            <el-button size="small" type="primary" @click="loadStatus">查询</el-button>
          </div>
        </div>
      </template>

      <div v-if="status" class="verdict" :class="status.allowed ? 'ok' : 'blocked'">
        <span class="v-label">{{ status.allowed ? '✓ 允许进入生成' : '✕ 阻断进入生成' }}</span>
        <span class="v-reason">{{ status.reason }}</span>
      </div>

      <el-table :data="artifactRows" size="small" border v-loading="loading">
        <el-table-column prop="type" label="工件类型" width="180">
          <template #default="{ row }"><span class="mono">{{ row.type }}</span></template>
        </el-table-column>
        <el-table-column label="必需" width="80">
          <template #default="{ row }"><el-tag size="mini" :type="row.required ? 'primary' : 'info'">{{ row.required ? '是' : '否' }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="latestVersion" label="最新版本" width="100">
          <template #default="{ row }">{{ row.latestVersion == null ? '—' : 'v' + row.latestVersion }}</template>
        </el-table-column>
        <el-table-column prop="latestStatus" label="最新状态" width="110">
          <template #default="{ row }"><el-tag size="mini" :type="statusTag(row.latestStatus)">{{ row.latestStatus }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="confirmedVersion" label="已确认版本" width="110">
          <template #default="{ row }">{{ row.confirmedVersion == null ? '—' : 'v' + row.confirmedVersion }}</template>
        </el-table-column>
        <el-table-column label="放行判定" min-width="160">
          <template #default="{ row }">
            <el-tag size="mini" :type="row.required && !row.confirmed ? 'danger' : 'success'">
              {{ row.required ? (row.confirmed ? '已满足' : '阻断') : '非必需' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div class="flow" v-if="status">
        <span :class="['step', status.allowed ? 'ok' : 'danger']">{{ status.allowed ? '工件链齐备' : '工件链缺口' }}</span>→
        <span :class="['step', status.allowed ? 'ok' : 'danger']">{{ status.allowed ? '全部 CONFIRMED' : '存在阻断项' }}</span>→
        <span :class="['step', status.allowed ? 'ok' : 'danger']">{{ status.allowed ? '放行 gen' : '阻断 gen' }}</span>→
        <span class="step">12 步流水线</span>
      </div>
      <div class="cmp-note" v-if="status && !status.allowed">
        对照：放行需五类工件均有 CONFIRMED 版本；阻断项 <el-tag size="mini" type="danger">{{ blockingText }}</el-tag>，allowed=false。
      </div>
    </el-card>

    <el-card shadow="never" class="box">
      <template #header>
        <div class="card-header">
          <span>卡点配置 <small>按项目保存，幂等覆盖</small></span>
        </div>
      </template>
      <div class="cfg-form">
        <span class="cfg-label">必需工件类型</span>
        <el-checkbox-group v-model="cfg.requiredTypes">
          <el-checkbox v-for="t in allTypes" :key="t" :label="t" />
        </el-checkbox-group>
      </div>
      <div class="cfg-form">
        <span class="cfg-label">启用卡点</span>
        <el-switch v-model="cfg.enabled" />
      </div>
      <div class="cfg-form">
        <span class="cfg-label">备注</span>
        <el-input v-model="cfg.remark" size="small" class="cfg-input" placeholder="可选" />
      </div>
      <el-button size="small" type="primary" @click="saveConfig">保存配置（幂等覆盖）</el-button>
    </el-card>
  </div>
</template>

<script>
import { getGateStatus, getGateConfig, saveGateConfig } from '@/api/specGate'

export default {
  name: 'GenSpecGate',
  data() {
    return {
      allTypes: ['CONSTITUTION', 'SPEC', 'PLAN', 'TABLES', 'TASKS'],
      projects: [{ id: 1, name: '默认项目 (id=1)' }],
      projectId: 1,
      status: null,
      loading: false,
      cfg: { requiredTypes: ['CONSTITUTION', 'SPEC', 'PLAN', 'TABLES', 'TASKS'], enabled: true, remark: '' }
    }
  },
  computed: {
    blockingText() {
      if (!this.status) return ''
      const b = this.status.blocking || []
      return b.length ? b.join(', ') : '无'
    },
    artifactRows() {
      if (!this.status) return []
      const arts = this.status.artifacts || {}
      const required = this.status.requiredTypes || []
      return this.allTypes.map(t => {
        const a = arts[t] || {}
        return {
          type: t,
          required: required.indexOf(t) >= 0,
          latestVersion: a.latestVersion == null ? null : a.latestVersion,
          latestStatus: a.latestStatus || 'NONE',
          confirmedVersion: a.confirmedVersion == null ? null : a.confirmedVersion
        }
      })
    }
  },
  created() {
    this.loadStatus()
    this.loadConfig()
  },
  methods: {
    loadStatus() {
      this.loading = true
      getGateStatus(this.projectId).then(res => { this.status = res.data })
        .finally(() => { this.loading = false })
    },
    loadConfig() {
      getGateConfig(this.projectId).then(res => {
        const c = res.data || {}
        if (c.requiredTypes) this.cfg.requiredTypes = c.requiredTypes.split(',').map(s => s.trim()).filter(Boolean)
        this.cfg.enabled = c.gateEnabled == null ? true : c.gateEnabled === 1
        this.cfg.remark = c.remark || ''
      })
    },
    saveConfig() {
      saveGateConfig({
        projectId: this.projectId,
        requiredTypes: this.cfg.requiredTypes.join(','),
        gateEnabled: this.cfg.enabled ? 1 : 0,
        remark: this.cfg.remark
      }).then(() => { this.$message.success('卡点配置已保存'); this.loadStatus() })
    },
    statusTag(s) { return { CONFIRMED: 'success', DRAFT: 'warning', NONE: 'info' }[s] || 'info' }
  }
}
</script>

<style scoped>
.page-alert { margin-bottom: 14px; }
.box { margin-bottom: 14px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; font-size: 11px; margin-left: 6px; }
.p-sel { width: 240px; margin-right: 8px; }
.flow { display: flex; align-items: center; gap: 6px; font-size: 10.5px; color: var(--cg-text-secondary); margin-top: 12px; flex-wrap: wrap; }
.flow .step { background: #f3f6fd; border: 1px solid var(--cg-border); border-radius: 4px; padding: 3px 8px; }
.flow .step.danger { background: #fdeaea; color: var(--cg-danger); border-color: #f3c9c9; }
.flow .step.ok { background: #e8f7ef; color: var(--cg-success); border-color: #bfe6ce; }
.cmp-note { margin-top: 8px; font-size: 10.5px; color: var(--cg-text-secondary); }
.mono { font-family: Consolas, Monaco, monospace; font-size: 12px; }
.verdict { display: flex; gap: 12px; align-items: center; padding: 9px 12px; border-radius: 5px; margin-bottom: 12px; font-size: 12px; }
.verdict.ok { background: #e8f7ef; border: 1px solid #bfe6ce; color: var(--cg-success); }
.verdict.blocked { background: #fdeaea; border: 1px solid #f3c9c9; color: var(--cg-danger); }
.v-label { font-weight: 700; }
.cfg-form { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
.cfg-label { width: 100px; color: var(--cg-text-secondary); font-size: 12px; }
.cfg-input { width: 320px; }
</style>
