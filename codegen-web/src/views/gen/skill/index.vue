<template>
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">技能分发</span>
      <span class="page-desc">把生成器能力封装成可被 Coding Agent 按需加载的 SKILL.md 技能包，列示、预览与扫描同步。</span>
    </div>

    <el-alert type="info" :closable="false" show-icon class="page-alert">
      <template #title><span>Skills 是 instruction layer（告诉 Agent 怎么做），MCP 是 connectivity layer（把工具接进来）；两者互补，不互相替代。技能包以 classpath:/skills/ 为真源，扫描幂等同步入库。</span></template>
    </el-alert>

    <div class="stats">
      <div class="stat"><div class="k">技能包总数</div><div class="v blue">{{ stat.total }}</div><div class="sub">classpath 扫描入库</div></div>
      <div class="stat"><div class="k">启用 ACTIVE</div><div class="v ok">{{ stat.active }}</div><div class="sub">停用 {{ stat.total - stat.active }}</div></div>
      <div class="stat"><div class="k">覆盖分类</div><div class="v">{{ stat.categories }}</div><div class="sub">建模/建表/生成/验收/回滚</div></div>
      <div class="stat"><div class="k">SKILL.md 资产</div><div class="v ok">{{ stat.assets }}</div><div class="sub">版本均 1.0.0</div></div>
    </div>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>技能包清单</span>
          <el-button size="small" type="primary" :loading="refreshing" @click="handleRefresh"><el-icon><Refresh /></el-icon>扫描同步</el-button>
        </div>
      </template>

      <div class="toolbar">
        <el-input v-model="query.keyword" size="small" clearable placeholder="编码 / 名称 / 描述" class="kw-input" @keyup.enter.native="search" />
        <el-select v-model="query.category" size="small" clearable placeholder="全部分类" class="cat-select">
          <el-option v-for="c in categories" :key="c.value" :label="c.label" :value="c.value" />
        </el-select>
        <el-button size="small" type="primary" @click="search"><el-icon><Search /></el-icon>查询</el-button>
        <el-button size="small" @click="resetQuery"><el-icon><RefreshLeft /></el-icon>重置</el-button>
      </div>

      <el-table :data="list" size="small" border v-loading="loading">
        <el-table-column prop="code" label="编码" min-width="150">
          <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
        </el-table-column>
        <el-table-column prop="name" label="名称" min-width="140" />
        <el-table-column label="分类" width="110">
          <template #default="{ row }">
            <el-tag size="mini" :type="catTagType(row.category)">{{ catLabel(row.category) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="version" label="版本" width="90" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="mini" :type="row.status === 'ACTIVE' ? 'success' : 'info'">{{ row.status === 'ACTIVE' ? '启用' : '停用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="触发描述" min-width="280" show-overflow-tooltip />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button size="mini" type="text" @click="openDetail(row)">预览</el-button>
          </template>
        </el-table-column>
        <template #empty>暂无技能包，点击「扫描同步」导入</template>
      </el-table>

      <el-pagination class="pager" background layout="total, sizes, prev, pager, next, jumper"
        :current-page="query.pageNum" :page-size="query.pageSize" :page-sizes="[10, 20, 50]"
        :total="total" @size-change="handleSizeChange" @current-change="handlePageChange" />
    </el-card>

    <el-drawer :title="drawerTitle" :visible.sync="drawerVisible" size="50%" direction="rtl">
      <div v-loading="detailLoading">
        <el-descriptions :column="2" border size="small" class="detail-desc">
          <el-descriptions-item label="编码"><span class="mono">{{ detail.code }}</span></el-descriptions-item>
          <el-descriptions-item label="版本">{{ detail.version }}</el-descriptions-item>
          <el-descriptions-item label="分类">{{ catLabel(detail.category) }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ detail.status }}</el-descriptions-item>
          <el-descriptions-item label="触发描述" :span="2">{{ detail.description }}</el-descriptions-item>
          <el-descriptions-item label="文件路径" :span="2"><span class="mono">{{ detail.filePath }}</span></el-descriptions-item>
        </el-descriptions>
        <div class="md-head">SKILL.md 正文</div>
        <pre class="md-body">{{ detail.content || '（无正文）' }}</pre>
      </div>
    </el-drawer>
  </div>
</template>

<script>
import { getSkillPage, getSkillDetail, refreshSkills } from '@/api/skill'

export default {
  name: 'GenSkill',
  data() {
    return {
      list: [],
      total: 0,
      loading: false,
      refreshing: false,
      detailLoading: false,
      drawerVisible: false,
      drawerTitle: '技能包预览',
      detail: {},
      categories: [
        { value: 'modeling', label: '建模' },
        { value: 'schema', label: '建表' },
        { value: 'gen', label: '生成' },
        { value: 'verify', label: '预览/验收' },
        { value: 'rollback', label: '回滚' },
        { value: 'general', label: '通用' }
      ],
      query: { pageNum: 1, pageSize: 10, keyword: '', category: '', status: '' },
      stat: { total: 0, active: 0, categories: 0, assets: 0 }
    }
  },
  created() {
    this.load()
    this.loadStats()
  },
  methods: {
    loadStats() {
      getSkillPage({ pageNum: 1, pageSize: 1000, keyword: '', category: '', status: '' }).then(res => {
        const page = res.data || {}
        const all = page.records || []
        this.stat.total = page.total || all.length || 0
        this.stat.active = all.filter(r => r.status === 'ACTIVE').length
        this.stat.categories = new Set(all.map(r => r.category).filter(Boolean)).size
        this.stat.assets = all.filter(r => r.filePath).length
      })
    },
    load() {
      this.loading = true
      getSkillPage(this.query).then(res => {
        const page = res.data || {}
        this.list = page.records || []
        this.total = page.total || 0
      }).finally(() => { this.loading = false })
    },
    search() {
      this.query.pageNum = 1
      this.load()
    },
    resetQuery() {
      this.query = { pageNum: 1, pageSize: 10, keyword: '', category: '', status: '' }
      this.load()
    },
    handleSizeChange(size) {
      this.query.pageSize = size
      this.query.pageNum = 1
      this.load()
    },
    handlePageChange(page) {
      this.query.pageNum = page
      this.load()
    },
    handleRefresh() {
      this.refreshing = true
      refreshSkills().then(res => {
        const r = res.data || {}
        this.$message.success(`扫描 ${r.scanned} 个，新增 ${r.added}，更新 ${r.updated}，跳过 ${r.skipped}`)
        this.load()
        this.loadStats()
      }).finally(() => { this.refreshing = false })
    },
    openDetail(row) {
      this.drawerTitle = `技能包预览 · ${row.code}`
      this.drawerVisible = true
      this.detailLoading = true
      getSkillDetail(row.code).then(res => {
        this.detail = res.data || {}
      }).finally(() => { this.detailLoading = false })
    },
    catLabel(cat) {
      const found = this.categories.find(c => c.value === cat)
      return found ? found.label : cat || '—'
    },
    catTagType(cat) {
      const map = { modeling: 'primary', schema: 'success', gen: 'warning', verify: 'info', rollback: 'danger' }
      return map[cat] || 'info'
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
.stat .v.ok { color: var(--cg-success); }
.stat .v.blue { color: var(--cg-primary); }
.stat .sub { font-size: 9.5px; color: var(--cg-text-secondary); }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.card-header small { color: var(--cg-text-secondary); font-weight: 400; }
.toolbar { display: flex; gap: 8px; margin-bottom: 12px; }
.kw-input { width: 260px; }
.cat-select { width: 150px; }
.pager { margin-top: 14px; text-align: right; }
.mono { font-family: Consolas, Monaco, monospace; font-size: 12px; }
.detail-desc { margin-bottom: 14px; }
.md-head { font-size: 13px; color: var(--cg-text-secondary); margin: 12px 0 8px; }
.md-body { margin: 0; padding: 12px; min-height: 240px; overflow: auto; white-space: pre-wrap; word-break: break-word; background: var(--cg-bg-page); color: var(--cg-text); font: 12.5px/1.6 Consolas, Monaco, monospace; border: 1px solid var(--cg-border); border-radius: 4px; }
</style>
