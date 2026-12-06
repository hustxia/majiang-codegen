<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">项目记忆</span>
      <span class="page-desc">跨会话复用项目事实与历史决策，召回结果可注入 Agent</span>
      <div class="spacer" />
      <el-button size="small" @click="openRecallLog">
        <el-icon><DocumentAdd /></el-icon>召回日志
      </el-button>
      <el-button size="small" type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>新增记忆
      </el-button>
      <el-button size="small" type="primary" @click="capture">
        <el-icon><Refresh /></el-icon>捕获项目知识
      </el-button>
    </div>

    <el-alert type="warning" :closable="false" show-icon class="tip">
      自动捕获：从已确认 CONSTITUTION、门禁报告、巡检签名、发布链增量入库，按「项目 + 来源 + 切片」幂等，重复执行不产生重复条目。
    </el-alert>

    <!-- 汇总卡：与 /gen/memory/overview 字段一一对应 -->
    <el-row :gutter="12" class="stats">
      <el-col :span="5"><el-card shadow="never"><div class="stat-k">全部记忆</div><div class="stat-v">{{ overview.total || 0 }}</div><div class="stat-sub">启用 {{ overview.enabled || 0 }} · 停用 {{ overview.disabled || 0 }}</div></el-card></el-col>
      <el-col :span="5"><el-card shadow="never"><div class="stat-k">FACT 长期事实</div><div class="stat-v ok">{{ overview.fact || 0 }}</div><div class="stat-sub">来自 CONSTITUTION 切片</div></el-card></el-col>
      <el-col :span="5"><el-card shadow="never"><div class="stat-k">EPISODE 历史事件</div><div class="stat-v">{{ overview.episode || 0 }}</div><div class="stat-sub">门禁 / 巡检 / 发布</div></el-card></el-col>
      <el-col :span="5"><el-card shadow="never"><div class="stat-k">WORKING 短期</div><div class="stat-v warn">{{ overview.working || 0 }}</div><div class="stat-sub">过期自动降权</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">近 7 日捕获</div><div class="stat-v ok">{{ overview.captured7d || 0 }}</div><div class="stat-sub">最近 {{ overview.lastCaptureTime || '—' }}</div></el-card></el-col>
    </el-row>

    <el-card shadow="never" class="filter-card">
      <span class="label">项目</span>
      <el-select v-model="projectId" size="small" filterable placeholder="全部项目" clearable class="sel" @change="reload">
        <el-option v-for="p in projects" :key="p.id" :label="p.projectName" :value="p.id" />
      </el-select>
      <span class="label">层</span>
      <el-select v-model="query.layer" size="small" clearable placeholder="全部层" class="sel-sm" @change="loadItems">
        <el-option v-for="(label, key) in LAYERS" :key="key" :label="label" :value="key" />
      </el-select>
      <span class="label">状态</span>
      <el-select v-model="query.status" size="small" clearable placeholder="全部状态" class="sel-sm" @change="loadItems">
        <el-option v-for="(label, key) in STATUSES" :key="key" :label="label" :value="key" />
      </el-select>
      <el-input v-model="query.keyword" size="small" placeholder="搜索标题 / 正文 / 标签" class="kw" clearable @keyup.enter="loadItems" />
      <el-button size="small" @click="loadItems"><el-icon><Search /></el-icon>查询</el-button>
      <el-button size="small" @click="resetQuery"><el-icon><Refresh /></el-icon>重置</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table :data="items" size="small" v-loading="loading" border highlight-current-row :row-key="r => String(r.id)">
        <el-table-column label="ID" width="180" show-overflow-tooltip><template #default="s">#{{ s.row.id }}</template></el-table-column>
        <el-table-column label="层" width="92">
          <template #default="s"><el-tag size="mini" :type="layerTag(s.row.layer)">{{ LAYERS[s.row.layer] || s.row.layer }}</el-tag></template>
        </el-table-column>
        <el-table-column label="类型" width="118"><template #default="s">{{ KINDS[s.row.kind] || s.row.kind }}</template></el-table-column>
        <el-table-column prop="title" label="标题" min-width="190" show-overflow-tooltip />
        <el-table-column prop="tags" label="标签" min-width="130" show-overflow-tooltip />
        <el-table-column label="权重" width="70"><template #default="s">{{ s.row.weight }}</template></el-table-column>
        <el-table-column label="命中" width="62"><template #default="s">{{ s.row.hitCount || 0 }}</template></el-table-column>
        <el-table-column label="状态" width="86">
          <template #default="s">
            <el-tag v-if="s.row.status === 'ENABLED'" size="mini" type="success">启用</el-tag>
            <el-tag v-else-if="s.row.expired" size="mini" type="warning">已降权</el-tag>
            <el-tag v-else size="mini" type="info">停用</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="s">
            <el-button type="text" size="mini" @click="openEdit(s.row)">编辑</el-button>
            <el-button type="text" size="mini" @click="toggle(s.row)">{{ s.row.status === 'ENABLED' ? '停用' : '启用' }}</el-button>
            <el-button type="text" size="mini" class="danger" @click="remove(s.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination class="pager" background layout="total, sizes, prev, pager, next" :current-page="query.pageNum"
        :page-sizes="[10, 20, 50]" :page-size="query.pageSize" :total="total"
        @current-change="p => { query.pageNum = p; loadItems() }" @size-change="n => { query.pageSize = n; loadItems() }" />
    </el-card>

    <el-row :gutter="12" class="split">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><div><span>召回试验台</span></div></template>
          <el-input v-model="recallQuery" size="small" placeholder="输入自然语言查询，如：金额字段怎么存" class="rq" @keyup.enter="doRecall" />
          <el-button size="small" type="primary" @click="doRecall"><el-icon><Search /></el-icon>召回</el-button>
          <el-button size="small" @click="copyInject"><el-icon><CopyDocument /></el-icon>复制注入文本</el-button>
          <el-table :data="recallResult.items || []" size="mini" border class="rt">
            <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
            <el-table-column label="层" width="82"><template #default="s"><el-tag size="mini" :type="layerTag(s.row.layer)">{{ LAYERS[s.row.layer] || s.row.layer }}</el-tag></template></el-table-column>
            <el-table-column label="相关度" width="82"><template #default="s">{{ s.row.score }}</template></el-table-column>
          </el-table>
          <div class="recall-meta">命中 {{ (recallResult.items || []).length }} 条 · 耗时 {{ recallResult.costMs || 0 }}ms · 已记入召回日志</div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><div><span>注入文本预览（可直接贴给 Agent）</span></div></template>
          <pre class="inject">{{ recallResult.injectText || '点击「召回」生成注入文本' }}</pre>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog :title="form.id ? '编辑记忆' : '新增记忆'" v-model="formVisible" width="620px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="90px" size="small">
        <el-form-item label="项目" prop="projectId"><el-input-number v-model="form.projectId" :min="1" style="width:200px" /></el-form-item>
        <el-form-item label="层" prop="layer"><el-select v-model="form.layer" style="width:200px"><el-option v-for="(label, key) in LAYERS" :key="key" :label="label" :value="key" /></el-select></el-form-item>
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" maxlength="200" /></el-form-item>
        <el-form-item label="正文" prop="contentMd"><el-input v-model="form.contentMd" type="textarea" :rows="6" maxlength="4000" /></el-form-item>
        <el-form-item label="标签"><el-input v-model="form.tags" placeholder="逗号分隔" /></el-form-item>
        <el-form-item label="权重"><el-input-number v-model="form.weight" :min="0" :max="10" :step="0.1" /></el-form-item>
      </el-form>
      <template #footer><div><el-button size="small" @click="formVisible = false">取消</el-button><el-button size="small" type="primary" @click="save">确定</el-button></div></template>
    </el-dialog>

    <el-dialog title="召回日志" v-model="logVisible" width="900px" append-to-body>
      <el-table :data="logs" size="small" border>
        <el-table-column prop="queryText" label="查询" min-width="180" show-overflow-tooltip />
        <el-table-column prop="hitCount" label="命中" width="60" />
        <el-table-column prop="topScore" label="最高分" width="90" />
        <el-table-column prop="costMs" label="耗时(ms)" width="90" />
        <el-table-column prop="createTime" label="时间" width="170" />
      </el-table>
      <el-pagination class="pager" background layout="total, prev, pager, next" :current-page="logPage"
        :page-size="20" :total="logTotal" @current-change="p => { logPage = p; loadLogs() }" />
    </el-dialog>
  </div>
</template>

<script>
import { listProject } from '@/api/gen'
import {
  memoryPage, memoryOverview, createMemory, updateMemory, toggleMemory, deleteMemory,
  captureMemory, recallMemory, recallLogPage
} from '@/api/memory'

const LAYERS = { FACT: '长期事实', EPISODE: '历史事件', WORKING: '短期上下文' }
const KINDS = {
  CONSTITUTION_SLICE: '宪法切片', GATE_ISSUE: '门禁命中', INSPECT_SIGN: '验收签名',
  RELEASE_SIGN: '发布链', MANUAL: '手工'
}
const STATUSES = { ENABLED: '启用', DISABLED: '停用' }

export default {
  name: 'GenMemory',
  data() {
    return {
      LAYERS, KINDS, STATUSES,
      projects: [], projectId: 1,
      overview: {}, items: [], total: 0, loading: false,
      query: { pageNum: 1, pageSize: 20, layer: '', status: '', keyword: '' },
      recallQuery: '金额字段怎么存', recallResult: {},
      form: { id: null, projectId: 1, layer: 'FACT', title: '', contentMd: '', tags: '', weight: 1 },
      rules: {
        projectId: [{ required: true, message: '请选择项目', trigger: 'blur' }],
        title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
        contentMd: [{ required: true, message: '请输入正文', trigger: 'blur' }]
      },
      formVisible: false, logVisible: false,
      logs: [], logTotal: 0, logPage: 1
    }
  },
  created() {
    listProject().then(res => { this.projects = res.data || [] })
    this.reload()
  },
  methods: {
    layerTag(layer) {
      return layer === 'FACT' ? 'primary' : layer === 'EPISODE' ? 'success' : 'warning'
    },
    resetQuery() {
      this.query = { pageNum: 1, pageSize: 20, layer: '', status: '', keyword: '' }
      this.loadItems()
    },
    reload() {
      memoryOverview(this.projectId).then(res => { this.overview = res.data || {} })
      this.loadItems()
    },
    loadItems() {
      this.loading = true
      memoryPage({ ...this.query, projectId: this.projectId }).then(res => {
        const d = res.data || {}
        this.items = d.records || []
        this.total = d.total || 0
      }).finally(() => { this.loading = false })
    },
    capture() {
      if (!this.projectId) { this.$message.warning('请先选择项目'); return }
      captureMemory(this.projectId).then(res => {
        const d = res.data || {}
        this.$message.success(`捕获完成：新增 ${d.added || 0} 条，跳过 ${d.skipped || 0} 条`)
        this.reload()
      })
    },
    doRecall() {
      if (!this.recallQuery.trim()) { this.$message.warning('请输入查询'); return }
      recallMemory({ projectId: this.projectId, query: this.recallQuery, topK: 5, minScore: 0.3 }).then(res => {
        this.recallResult = res.data || {}
      })
    },
    copyInject() {
      if (!this.recallResult.injectText) { this.$message.warning('请先召回'); return }
      const ta = document.createElement('textarea')
      ta.value = this.recallResult.injectText
      document.body.appendChild(ta); ta.select()
      document.execCommand('copy'); document.body.removeChild(ta)
      this.$message.success('注入文本已复制')
    },
    openCreate() {
      this.form = { id: null, projectId: this.projectId || 1, layer: 'FACT', title: '', contentMd: '', tags: '', weight: 1 }
      this.formVisible = true
      this.$nextTick(() => this.$refs.form && this.$refs.form.clearValidate())
    },
    openEdit(row) {
      this.form = {
        id: row.id, projectId: row.projectId, layer: row.layer, title: row.title,
        contentMd: row.contentMd, tags: row.tags, weight: row.weight
      }
      this.formVisible = true
    },
    save() {
      this.$refs.form.validate(valid => {
        if (!valid) return
        const payload = {
          projectId: this.form.projectId, layer: this.form.layer, title: this.form.title,
          contentMd: this.form.contentMd, tags: this.form.tags, weight: this.form.weight
        }
        const p = this.form.id ? updateMemory(this.form.id, payload) : createMemory(payload)
        p.then(() => { this.formVisible = false; this.$message.success('已保存'); this.reload() })
      })
    },
    toggle(row) {
      toggleMemory(row.id, row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED').then(() => {
        this.$message.success('状态已更新'); this.loadItems()
      })
    },
    remove(row) {
      this.$confirm('确认软删该记忆条目？', '提示', { type: 'warning' }).then(() => {
        deleteMemory(row.id).then(() => { this.$message.success('已删除'); this.reload() })
      }).catch(() => {})
    },
    openRecallLog() { this.logVisible = true; this.logPage = 1; this.loadLogs() },
    loadLogs() {
      recallLogPage({ pageNum: this.logPage, pageSize: 20, projectId: this.projectId }).then(res => {
        const d = res.data || {}
        this.logs = d.records || []; this.logTotal = d.total || 0
      })
    }
  }
}
</script>

<style scoped>
.page-head { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.page-title { font-size: 16px; font-weight: 600; color: var(--cg-text-primary, var(--cg-text)); }
.page-desc { font-size: 12px; color: var(--cg-text-secondary, var(--cg-text-secondary)); }
.spacer { flex: 1; }
.tip { margin-bottom: 12px; }
.stats { margin-bottom: 12px; }
.stat-k { font-size: 12px; color: var(--cg-text-secondary, var(--cg-text-secondary)); }
.stat-v { font-size: 22px; font-weight: 600; margin: 4px 0 2px; color: var(--cg-text-primary, var(--cg-text)); }
.stat-v.ok { color: var(--cg-success, var(--cg-success)); }
.stat-v.warn { color: var(--cg-warning, var(--cg-warning)); }
.stat-sub { font-size: 11px; color: var(--cg-text-secondary, var(--cg-text-secondary)); }
.filter-card { margin-bottom: 12px; }
.filter-card .label { font-size: 12px; color: var(--cg-text-secondary, var(--cg-text-secondary)); margin: 0 6px 0 12px; }
.sel { width: 180px; } .sel-sm { width: 110px; } .kw { width: 210px; margin: 0 8px; }
.pager { margin-top: 12px; text-align: right; }
.split { margin-top: 12px; }
.rq { width: 360px; margin-right: 8px; }
.rt { margin-top: 10px; }
.recall-meta { font-size: 11px; color: var(--cg-text-secondary, var(--cg-text-secondary)); margin-top: 8px; }
.inject { background: var(--cg-bg-page, var(--cg-bg-hover)); border: 1px solid var(--cg-border, var(--cg-border-light)); border-radius: 4px;
  padding: 10px; font-size: 11px; line-height: 1.7; white-space: pre-wrap; max-height: 260px; overflow: auto; }
.danger { color: var(--cg-danger, var(--cg-danger)); }
</style>
