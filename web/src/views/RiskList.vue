<template>
  <div class="page">
    <div class="page-title">风险名单</div>
    <div class="page-sub">每个客户的最新一次预测结果（共 {{ total }} 位客户），按流失概率从高到低排序，定位需要优先挽留的客户</div>

    <div class="card toolbar">
      <div class="toolbar-left">
        <el-button type="primary" :loading="loading" @click="reload">
          <el-icon><Refresh /></el-icon><span>刷新名单</span>
        </el-button>
        <el-button v-if="items.length" @click="exportCsv">
          <el-icon><Download /></el-icon><span>导出当前页</span>
        </el-button>
      </div>
      <div class="toolbar-right">
        <el-select v-model="filterLevel" placeholder="风险等级" clearable style="width: 130px" @change="onFilterChange">
          <el-option label="高风险" value="高风险" />
          <el-option label="中风险" value="中风险" />
          <el-option label="低风险" value="低风险" />
        </el-select>
        <el-input v-model="keyword" placeholder="搜索客户编号，回车查询" clearable style="width: 210px" @keyup.enter="onFilterChange" @clear="onFilterChange">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>
    </div>

    <div v-if="summary" class="summary-grid">
      <div class="card sum"><div class="sum-label">已预测客户</div><div class="sum-value">{{ summary.total }}</div></div>
      <div class="card sum"><div class="sum-label">高风险</div><div class="sum-value" style="color: #e1544f">{{ summary.high_risk }}</div></div>
      <div class="card sum"><div class="sum-label">中风险</div><div class="sum-value" style="color: #d97a12">{{ summary.medium_risk }}</div></div>
      <div class="card sum"><div class="sum-label">低风险</div><div class="sum-value" style="color: #22a35a">{{ summary.low_risk }}</div></div>
      <div class="card sum"><div class="sum-label">预测会流失</div><div class="sum-value">{{ summary.predicted_churn }}</div></div>
      <div class="card sum"><div class="sum-label">平均流失概率</div><div class="sum-value">{{ (summary.avg_probability * 100).toFixed(1) }}%</div></div>
    </div>

    <div class="card" v-loading="loading">
      <el-table v-if="items.length" :data="items" size="default" stripe style="width: 100%">
        <el-table-column type="index" label="#" width="56" :index="(i) => (page - 1) * pageSize + i + 1" />
        <el-table-column prop="customerID" label="客户编号" width="130" />
        <el-table-column label="流失概率" width="210">
          <template #default="{ row }">
            <div class="prob-cell">
              <el-progress :percentage="Math.round(row.churn_probability * 1000) / 10" :stroke-width="8" :show-text="false" :color="probColor(row.churn_probability)" style="flex: 1" />
              <span class="prob-num">{{ (row.churn_probability * 100).toFixed(1) }}%</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="风险等级" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="tagType(row.risk_level)" effect="light" round>{{ row.risk_level }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="预测结果" width="100" align="center">
          <template #default="{ row }">
            <span :style="{ color: row.predicted_churn ? '#e1544f' : '#22a35a', fontWeight: 600 }">{{ row.predicted_churn ? '会流失' : '留存' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="主要风险因素" min-width="280">
          <template #default="{ row }">
            <template v-if="row.risk_factors.length">
              <el-tag v-for="f in row.risk_factors.slice(0, 2)" :key="f.feature" size="small" type="info" effect="plain" style="margin: 2px 4px 2px 0">
                {{ f.feature }}={{ f.value }}
              </el-tag>
              <span v-if="row.risk_factors.length > 2" class="more">+{{ row.risk_factors.length - 2 }}</span>
            </template>
            <span v-else class="muted">无明显风险特征</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="80" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total" class="pager">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          background
          @current-change="loadList"
          @size-change="onSizeChange"
        />
      </div>

      <el-empty v-if="!items.length && !loading" description="还没有预测结果：请先到「流失预测」页执行一次批量预测" :image-size="110" />
    </div>

    <el-dialog v-model="detailVisible" :title="`客户 ${detail?.customerID || ''} · 风险详情`" width="680px">
      <template v-if="detail">
        <el-descriptions :column="3" border size="small">
          <el-descriptions-item label="流失概率">{{ (detail.churn_probability * 100).toFixed(2) }}%</el-descriptions-item>
          <el-descriptions-item label="风险等级">
            <el-tag :type="tagType(detail.risk_level)" size="small" round>{{ detail.risk_level }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="预测结果">{{ detail.predicted_churn ? '会流失' : '留存' }}</el-descriptions-item>
        </el-descriptions>
        <div class="detail-title">主要风险因素</div>
        <el-table v-if="detail.risk_factors.length" :data="detail.risk_factors" size="small" border>
          <el-table-column prop="feature" label="字段" width="130" />
          <el-table-column prop="value" label="取值" width="130" />
          <el-table-column label="字段重要性" width="100">
            <template #default="{ row }">{{ Number(row.importance).toFixed(4) }}</template>
          </el-table-column>
          <el-table-column prop="reason" label="说明" />
        </el-table>
        <el-empty v-else description="该客户未命中高风险特征规则" :image-size="60" />
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'

// 数据来自 SpringBoot：
// - 名单：GET /api/predictions/latest（每个客户最新一条预测，服务端分页 + 等级/编号筛选）
// - 汇总卡：GET /api/dashboard/summary（与首页看板同一口径，去重统计）
const loading = ref(false)
const items = ref([])
const total = ref(0)
const summary = ref(null)
const filterLevel = ref('')
const keyword = ref('')
const page = ref(1)
const pageSize = ref(10)
const detailVisible = ref(false)
const detail = ref(null)

function tagType(level) {
  return level === '高风险' ? 'danger' : level === '中风险' ? 'warning' : 'success'
}
function probColor(p) {
  return p >= 0.6 ? '#e1544f' : p >= 0.35 ? '#f0a23b' : '#4caf7d'
}

async function loadList() {
  loading.value = true
  try {
    const res = await api.predictions({
      page: page.value,
      size: pageSize.value,
      riskLevel: filterLevel.value || undefined,
      keyword: keyword.value.trim() || undefined,
    })
    items.value = res.records
    total.value = res.total
  } catch (e) {
    ElMessage.error(`加载名单失败：${e.message}`)
  } finally {
    loading.value = false
  }
}

async function loadSummary() {
  try {
    summary.value = await api.riskSummary()
  } catch {
    summary.value = null
  }
}

function reload() {
  page.value = 1
  loadList()
  loadSummary()
}
function onFilterChange() {
  page.value = 1
  loadList()
}
function onSizeChange() {
  page.value = 1
  loadList()
}

function openDetail(row) {
  detail.value = row
  detailVisible.value = true
}

function exportCsv() {
  const head = ['customerID', 'churn_probability', 'risk_level', 'predicted_churn', 'top_factors']
  const rows = items.value.map((it) => [
    it.customerID ?? '',
    it.churn_probability,
    it.risk_level,
    it.predicted_churn ? 1 : 0,
    it.risk_factors.map((f) => `${f.feature}=${f.value}`).join(' | '),
  ])
  const csv = '\ufeff' + [head, ...rows].map((r) => r.map((v) => `"${String(v).replace(/"/g, '""')}"`).join(',')).join('\n')
  const url = URL.createObjectURL(new Blob([csv], { type: 'text/csv;charset=utf-8' }))
  const a = document.createElement('a')
  a.href = url
  a.download = `churn_risk_${filterLevel.value || 'all'}_p${page.value}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

onMounted(() => {
  loadSummary()
  loadList()
})
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 16px; }
.toolbar-left, .toolbar-right { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.summary-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; margin-bottom: 16px; }
.sum { padding: 14px 16px; }
.sum-label { font-size: 12px; color: #8a94a6; }
.sum-value { font-size: 22px; font-weight: 700; margin-top: 4px; }
.prob-cell { display: flex; align-items: center; gap: 8px; }
.prob-num { width: 48px; font-size: 12px; color: #5b6b8c; text-align: right; }
.more { font-size: 12px; color: #8a94a6; }
.muted { color: #b0b8c8; font-size: 12px; }
.pager { display: flex; justify-content: flex-end; margin-top: 14px; }
.detail-title { font-size: 14px; font-weight: 600; margin: 16px 0 8px; }
@media (max-width: 1100px) { .summary-grid { grid-template-columns: repeat(3, 1fr); } }
</style>
