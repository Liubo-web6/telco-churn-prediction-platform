<template>
  <div class="page">
    <div class="page-title">流失预测</div>
    <div class="page-sub">选择库中客户做单条预测，或对全部客户批量预测；模型：随机森林 · 判定阈值 0.35 · 结果自动写入预测记录</div>

    <el-tabs v-model="tab" class="tabs">
      <el-tab-pane label="单条预测" name="single">
        <div class="card picker">
          <div class="picker-row">
            <el-select
              v-model="selectedID"
              filterable
              remote
              clearable
              placeholder="输入客户编号搜索（如 0295）"
              :remote-method="searchCustomers"
              :loading="searching"
              style="width: 320px"
              @change="onSelectCustomer"
            >
              <el-option v-for="c in options" :key="c.customerID" :label="c.customerID" :value="c.customerID" />
            </el-select>
            <el-button :loading="loadingCustomer" @click="fillSample">加载高风险示例 0295-PPHDO</el-button>
            <el-button type="primary" :loading="loading" :disabled="!customer" @click="submit">开始预测</el-button>
          </div>
          <div class="picker-tip">
            客户信息来自数据库 customer 表（1,409 位测试集客户）；点击「开始预测」后由 SpringBoot 调用随机森林模型并写入预测记录。
          </div>
        </div>

        <div class="predict-grid">
          <div v-loading="loadingCustomer" class="card">
            <div class="card-title">客户信息<small v-if="customer">客户编号 {{ customer.customerID }}</small></div>
            <el-descriptions v-if="customer" :column="3" border size="small">
              <el-descriptions-item v-for="f in fields" :key="f.key" :label="f.label">{{ formatValue(customer[f.key]) }}</el-descriptions-item>
            </el-descriptions>
            <el-empty v-else description="请在上方搜索并选择一位客户" :image-size="70" />
          </div>

          <div class="card result">
            <div class="card-title">预测结果</div>
            <template v-if="result">
              <div class="result-head">
                <el-progress type="circle" :percentage="pct" :width="124" :stroke-width="10" :color="probColor(result.churn_probability)">
                  <template #default>
                    <div class="pct-num">{{ pct.toFixed(1) }}%</div>
                    <div class="pct-sub">流失概率</div>
                  </template>
                </el-progress>
                <div class="result-meta">
                  <el-tag :type="tagType(result.risk_level)" size="large" effect="dark" round>{{ result.risk_level }}</el-tag>
                  <div class="result-desc">
                    {{ result.predicted_churn ? '预测会流失（≥ 阈值）' : '预测留存（< 阈值）' }}<br />
                    判定阈值 {{ result.threshold }} ｜ 客户 {{ result.customerID || '—' }}
                  </div>
                </div>
              </div>
              <div class="detail-title">主要风险因素</div>
              <div v-if="result.risk_factors.length" class="factors">
                <div v-for="f in result.risk_factors" :key="f.feature" class="factor">
                  <div class="factor-top">
                    <b>{{ f.feature }}</b> = {{ f.value }}
                    <span class="imp">字段重要性 {{ Number(f.importance).toFixed(3) }}</span>
                  </div>
                  <div class="factor-reason">{{ f.reason }}</div>
                </div>
              </div>
              <el-empty v-else description="该客户未命中高风险特征规则" :image-size="64" />
            </template>
            <el-empty v-else description="选择客户后点击「开始预测」" :image-size="90" />
          </div>
        </div>
      </el-tab-pane>

      <el-tab-pane label="批量预测" name="batch">
        <div class="card">
          <div class="card-title">批量预测全部客户<small>对 customer 表中全部 1,409 位客户执行预测（约 1 秒），结果写入预测记录，可在「风险名单」页查看</small></div>
          <el-button type="primary" :loading="batchLoading" @click="runBatchAll">
            <el-icon><VideoPlay /></el-icon><span>开始批量预测（全部客户）</span>
          </el-button>

          <template v-if="batch">
            <div class="summary-grid">
              <div class="sum"><div class="sum-label">总数</div><div class="sum-value">{{ batch.summary.total }}</div></div>
              <div class="sum"><div class="sum-label">高风险</div><div class="sum-value" style="color: #e1544f">{{ batch.summary.high_risk }}</div></div>
              <div class="sum"><div class="sum-label">中风险</div><div class="sum-value" style="color: #d97a12">{{ batch.summary.medium_risk }}</div></div>
              <div class="sum"><div class="sum-label">低风险</div><div class="sum-value" style="color: #22a35a">{{ batch.summary.low_risk }}</div></div>
              <div class="sum"><div class="sum-label">预测会流失</div><div class="sum-value">{{ batch.summary.predicted_churn }}</div></div>
              <div class="sum"><div class="sum-label">平均概率</div><div class="sum-value">{{ (batch.summary.avg_probability * 100).toFixed(1) }}%</div></div>
            </div>
            <el-table :data="batch.items.slice(0, 15)" size="small" stripe style="margin-top: 14px">
              <el-table-column prop="customerID" label="客户编号" width="130" />
              <el-table-column label="流失概率" width="110">
                <template #default="{ row }">{{ (row.churn_probability * 100).toFixed(1) }}%</template>
              </el-table-column>
              <el-table-column label="风险等级" width="100">
                <template #default="{ row }"><el-tag :type="tagType(row.risk_level)" size="small" round>{{ row.risk_level }}</el-tag></template>
              </el-table-column>
              <el-table-column label="主要风险因素" min-width="300">
                <template #default="{ row }">
                  <el-tag v-for="f in row.risk_factors.slice(0, 3)" :key="f.feature" size="small" type="info" effect="plain" style="margin-right: 4px">
                    {{ f.feature }}={{ f.value }}
                  </el-tag>
                  <span v-if="!row.risk_factors.length" class="muted">—</span>
                </template>
              </el-table-column>
            </el-table>
            <div class="hint">仅显示前 15 条；完整名单（共 {{ batch.count }} 条）与筛选请到「风险名单」页查看，本次结果已写入预测记录。</div>
          </template>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'

// 数据全部来自 SpringBoot：
// - 客户下拉/资料：GET /api/customers（keyword 远程搜索）、GET /api/customers/{id}
// - 单条预测：POST /api/predict/single {customerID}
// - 批量预测：POST /api/predict/batch {}（空 = 全部客户）
const tab = ref('single')
const loading = ref(false)
const loadingCustomer = ref(false)
const batchLoading = ref(false)
const selectedID = ref('')
const options = ref([])
const searching = ref(false)
const customer = ref(null)
const result = ref(null)
const batch = ref(null)

// 客户资料展示字段（与训练数据 19 个特征列一一对应）
const fields = [
  { key: 'gender', label: '性别' },
  { key: 'SeniorCitizen', label: '是否老年人' },
  { key: 'Partner', label: '是否有伴侣' },
  { key: 'Dependents', label: '是否有家属' },
  { key: 'tenure', label: '在网月数' },
  { key: 'PhoneService', label: '电话服务' },
  { key: 'MultipleLines', label: '多线路' },
  { key: 'InternetService', label: '网络服务' },
  { key: 'OnlineSecurity', label: '在线安全' },
  { key: 'OnlineBackup', label: '在线备份' },
  { key: 'DeviceProtection', label: '设备保护' },
  { key: 'TechSupport', label: '技术支持' },
  { key: 'StreamingTV', label: '流媒体电视' },
  { key: 'StreamingMovies', label: '流媒体电影' },
  { key: 'Contract', label: '合同类型' },
  { key: 'PaperlessBilling', label: '无纸化账单' },
  { key: 'PaymentMethod', label: '支付方式' },
  { key: 'MonthlyCharges', label: '月消费' },
  { key: 'TotalCharges', label: '累计消费' },
]

const pct = computed(() => (result.value ? result.value.churn_probability * 100 : 0))

function formatValue(v) {
  if (v === null || v === undefined) return '—'
  return String(v)
}
function tagType(level) {
  return level === '高风险' ? 'danger' : level === '中风险' ? 'warning' : 'success'
}
function probColor(p) {
  return p >= 0.6 ? '#e1544f' : p >= 0.35 ? '#f0a23b' : '#4caf7d'
}

async function searchCustomers(q) {
  searching.value = true
  try {
    const res = await api.customers({ page: 1, size: 20, keyword: q ? q.trim() : undefined })
    options.value = res.records
  } catch {
    options.value = []
  } finally {
    searching.value = false
  }
}

async function loadCustomer(id) {
  if (!id) {
    customer.value = null
    result.value = null
    return
  }
  loadingCustomer.value = true
  result.value = null
  try {
    customer.value = await api.customer(id)
    // 保证下拉框能显示当前客户编号
    if (!options.value.some((c) => c.customerID === id)) {
      options.value = [customer.value, ...options.value]
    }
  } catch (e) {
    customer.value = null
    ElMessage.error(`加载客户失败：${e.message}`)
  } finally {
    loadingCustomer.value = false
  }
}

function onSelectCustomer(id) {
  loadCustomer(id)
}

async function fillSample() {
  selectedID.value = '0295-PPHDO'
  await loadCustomer('0295-PPHDO')
}

async function submit() {
  if (!selectedID.value) return
  loading.value = true
  try {
    result.value = await api.predictSingle(selectedID.value)
    ElMessage.success('预测完成，结果已写入预测记录')
  } catch (e) {
    ElMessage.error(`预测失败：${e.message}`)
  } finally {
    loading.value = false
  }
}

async function runBatchAll() {
  batchLoading.value = true
  try {
    const res = await api.predictBatch()
    batch.value = res
    const s = res.summary || {}
    ElMessage.success(`批量预测完成：共 ${s.total} 条，高风险 ${s.high_risk} / 中风险 ${s.medium_risk} / 低风险 ${s.low_risk}`)
  } catch (e) {
    ElMessage.error(`批量预测失败：${e.message}`)
  } finally {
    batchLoading.value = false
  }
}

onMounted(() => {
  searchCustomers('')
  fillSample()
})
</script>

<style scoped>
.tabs :deep(.el-tabs__header) { margin-bottom: 16px; }
.picker { margin-bottom: 16px; }
.picker-row { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.picker-tip { font-size: 12px; color: #8a94a6; margin-top: 10px; line-height: 1.7; }
.predict-grid { display: grid; grid-template-columns: 1.35fr 1fr; gap: 16px; align-items: start; }
.result { position: sticky; top: 16px; }
.result-head { display: flex; align-items: center; gap: 22px; padding: 6px 0 4px; }
.pct-num { font-size: 22px; font-weight: 700; color: #1f2d3d; }
.pct-sub { font-size: 11px; color: #8a94a6; }
.result-meta { display: flex; flex-direction: column; gap: 10px; }
.result-desc { font-size: 12px; color: #5b6b8c; line-height: 1.8; }
.detail-title { font-size: 14px; font-weight: 600; margin: 16px 0 8px; }
.factors { display: flex; flex-direction: column; gap: 8px; }
.factor { background: #f7f9fc; border-radius: 8px; padding: 9px 12px; }
.factor-top { font-size: 13px; color: #1f2d3d; }
.imp { font-size: 11px; color: #8a94a6; margin-left: 6px; }
.factor-reason { font-size: 12px; color: #5b6b8c; margin-top: 3px; line-height: 1.6; }
.summary-grid { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; margin-top: 16px; }
.sum { background: #f7f9fc; border-radius: 10px; padding: 12px 14px; }
.sum-label { font-size: 12px; color: #8a94a6; }
.sum-value { font-size: 20px; font-weight: 700; margin-top: 2px; }
.hint { font-size: 12px; color: #8a94a6; margin-top: 10px; }
.muted { color: #b0b8c8; }
@media (max-width: 1100px) {
  .predict-grid { grid-template-columns: 1fr; }
  .summary-grid { grid-template-columns: repeat(3, 1fr); }
}
</style>
