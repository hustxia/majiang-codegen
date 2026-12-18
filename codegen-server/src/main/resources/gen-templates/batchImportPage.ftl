<template>
  <!-- ${className} 批量导入页（V9.33 能力包生成，gen.batch.enabled=ON 时产出） -->
  <div class="app-container">
    <div class="page-head">
      <span class="page-title">${tableComment} · 批量导入</span>
      <div class="spacer" />
      <el-button size="small" @click="downloadTemplate">下载模板</el-button>
      <el-button size="small" type="primary" :disabled="!preview" @click="commit">提交导入</el-button>
    </div>
    <el-alert type="info" :closable="false">三段式：模板 → 预览（错误行标红）→ 按批号提交。预览不入库。</el-alert>
    <el-input type="textarea" v-model="content" :rows="10" placeholder="第1行是表头，请勿删除" />
    <el-table v-if="preview" :data="preview.rows" size="mini" border max-height="320"
      :row-class-name="rowClass" style="margin-top:10px">
      <el-table-column v-for="h in preview.headers" :key="h" :label="h" min-width="140">
        <template slot-scope="s">{{ s.row[h] }}</template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script>
export default {
  name: '${className}BatchImport',
  data() { return { content: '', preview: null, batchNo: '' } },
  watch: {
    content(v) {
      if (!v || !v.trim()) { this.preview = null; return }
      this.$api.${moduleName}.importPreview({ content: v }).then(res => {
        this.preview = res.data
      })
    }
  },
  methods: {
    downloadTemplate() { this.$api.${moduleName}.downloadImportTemplate() },
    rowClass({ row }) { return (row.id || '').trim() ? '' : 'error-row' },
    commit() {
      this.$api.${moduleName}.importCommit({ batchNo: this.batchNo, rows: this.preview.rows })
        .then(() => { this.$message.success('导入批次已提交'); this.preview = null })
    }
  }
}
</script>
