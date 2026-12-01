<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">验收巡检看板</span>
      <span class="page-desc">对生成工程逐页自动巡检：console 错误 + 空表格 + 视觉回归，结果留证可追溯</span>
      <div class="spacer" />
      <el-button size="small" @click="openCreate"><el-icon><Plus /></el-icon>新建任务</el-button>
      <el-button size="small" type="primary" :loading="running" @click="run"><el-icon><VideoPlay /></el-icon>开始巡检</el-button>
    </div>

    <!-- F-05 汇总卡：口径与后端 overview 一致 -->
    <el-row :gutter="12" class="stats">
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">巡检任务</div><div class="stat-v">{{ overview.taskTotal || 0 }}</div><div class="stat-sub">最近 {{ overview.latestTime || '—' }}</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">通过页</div><div class="stat-v ok">{{ overview.pagePass || 0 }}</div><div class="stat-sub">失败 {{ overview.pageFail || 0 }}</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">console 错误</div><div class="stat-v" :class="overview.consoleErr ? 'bad' : ''">{{ overview.consoleErr || 0 }}</div><div class="stat-sub">pageError 一并统计</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">空表格</div><div class="stat-v" :class="overview.emptyTable ? 'warn' : ''">{{ overview.emptyTable || 0 }}</div><div class="stat-sub">0 行 + 共 N 条</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">视觉崩坏</div><div class="stat-v" :class="overview.visualBreak ? 'bad' : ''">{{ overview.visualBreak || 0 }}</div><div class="stat-sub">差异率 &gt; 阈值</div></el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="never"><div class="stat-k">巡检页总数</div><div class="stat-v">{{ overview.pageTotal || 0 }}</div><div class="stat-sub">通过 + 失败 + 待检</div></el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="filter-card">
      <span class="label">项目</span>
      <el-select v-model="projectId" size="small" filterable placeholder="全部项目" clearable class="sel" @change="reload">
        <el-option v-for="p in projects" :key="p.id" :label="p.projectName" :value="p.id" />
      </el-select>
      <span class="label">状态</span>
      <el-select v-model="query.status" size="small" clearable placeholder="全部" class="sel-sm" @change="loadTasks">
        <el-option v-for="(label, key) in TASK_STATUS" :key="key" :label="label" :value="key" />
      </el-select>
      <span class="label">任务名</span>
      <el-input v-model="query.keyword" size="small" placeholder="关键词" class="sel-sm" @keyup.enter="loadTasks" />
      <el-button size="small" @click="loadTasks"><el-icon><Search /></el-icon>查询</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table :data="tasks" size="small" v-loading="loading" border highlight-current-row
                :row-key="r => r.id" @current-change="onTaskChange">
        <el-table-column label="任务ID" width="90"><template #default="s">#{{ s.row.id }}</template></el-table-column>
        <el-table-column prop="taskName" label="任务名" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="s"><el-tag size="mini" :type="taskTag(s.row.status)">{{ TASK_STATUS[s.row.status] || s.row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column label="通过率" width="120">
          <template #default="s">
            <div class="rate">
              <span :class="rateClass(s.row.passRate)">{{ fmtRate(s.row.passRate) }}</span>
              <span class="rate-sub">{{ s.row.pagePass || 0 }}/{{ (s.row.pagePass || 0) + (s.row.pageFail || 0) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="console/空表/视觉" width="150">
          <template #default="s">{{ s.row.consoleErr || 0 }} / {{ s.row.emptyTable || 0 }} / {{ s.row.visualBreak || 0 }}</template>
        </el-table-column>
        <el-table-column label="结论" width="90">
          <template #default="s">
            <el-tag v-if="s.row.conclusion" size="mini" :type="s.row.conclusion === 'PASS' ? 'success' : 'danger'">{{ s.row.conclusion }}</el-tag>
            <span v-else class="muted">未签名</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="150" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="s">
            <el-button type="text" size="mini" @click.stop="viewPages(s.row)">页面明细</el-button>
            <el-button type="text" size="mini" :disabled="!!s.row.conclusion" @click.stop="runOne(s.row)">巡检</el-button>
            <el-button type="text" size="mini" :disabled="!!s.row.conclusion" @click.stop="openSign(s.row)">签名</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination small layout="total,prev,pager,next" :total="taskTotal"
                       :current-page="query.pageNum" :page-size="query.pageSize"
                       @current-change="p => { query.pageNum = p; loadTasks() }" />
      </div>
    </el-card>

    <el-card shadow="never" class="detail-card" v-if="currentTask">
      <template #header>
        <div class="detail-head">
          <span>页面明细 · #{{ currentTask.id }} {{ currentTask.taskName }}</span>
          <el-button style="float:right" size="mini" @click="loadPages"><el-icon><Refresh /></el-icon>刷新</el-button>
        </div>
      </template>
      <el-table :data="pages" size="small" v-loading="pageLoading" border>
        <el-table-column prop="pageName" label="页面" width="110" />
        <el-table-column prop="pagePath" label="路径" min-width="140" show-overflow-tooltip />
        <el-table-column label="状态" width="110">
          <template #default="s"><el-tag size="mini" :type="pageTag(s.row.status)">{{ PAGE_STATUS[s.row.status] || s.row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column label="console/page/http" width="130">
          <template #default="s">{{ s.row.consoleErr || 0 }} / {{ s.row.pageErr || 0 }} / {{ s.row.httpErr || 0 }}</template>
        </el-table-column>
        <el-table-column label="空表格" width="80">
          <template #default="s"><span :class="s.row.emptyTable ? 'bad' : 'muted'">{{ s.row.emptyTable ? '异常' : '—' }}</span></template>
        </el-table-column>
        <el-table-column label="差异率" width="120">
          <template #default="s">
            <span :class="s.row.visualBreak ? 'bad' : ''">{{ fmtRate(s.row.visualDiff) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="截图" width="90">
          <template #default="s">
            <el-button v-if="s.row.screenshot" type="text" size="mini" @click="viewShot(s.row)">查看</el-button>
            <span v-else class="muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="s">
            <el-button type="text" size="mini" @click="baseline(s.row)">设为基线</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination small layout="total,prev,pager,next" :total="pageTotal"
                       :current-page="pageQuery.pageNum" :page-size="pageQuery.pageSize"
                       @current-change="p => { pageQuery.pageNum = p; loadPages() }" />
      </div>
      <div class="err-box" v-if="pageDetail.consoleDetail">
        <b>错误原文（{{ pageDetail.pageName || pageDetail.pagePath }}）：</b>
        <div class="err-line" v-for="(line, i) in splitDetail(pageDetail.consoleDetail)" :key="i">{{ line }}</div>
      </div>
    </el-card>

    <!-- 新建任务 -->
    <el-dialog title="新建巡检任务" v-model="createVisible" width="640px">
      <el-form :model="createForm" label-width="90px" size="small">
        <el-form-item label="项目" required>
          <el-select v-model="createForm.projectId" filterable placeholder="选择项目" style="width:100%">
            <el-option v-for="p in projects" :key="p.id" :label="p.projectName" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="任务名" required><el-input v-model="createForm.taskName" placeholder="如：村务系统-62页验收" /></el-form-item>
        <el-form-item label="baseUrl" required><el-input v-model="createForm.baseUrl" placeholder="http://127.0.0.1:9040" /></el-form-item>
        <el-form-item label="视觉阈值">
          <el-input-number v-model="createForm.threshold" :min="0" :max="1" :step="0.05" :precision="2" />
          <span class="hint">差异率严格大于阈值才判崩坏，默认 0.15</span>
        </el-form-item>
        <el-form-item label="页面清单" required>
          <div class="page-list">
            <div class="page-row" v-for="(pg, i) in createForm.pages" :key="i">
              <el-input v-model="pg.pagePath" placeholder="/demo/order" class="pp" />
              <el-input v-model="pg.pageName" placeholder="页面名称" class="pn" />
              <el-button size="mini" @click="createForm.pages.splice(i, 1)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </div>
            <el-button size="mini" @click="createForm.pages.push({ pagePath:'', pageName:'' })">
              <el-icon><Plus /></el-icon>添加页面
            </el-button>
            <span class="hint">最多 200 页，可先建少量页试跑</span>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="createVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="creating" @click="submitCreate">创建</el-button>
      </template>
    </el-dialog>

    <!-- 验收签名 -->
    <el-dialog title="验收签名" v-model="signVisible" width="460px">
      <el-form :model="signForm" label-width="80px" size="small">
        <el-form-item label="结论">
          <el-radio-group v-model="signForm.conclusion">
            <el-radio label="PASS">通过</el-radio>
            <el-radio label="REJECT">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="签名人"><el-input v-model="signForm.signBy" placeholder="admin" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="signForm.opinion" type="textarea" :rows="3" placeholder="验收说明（可选）" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="signVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="signing" @click="submitSign">确定签名</el-button>
      </template>
    </el-dialog>

    <!-- 截图预览 -->
    <el-dialog title="巡检截图" v-model="shotVisible" width="900px">
      <div class="shot-path">{{ shotUrl }}</div>
      <div class="shot-hint">截图为后端落盘产物，本地开发可通过后端静态资源或文件路径查看；下方为路径与元数据。</div>
    </el-dialog>
  </div>
</template>

<script>
import {
  taskPage, createTask, getTask, runTask, pagePage, setBaseline, signTask, inspectOverview
} from '@/api/inspect'
import { listProject } from '@/api/gen'

const TASK_STATUS = { PENDING: '待巡检', RUNNING: '巡检中', SUCCESS: '完成', FAILED: '失败' }
const PAGE_STATUS = { PENDING: '待巡检', PASS: '通过', FAIL: '失败', ERROR: '打不开', BASELINE_MISSING: '无基线' }

function num(v) { const n = Number(v); return Number.isFinite(n) ? n : 0 }

export default {
  name: 'Inspect',
  data() {
    return {
      TASK_STATUS, PAGE_STATUS,
      projects: [], projectId: null,
      overview: {},
      tasks: [], taskTotal: 0,
      currentTask: null,
      pages: [], pageTotal: 0, pageDetail: {},
      loading: false, running: false, pageLoading: false,
      query: { pageNum: 1, pageSize: 10, projectId: null, status: '', keyword: '' },
      pageQuery: { pageNum: 1, pageSize: 20, taskId: null, status: '' },
      createVisible: false, creating: false,
      createForm: { projectId: null, taskName: '', baseUrl: '', threshold: 0.15, pages: [{ pagePath: '', pageName: '' }] },
      signVisible: false, signing: false, signTaskRow: null,
      signForm: { conclusion: 'PASS', signBy: 'admin', opinion: '' },
      shotVisible: false, shotUrl: ''
    }
  },
  created() { this.loadProjects() },
  methods: {
    loadProjects() {
      listProject().then(res => {
        this.projects = (res && res.data) || []
        if (this.projects.length) {
          const pref = this.projects.find(p => p.isDefault === 1 || p.isDefault === true) || this.projects[0]
          this.projectId = pref.id
          this.createForm.projectId = pref.id
          this.reload()
        } else {
          this.loadOverview(); this.loadTasks()
        }
      }).catch(() => { this.loadOverview(); this.loadTasks() })
    },
    reload() {
      this.query.projectId = this.projectId
      this.query.pageNum = 1
      this.loadOverview(); this.loadTasks()
    },
    loadOverview() {
      inspectOverview(this.projectId).then(res => {
        if (res && res.code === 200) this.overview = res.data || {}
      }).catch(() => {})
    },
    loadTasks() {
      this.loading = true
      taskPage(this.query).then(res => {
        if (res && res.code === 200 && res.data) {
          this.tasks = res.data.records || []
          this.taskTotal = res.data.total || 0
        }
      }).finally(() => { this.loading = false })
    },
    onTaskChange(row) { if (row) this.viewPages(row) },
    viewPages(row) {
      this.currentTask = row
      this.pageQuery.taskId = row.id
      this.pageQuery.pageNum = 1
      this.loadPages()
    },
    loadPages() {
      if (!this.currentTask) return
      this.pageLoading = true
      pagePage(this.pageQuery).then(res => {
        if (res && res.code === 200 && res.data) {
          this.pages = res.data.records || []
          this.pageTotal = res.data.total || 0
          if (!this.pages.length) this.pageDetail = {}
        }
      }).finally(() => { this.pageLoading = false })
    },
    run() {
      if (!this.currentTask) return this.$message.warning('请先选中一个任务')
      this.runOne(this.currentTask)
    },
    runOne(row) {
      this.$confirm('开始对「' + row.taskName + '」逐页巡检？将启动浏览器，耗时视页数而定。', '提示', { type: 'warning' })
        .then(() => {
          this.running = true
          runTask(row.id, { dryRun: false }).then(res => {
            if (res && res.code === 200) {
              this.$message.success(`巡检完成：通过 ${res.data.pagePass || 0} / 失败 ${res.data.pageFail || 0}`)
              this.reload()
              if (this.currentTask && this.currentTask.id === row.id) this.loadPages()
            } else this.$message.error((res && res.msg) || '巡检失败')
          }).finally(() => { this.running = false })
        }).catch(() => {})
    },
    baseline(row) {
      this.$confirm('将「' + (row.pageName || row.pagePath) + '」的截图设为视觉基线？后续巡检以此为比对基准。', '提示', { type: 'warning' })
        .then(() => {
          setBaseline({ pageId: row.id, projectId: this.projectId }).then(res => {
            if (res && res.code === 200) { this.$message.success('已设为基线'); this.loadPages() }
            else this.$message.error((res && res.msg) || '设置失败')
          })
        }).catch(() => {})
    },
    viewShot(row) {
      this.pageDetail = row
      this.shotUrl = row.screenshot || ''
      this.shotVisible = true
    },
    openCreate() {
      this.createForm = { projectId: this.projectId, taskName: '', baseUrl: '', threshold: 0.15, pages: [{ pagePath: '', pageName: '' }] }
      this.createVisible = true
    },
    submitCreate() {
      const f = this.createForm
      if (!f.projectId) return this.$message.warning('请选择项目')
      if (!f.taskName) return this.$message.warning('请填任务名')
      if (!/^https?:\/\/.+/.test(f.baseUrl)) return this.$message.warning('baseUrl 必须以 http(s):// 开头')
      const pages = f.pages.filter(p => p.pagePath && p.pagePath.trim())
      if (!pages.length) return this.$message.warning('请至少添加一个页面')
      if (pages.length > 200) return this.$message.warning('单次任务最多 200 页')
      this.creating = true
      createTask({ projectId: f.projectId, taskName: f.taskName, baseUrl: f.baseUrl, threshold: f.threshold, pages })
        .then(res => {
          if (res && res.code === 200) { this.$message.success('任务已创建: #' + res.data); this.createVisible = false; this.reload() }
          else this.$message.error((res && res.msg) || '创建失败')
        }).finally(() => { this.creating = false })
    },
    openSign(row) {
      this.signTaskRow = row
      this.signForm = { conclusion: 'PASS', signBy: 'admin', opinion: '' }
      this.signVisible = true
    },
    submitSign() {
      if (!this.signTaskRow) return
      this.signing = true
      signTask({ taskId: this.signTaskRow.id, conclusion: this.signForm.conclusion, signBy: this.signForm.signBy, opinion: this.signForm.opinion })
        .then(res => {
          if (res && res.code === 200) { this.$message.success('已签名'); this.signVisible = false; this.reload() }
          else this.$message.error((res && res.msg) || '签名失败')
        }).finally(() => { this.signing = false })
    },
    fmtRate(v) { return v == null ? '—' : (num(v) * 100).toFixed(1) + '%' },
    rateClass(v) { return v == null ? '' : (num(v) >= 0.9 ? 'ok' : 'bad') },
    taskTag(s) { return ({ PENDING: 'info', RUNNING: 'warning', SUCCESS: 'success', FAILED: 'danger' })[s] || 'info' },
    pageTag(s) { return ({ PENDING: 'info', PASS: 'success', FAIL: 'danger', ERROR: 'danger', BASELINE_MISSING: 'warning' })[s] || 'info' },
    splitDetail(v) { return String(v).split(/;\s*/).filter(Boolean) }
  }
}
</script>

<style scoped>
/* 主题化：颜色一律走 --cg-* token */
.page-head { display: flex; align-items: center; margin-bottom: 14px; }
.page-title { font-size: 18px; font-weight: 700; }
.page-desc { margin-left: 12px; color: var(--cg-text-secondary); font-size: 12px; }
.spacer { flex: 1; }
.stats { margin-bottom: 12px; }
.stat-k { color: var(--cg-text-secondary); font-size: 12px; }
.stat-v { font-size: 24px; font-weight: 700; margin: 6px 0 2px; }
.stat-v.ok { color: var(--cg-success); }
.stat-v.bad { color: var(--cg-danger); }
.stat-v.warn { color: var(--cg-warning); }
.stat-sub { color: var(--cg-text-secondary); font-size: 11px; }
.filter-card { margin-bottom: 12px; display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.filter-card .label { color: var(--cg-text-regular); font-size: 12px; }
.filter-card .sel { width: 170px; }
.filter-card .sel-sm { width: 120px; }
.pager { margin-top: 12px; text-align: right; }
.detail-card { margin-top: 14px; }
.detail-head { font-weight: 600; }
.rate { display: flex; flex-direction: column; line-height: 1.3; }
.rate-sub { color: var(--cg-text-secondary); font-size: 10px; }
.ok { color: var(--cg-success); }
.bad { color: var(--cg-danger); }
.muted { color: var(--cg-text-secondary); }
.err-box { margin-top: 12px; background: var(--cg-bg-page); border-radius: 6px; padding: 10px 12px; font-size: 12px; }
.err-line { font-family: Consolas, monospace; font-size: 11px; color: var(--cg-danger); margin-top: 5px; word-break: break-all; }
.page-list .page-row { display: flex; gap: 6px; margin-bottom: 6px; }
.page-list .pp { width: 44%; }
.page-list .pn { width: 44%; }
.hint { color: var(--cg-text-secondary); font-size: 11px; margin-left: 8px; }
.shot-path { font-family: Consolas, monospace; font-size: 12px; word-break: break-all; }
.shot-hint { color: var(--cg-text-secondary); font-size: 12px; margin-top: 10px; }
</style>
