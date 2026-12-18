<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">数据批量操作能力包</span>
      <span class="page-desc">批量增改删 · CSV 三段式导入 · 多线程分片 · 幂等与并发设防</span>
      <div class="spacer" />
      <el-button size="small" @click="downloadTemplate"><el-icon><Download /></el-icon>下载 CSV 模板</el-button>
      <el-button size="small" @click="openImport"><el-icon><UploadFilled /></el-icon>导入预览</el-button>
      <el-button size="small" type="primary" @click="openCreate"><el-icon><Plus /></el-icon>新建批次</el-button>
    </div>

    <el-alert type="warning" :closable="false" show-icon class="tip">
      第 10 个能力包：开关 OFF 时生成产物逐字节零 diff；ON 时产物自带批量 API + 前端批量交互。
      批号 = 时间戳 + 序号 + UUID，Long ID 全链路字符串化。
    </el-alert>

    <!-- 汇总卡：与 /gen/batch/overview 字段一一对应 -->
    <el-row :gutter="12" class="stats">
      <el-col :span="5"><el-card shadow="never"><div class="stat-k">批次总数</div><div class="stat-v blue">{{ overview.total || 0 }}</div><div class="stat-sub">全部批次</div></el-card></el-col>
      <el-col :span="5"><el-card shadow="never"><div class="stat-k">成功</div><div class="stat-v ok">{{ overview.success || 0 }}</div><div class="stat-sub">SUCCESS</div></el-card></el-col>
      <el-col :span="5"><el-card shadow="never"><div class="stat-k">部分成功</div><div class="stat-v warn">{{ overview.partial || 0 }}</div><div class="stat-sub">PARTIAL</div></el-card></el-col>
      <el-col :span="5"><el-card shadow="never"><div class="stat-k">执行中</div><div class="stat-v blue">{{ overview.running || 0 }}</div><div class="stat-sub">RUNNING</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-k">失败行</div><div class="stat-v fail">{{ overview.failedRows || 0 }}</div><div class="stat-sub">逐行失败明细</div></el-card></el-col>
    </el-row>

    <el-card shadow="never" class="filter-card">
      <span class="label">批号</span>
      <el-input v-model="query.batchNo" size="small" placeholder="模糊匹配" class="kw" clearable @keyup.enter="loadPage" />
      <span class="label">操作</span>
      <el-select v-model="query.operation" size="small" clearable placeholder="全部操作" class="sel-sm">
        <el-option v-for="(label, key) in OPERATIONS" :key="key" :label="label" :value="key" />
      </el-select>
      <span class="label">状态</span>
      <el-select v-model="query.status" size="small" clearable placeholder="全部状态" class="sel-sm" @change="loadPage">
        <el-option v-for="(label, key) in STATUSES" :key="key" :label="label" :value="key" />
      </el-select>
      <el-button size="small" @click="loadPage"><el-icon><Search /></el-icon>查询</el-button>
      <el-button size="small" @click="resetQuery"><el-icon><Refresh /></el-icon>重置</el-button>
    </el-card>

    <el-card shadow="never">
      <el-table :data="rows" size="small" v-loading="loading" border highlight-current-row>
        <el-table-column label="批号" min-width="220" show-overflow-tooltip>
          <template #default="s"><span class="link" @click="openItems(s.row)">{{ s.row.batchNo }}</span></template>
        </el-table-column>
        <el-table-column label="业务" width="100" prop="bizType" />
        <el-table-column label="操作" width="100">
          <template #default="s"><el-tag size="mini" :type="opTag(s.row.operation)">{{ OPERATIONS[s.row.operation] || s.row.operation }}</el-tag></template>
        </el-table-column>
        <el-table-column label="模式" width="130" prop="mode" />
        <el-table-column label="状态" width="100">
          <template #default="s"><el-tag size="mini" :type="statusTag(s.row.status)">{{ STATUSES[s.row.status] || s.row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column label="行数（成功/失败）" width="150">
          <template #default="s">{{ s.row.totalRows }} / {{ s.row.okRows }} · {{ s.row.failRows }}</template>
        </el-table-column>
        <el-table-column label="分片" width="90">
          <template #default="s">{{ s.row.doneShards }}/{{ s.row.totalShards }}</template>
        </el-table-column>
        <el-table-column label="发起人" width="90" prop="requestBy" />
        <el-table-column label="结束时间" width="160" prop="endTime" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="s">
            <el-button size="mini" type="text" @click="refreshProgress(s.row)">进度</el-button>
            <el-button size="mini" type="text" @click="openItems(s.row)">明细</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination small layout="total, sizes, prev, pager, next" :total="total"
          :page-sizes="[10, 20, 50]" :current-page="query.pageNum" :page-size="query.pageSize"
          @current-change="p => { query.pageNum = p; loadPage() }"
          @size-change="n => { query.pageSize = n; query.pageNum = 1; loadPage() }" />
      </div>
    </el-card>

    <!-- 新建批次 -->
    <el-dialog title="新建批量批次" v-model="createVisible" width="720px" append-to-body>
      <el-form :model="form" label-width="110px" size="small">
        <el-form-item label="业务类型"><el-input v-model="form.bizType" disabled /></el-form-item>
        <el-form-item label="操作">
          <el-select v-model="form.operation" style="width:100%">
            <el-option v-for="(label, key) in OPERATIONS" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="事务模式">
          <el-select v-model="form.mode" style="width:100%">
            <el-option label="分片级事务（单片失败不影响其他片）" value="SHARD" />
            <el-option label="全成功或全失败（整批回滚）" value="ALL_OR_NOTHING" />
          </el-select>
        </el-form-item>
        <el-form-item label="幂等键">
          <el-input v-model="form.idempotencyKey" placeholder="同键同内容回放首次结果；同键不同内容返回 409" />
        </el-form-item>
        <el-form-item label="批量数据（JSON 数组）">
          <el-input type="textarea" v-model="form.rowsJson" :rows="9" placeholder='[{"rowNo":1,"fields":{"tableName":"school_student","tableComment":"学生档案"}}]' />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="createVisible = false">取消</el-button>
        <el-button size="small" type="primary" :loading="submitting" @click="submitCreate">提交批次</el-button>
      </template>
    </el-dialog>

    <!-- CSV 导入预览 -->
    <el-dialog title="CSV 导入预览" v-model="importVisible" width="860px" append-to-body>
      <el-alert type="info" :closable="false" show-icon class="tip">
        三段式：下载模板 → 上传预览（错误行标红）→ 按批号提交。预览不入库。
      </el-alert>
      <el-input type="textarea" v-model="importContent" :rows="8" placeholder="tableName,tableComment,className&#10;school_student,学生档案,SchoolStudent" />
      <div class="import-stat" v-if="preview">
        校验通过 {{ preview.validRows }} 行 · 错误 {{ preview.errorRows }} 行
      </div>
      <el-table v-if="preview" :data="preview.rows" size="mini" border max-height="280" style="margin-top:8px"
        :row-class-name="previewRowClass">
        <el-table-column v-for="h in preview.headers" :key="h" :label="h" min-width="140">
          <template #default="s">{{ s.row[h] }}</template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button size="small" @click="importVisible = false">取消</el-button>
        <el-button size="small" type="primary" :disabled="!preview || preview.rows.length === 0" @click="submitImport">按批号提交</el-button>
      </template>
    </el-dialog>

    <!-- 明细分页 -->
    <el-drawer title="批次明细" v-model="itemsVisible" size="60%" append-to-body>
      <div class="drawer-head">
        <span class="link" @click="refreshProgress(current)">{{ current.batchNo }}</span>
        <el-tag size="mini" :type="statusTag(current.status)">{{ STATUSES[current.status] || current.status }}</el-tag>
        <span v-if="progressInfo">完成 {{ progressInfo.doneShards }}/{{ progressInfo.totalShards }} 片 · 成功 {{ progressInfo.okRows }} · 失败 {{ progressInfo.failRows }}</span>
      </div>
      <el-table :data="itemRows" size="small" border v-loading="itemsLoading">
        <el-table-column label="行" width="60" prop="rowNo" />
        <el-table-column label="业务ID" width="150" show-overflow-tooltip prop="bizId" />
        <el-table-column label="操作" width="90" prop="operation" />
        <el-table-column label="状态" width="90">
          <template #default="s"><el-tag size="mini" :type="s.row.status === 'SUCCESS' ? 'success' : 'danger'">{{ s.row.status }}</el-tag></template>
        </el-table-column>
        <el-table-column label="失败原因" min-width="220" show-overflow-tooltip prop="failReason" />
        <el-table-column label="原始值" min-width="220" show-overflow-tooltip prop="rawJson" />
      </el-table>
      <div class="pager">
        <el-pagination small layout="total, prev, pager, next" :total="itemTotal" :current-page="itemQuery.pageNum"
          :page-size="itemQuery.pageSize" @current-change="p => { itemQuery.pageNum = p; loadItems() }" />
      </div>
    </el-drawer>
  </div>
</template>

<script>
import {
  batchPage, batchOverview, batchProgress, batchItems, batchCreate, batchDelete,
  batchImportPreview, batchImportCommit, batchTemplate
} from '@/api/batch'

const OPERATIONS = { CREATE: '批量新增', UPDATE: '批量修改', DELETE: '批量删除', IMPORT: 'CSV 导入' }
const STATUSES = { INIT: '初始化', RUNNING: '执行中', SUCCESS: '成功', PARTIAL: '部分成功', FAILED: '失败' }

export default {
  name: 'GenBatch',
  data() {
    return {
      OPERATIONS, STATUSES,
      overview: {}, rows: [], total: 0, loading: false,
      query: { pageNum: 1, pageSize: 10, batchNo: '', operation: '', status: '' },
      createVisible: false, submitting: false,
      form: { bizType: 'gen_table', operation: 'CREATE', mode: 'SHARD', idempotencyKey: '', rowsJson: '' },
      importVisible: false, importContent: '', preview: null,
      itemsVisible: false, current: {}, progressInfo: null,
      itemRows: [], itemTotal: 0, itemsLoading: false,
      itemQuery: { pageNum: 1, pageSize: 10, batchNo: '', status: '' }
    }
  },
  created() { this.reload() },
  methods: {
    reload() { this.loadOverview(); this.loadPage() },
    loadOverview() {
      batchOverview().then(res => { this.overview = res.data || {} })
    },
    loadPage() {
      this.loading = true
      batchPage(this.query).then(res => {
        this.rows = (res.data && res.data.records) || []
        this.total = (res.data && res.data.total) || 0
        this.loading = false
      }).catch(() => { this.loading = false })
    },
    resetQuery() { this.query = { pageNum: 1, pageSize: 10, batchNo: '', operation: '', status: '' }; this.loadPage() },
    opTag(op) { return ({ CREATE: 'primary', UPDATE: 'warning', DELETE: 'danger', IMPORT: 'info' })[op] || 'info' },
    statusTag(s) { return ({ SUCCESS: 'success', PARTIAL: 'warning', RUNNING: '', FAILED: 'danger', INIT: 'info' })[s] || 'info' },
    openCreate() {
      this.form = { bizType: 'gen_table', operation: 'CREATE', mode: 'SHARD', idempotencyKey: '', rowsJson: '' }
      this.createVisible = true
    },
    submitCreate() {
      let rows
      try { rows = JSON.parse(this.form.rowsJson) } catch (e) { this.$message.error('批量数据不是合法 JSON 数组'); return }
      if (!Array.isArray(rows) || rows.length === 0) { this.$message.error('批量数据不能为空'); return }
      if (!this.form.idempotencyKey) { this.$message.error('幂等键必填'); return }
      this.submitting = true
      const payload = { bizType: this.form.bizType, operation: this.form.operation, mode: this.form.mode,
        idempotencyKey: this.form.idempotencyKey, rows }
      const call = this.form.operation === 'DELETE'
        ? batchDelete({ bizType: payload.bizType, ids: rows.map(r => r.id), mode: payload.mode, idempotencyKey: payload.idempotencyKey })
        : batchCreate(payload)
      call.then(res => {
        this.submitting = false
        this.createVisible = false
        this.$message.success('批次已提交：' + (res.data && res.data.batchNo) + (res.data && res.data.replay ? '（幂等回放）' : ''))
        this.reload()
      }).catch(() => { this.submitting = false })
    },
    downloadTemplate() {
      batchTemplate().then(text => {
        const blob = new Blob([text], { type: 'text/csv;charset=utf-8' })
        const a = document.createElement('a')
        a.href = URL.createObjectURL(blob)
        a.download = 'batch-import-template.csv'
        a.click()
        URL.revokeObjectURL(a.href)
      })
    },
    openImport() { this.importVisible = true; this.preview = null; this.importContent = '' },
    previewRowClass({ row }) {
      return (row.tableName || '').trim() ? '' : 'error-row'
    },
    submitImport() {
      const batchNo = 'B' + Date.now() + '-' + Math.random().toString(36).slice(2, 10)
      const headerMap = {}
      ;(this.preview.headers || []).forEach(h => { headerMap[h] = h })
      batchImportCommit({ batchNo, bizType: 'gen_table', mode: 'SHARD',
        headerMap, rows: this.preview.rows }).then(res => {
        this.importVisible = false
        this.$message.success('导入批次已提交：' + (res.data && res.data.batchNo))
        this.reload()
      })
    },
    refreshProgress(row) {
      if (!row || !row.batchNo) return
      batchProgress(row.batchNo).then(res => {
        this.progressInfo = res.data || null
        this.$message.info('进度：' + (this.progressInfo.status || '—')
          + ' · 成功 ' + (this.progressInfo.okRows || 0) + ' · 失败 ' + (this.progressInfo.failRows || 0))
        this.loadPage()
        if (this.itemsVisible) this.loadItems()
      })
    },
    openItems(row) {
      this.current = row || {}
      this.itemQuery.batchNo = this.current.batchNo
      this.itemQuery.pageNum = 1
      this.itemsVisible = true
      this.refreshProgress(this.current)
      this.loadItems()
    },
    loadItems() {
      if (!this.itemQuery.batchNo) return
      this.itemsLoading = true
      batchItems(this.itemQuery).then(res => {
        this.itemRows = (res.data && res.data.records) || []
        this.itemTotal = (res.data && res.data.total) || 0
        this.itemsLoading = false
      }).catch(() => { this.itemsLoading = false })
    }
  },
  watch: {
    importContent(v) {
      if (!v || !v.trim()) { this.preview = null; return }
      batchImportPreview({ fileName: 'batch-import.csv', content: v, bizType: 'gen_table' })
        .then(res => { this.preview = res.data || null })
    }
  }
}
</script>

<style scoped>
.page-head { display: flex; align-items: center; gap: 10px; margin-bottom: 12px; }
.page-title { font-size: 17px; font-weight: 700; color: var(--cg-text-primary, var(--cg-text)); }
.page-desc { color: var(--cg-text-secondary, var(--cg-text-secondary)); font-size: 12px; }
.spacer { flex: 1; }
.tip { margin-bottom: 12px; }
.stats { margin-bottom: 12px; }
.stat-k { font-size: 11px; color: var(--cg-text-secondary, var(--cg-text-secondary)); }
.stat-v { font-size: 22px; font-weight: 700; margin: 4px 0; color: var(--cg-text-primary, var(--cg-text)); }
.stat-v.ok { color: var(--cg-success, var(--cg-success)); } .stat-v.warn { color: var(--cg-warning, var(--cg-warning)); }
.stat-v.blue { color: var(--cg-primary, var(--cg-primary)); } .stat-v.fail { color: var(--cg-danger, var(--cg-danger)); }
.stat-sub { font-size: 10px; color: var(--cg-text-secondary, var(--cg-text-secondary)); }
.filter-card { margin-bottom: 10px; }
.label { font-size: 12px; color: var(--cg-text-regular, var(--cg-text-regular)); margin: 0 6px 0 10px; }
.kw { width: 190px; } .sel-sm { width: 130px; }
.link { color: var(--cg-primary, var(--cg-primary)); cursor: pointer; }
.pager { display: flex; justify-content: flex-end; padding-top: 10px; }
.import-stat { margin-top: 8px; font-size: 12px; color: var(--cg-text-regular, var(--cg-text-regular)); }
.drawer-head { display: flex; align-items: center; gap: 10px; margin-bottom: 10px; font-size: 12px; color: var(--cg-text-regular, var(--cg-text-regular)); }
</style>
