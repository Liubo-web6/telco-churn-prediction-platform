<template>
  <div v-loading="loading" class="page">
    <div class="page-title">首页看板</div>
    <div class="page-sub">数据集：Telco Customer Churn（7043 条 × 21 列）· 模型：{{ best.name || '随机森林' }} · 判定阈值 {{ thresholds.predict ?? 0.35 }}</div>

    <div class="stat-grid">
      <div class="card stat">
        <div class="stat-icon" style="background: #e8f1ff; color: #2563eb"><el-icon :size="22"><User /></el-icon></div>
        <div>
          <div class="stat-label">客户总数</div>
          <div class="stat-value">{{ totalText }}</div>
          <div class="stat-note">流失 {{ churnYesText }} 人 · 流失率 {{ churnRateText }}</div>
        </div>
      </div>
      <div class="card stat">
        <div class="stat-icon" style="background: #ffecec; color: #e1544f"><el-icon :size="22"><Warning /></el-icon></div>
        <div>
          <div class="stat-label">高风险客户</div>
          <div class="stat-value">{{ riskHigh }}</div>
          <div class="stat-note">测试集 {{ customerCountText }} 人中（≥ 0.60）</div>
        </div>
      </div>
      <div class="card stat">
        <div class="stat-icon" style="background: #e9f8ef; color: #22a35a"><el-icon :size="22"><TrendCharts /></el-icon></div>
        <div>
          <div class="stat-label">{{ best.name || '随机森林' }} ROC-AUC</div>
          <div class="stat-value">{{ rfAuc }}</div>
          <div class="stat-note">5 折 CV {{ rfCv }} ± {{ rfStd }}</div>
        </div>
      </div>
      <div class="card stat">
        <div class="stat-icon" style="background: #fff3e2; color: #d97a12"><el-icon :size="22"><Odometer /></el-icon></div>
        <div>
          <div class="stat-label">推荐判定阈值</div>
          <div class="stat-value">{{ thresholds.predict ?? 0.35 }}</div>
          <div class="stat-note">代价 5×漏判 + 1×误报 最优</div>
        </div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="card">
        <div class="card-title">测试集风险等级分布<small>{{ best.name || '随机森林' }} · 阈值 {{ thresholds.predict ?? 0.35 }} · {{ customerCountText }} 人</small></div>
        <div ref="riskEl" class="chart"></div>
      </div>
      <div class="card">
        <div class="card-title">三种模型测试集指标对比<small>决策树 / 随机森林 / SVM-RBF</small></div>
        <div ref="modelEl" class="chart"></div>
      </div>
    </div>

    <div class="chart-grid" style="margin-bottom: 0">
      <div class="card">
        <div class="card-title">特征重要性 Top 10<small>按原始字段汇总的不纯度重要性</small></div>
        <div ref="featEl" class="chart"></div>
      </div>
      <div class="card">
        <div class="card-title">阈值–业务代价曲线<small>OOF 折外预测 · 代价 = 5×漏判 + 1×误报</small></div>
        <div ref="costEl" class="chart"></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { api } from '../api'

// 数据来自 P3-5 看板接口 GET /api/dashboard/overview：
// summary / dataset / thresholds / models 实时查库，图表数据来自后端静态分析结果
const loading = ref(true)
const data = ref(null)

const riskEl = ref(null)
const modelEl = ref(null)
const featEl = ref(null)
const costEl = ref(null)
let charts = []

const dataset = computed(() => data.value?.dataset || {})
const summary = computed(() => data.value?.summary || {})
const thresholds = computed(() => data.value?.thresholds || {})
const best = computed(() => summary.value.bestModel || {})
const riskHigh = computed(() => (summary.value.riskDistribution || []).find((r) => r.name === '高风险')?.value ?? '—')

const fmtInt = (n) => Number(n || 0).toLocaleString()
const totalText = computed(() => fmtInt(dataset.value.total))
const churnYesText = computed(() => fmtInt(dataset.value.churnYes))
const churnRateText = computed(() => `${((dataset.value.churnRate || 0) * 100).toFixed(2)}%`)
const customerCountText = computed(() => fmtInt(summary.value.customerCount))
const fixed4 = (v) => (v == null ? '—' : Number(v).toFixed(4))
const rfAuc = computed(() => fixed4(best.value.rocAuc))
const rfCv = computed(() => fixed4(best.value.cvAuc))
const rfStd = computed(() => fixed4(best.value.cvStd))

function init(el, option) {
  const c = echarts.init(el)
  c.setOption(option)
  charts.push(c)
}

function onResize() {
  charts.forEach((c) => c.resize())
}

function render() {
  const d = data.value
  if (!d) return
  const { models, featureImportance, thresholdCurve } = d
  // 风险等级分布在 summary 里（数据库实时统计，按每客户最新预测去重）
  const riskDistribution = d.summary?.riskDistribution || []

  // 1) 风险等级分布（环形图）
  init(riskEl.value, {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 人（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 9, itemHeight: 9 },
    color: ['#e1544f', '#f0a23b', '#4caf7d'],
    series: [{
      type: 'pie',
      radius: ['52%', '74%'],
      center: ['50%', '44%'],
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      data: riskDistribution,
    }],
    graphic: [
      { type: 'text', left: 'center', top: '36%', style: { text: String(summary.value.customerCount ?? '—'), fontSize: 26, fontWeight: 700, fill: '#1f2d3d' } },
      { type: 'text', left: 'center', top: '48%', style: { text: '已预测客户', fontSize: 12, fill: '#8a94a6' } },
    ],
  })

  // 2) 三模型指标对比
  const keys = [
    ['accuracy', 'Accuracy'], ['f1', 'F1'], ['rocAuc', 'ROC-AUC'], ['prAuc', 'PR-AUC'],
  ]
  init(modelEl.value, {
    tooltip: { trigger: 'axis', valueFormatter: (v) => Number(v).toFixed(4) },
    legend: { bottom: 0, icon: 'roundRect', itemWidth: 12, itemHeight: 8 },
    grid: { left: 44, right: 16, top: 20, bottom: 46 },
    xAxis: { type: 'category', data: models.map((m) => m.name), axisTick: { show: false } },
    yAxis: { type: 'value', min: 0.4, max: 0.9 },
    color: ['#4c72b0', '#55a868', '#dd8452', '#8172b3'],
    series: keys.map(([k, name]) => ({
      name, type: 'bar', barWidth: 14, itemStyle: { borderRadius: [3, 3, 0, 0] },
      data: models.map((m) => m[k]),
    })),
  })

  // 3) 特征重要性 Top 10（倒序画横向条形图，最高在顶部）
  const feats = [...featureImportance].reverse()
  init(featEl.value, {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, valueFormatter: (v) => Number(v).toFixed(4) },
    grid: { left: 118, right: 46, top: 8, bottom: 20 },
    xAxis: { type: 'value', axisLabel: { fontSize: 10 } },
    yAxis: { type: 'category', data: feats.map((f) => f.feature), axisLabel: { fontSize: 11 }, axisTick: { show: false } },
    series: [{
      type: 'bar', barWidth: 12, data: feats.map((f) => f.importance),
      itemStyle: { color: '#3b82f6', borderRadius: [0, 4, 4, 0] },
      label: { show: true, position: 'right', fontSize: 10, color: '#5b6b8c', formatter: (p) => p.value.toFixed(3) },
    }],
  })

  // 4) 阈值–业务代价曲线
  const recThr = String(thresholds.value.predict ?? 0.35)
  init(costEl.value, {
    tooltip: { trigger: 'axis', valueFormatter: (v) => `${v}` },
    grid: { left: 56, right: 24, top: 24, bottom: 42 },
    xAxis: { type: 'category', data: thresholdCurve.map((c) => Number(c.threshold).toFixed(2)), name: '阈值', nameGap: 8, axisLabel: { fontSize: 10, interval: 1 } },
    yAxis: { type: 'value', name: '总代价' },
    series: [{
      type: 'line', smooth: true, symbol: 'none',
      data: thresholdCurve.map((c) => c.cost),
      lineStyle: { color: '#7c5cfc', width: 2.5 },
      areaStyle: { color: 'rgba(124, 92, 252, .12)' },
      markLine: {
        symbol: 'none',
        data: [{ xAxis: recThr, label: { formatter: `推荐 ${recThr}`, color: '#e1544f', fontSize: 11 }, lineStyle: { color: '#e1544f', type: 'dashed' } }],
      },
    }],
  })
}

onMounted(async () => {
  try {
    data.value = await api.dashboardOverview()
    await nextTick()
    render()
    window.addEventListener('resize', onResize)
  } catch (e) {
    ElMessage.error(`加载看板失败：${e.message}`)
  } finally {
    loading.value = false
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  charts.forEach((c) => c.dispose())
  charts = []
})
</script>

<style scoped>
.stat { display: flex; align-items: center; gap: 14px; }
.stat-icon { width: 48px; height: 48px; border-radius: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
.stat-label { font-size: 13px; color: #8a94a6; }
.stat-value { font-size: 26px; font-weight: 700; line-height: 1.25; margin: 2px 0; }
.stat-note { font-size: 12px; color: #8a94a6; }
.chart { height: 300px; }
</style>
