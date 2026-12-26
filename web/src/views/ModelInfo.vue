<template>
  <div v-loading="loading" class="page">
    <div class="page-title">模型信息</div>
    <div class="page-sub">模型：随机森林（06 网格搜索最优参数）· 数据来自业务后端 /api/dashboard/overview 与 model_metric 表</div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      class="rule-alert"
      title="风险等级判定规则"
      description="流失概率 ≥ 0.60 为高风险，0.35–0.60 为中风险，< 0.35 为低风险（推荐阈值 0.35 来自 OOF 折外预测的业务代价最优）"
    />

    <div class="stat-grid">
      <div class="card stat">
        <div class="stat-label">模型</div>
        <div class="stat-value" style="font-size: 22px">{{ m.name || '随机森林' }}</div>
        <div class="stat-note">n_estimators=400 · max_depth=8 · min_samples_leaf=5</div>
      </div>
      <div class="card stat">
        <div class="stat-label">测试集 Accuracy</div>
        <div class="stat-value">{{ fmt(m.accuracy) }}</div>
        <div class="stat-note">Precision {{ fmt(m.precision) }} · Recall {{ fmt(m.recall) }}</div>
      </div>
      <div class="card stat">
        <div class="stat-label">测试集 F1</div>
        <div class="stat-value">{{ fmt(m.f1) }}</div>
        <div class="stat-note">PR-AUC {{ fmt(m.prAuc) }}</div>
      </div>
      <div class="card stat">
        <div class="stat-label">测试集 ROC-AUC</div>
        <div class="stat-value">{{ fmt(m.rocAuc) }}</div>
        <div class="stat-note">5 折 CV {{ fmt(m.cvAuc) }} ± {{ fmt(m.cvStd) }}</div>
      </div>
    </div>

    <div class="chart-grid">
      <div class="card">
        <div class="card-title">特征重要性 Top 10<small>随机森林不纯度重要性（按原始字段汇总）</small></div>
        <div ref="featEl" class="chart"></div>
      </div>
      <div class="card">
        <div class="card-title">防泄漏对照实验<small>表 30：同一 5 折 CV 下四种做法</small></div>
        <div ref="leakEl" class="chart"></div>
      </div>
    </div>

    <div class="card">
      <div class="card-title">学习曲线<small>图 8：训练集 / 验证集 ROC-AUC 随训练样本量的变化</small></div>
      <div ref="lcEl" class="chart" style="height: 320px"></div>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { api } from '../api'

// 数据来自 GET /api/dashboard/overview：
// models（model_metric 表）、featureImportance、leakage、learningCurve（P1 的 09/11 结果）
const loading = ref(true)
const data = ref(null)

const featEl = ref(null)
const leakEl = ref(null)
const lcEl = ref(null)
let charts = []

const m = computed(() => {
  const models = data.value?.models || []
  return models.find((x) => x.isBest) || models.find((x) => x.name === '随机森林') || {}
})
const fmt = (v) => (v == null ? '—' : Number(v).toFixed(4))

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

  // 1) 特征重要性 Top 10
  const feats = [...(d.featureImportance || [])].reverse()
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

  // 2) 防泄漏对照实验（表 30）
  const leak = d.leakage || []
  const shortNames = ['① 正确基线', '② 预处理泄漏', '③ 过采样泄漏', '④ 折内过采样']
  init(leakEl.value, {
    tooltip: { trigger: 'axis', valueFormatter: (v) => Number(v).toFixed(4) },
    legend: { bottom: 0 },
    grid: { left: 48, right: 16, top: 20, bottom: 46 },
    xAxis: { type: 'category', data: shortNames, axisTick: { show: false }, axisLabel: { fontSize: 11 } },
    yAxis: { type: 'value', min: 0, max: 1 },
    color: ['#4c72b0', '#55a868'],
    series: [
      { name: 'CV ROC-AUC', type: 'bar', barWidth: 18, itemStyle: { borderRadius: [3, 3, 0, 0] }, data: leak.map((l) => l.auc) },
      { name: 'CV F1', type: 'bar', barWidth: 18, itemStyle: { borderRadius: [3, 3, 0, 0] }, data: leak.map((l) => l.f1) },
    ],
  })

  // 3) 学习曲线（图 8）
  const lc = d.learningCurve || []
  const models = ['决策树', '随机森林', 'SVM-RBF']
  const sizes = [...new Set(lc.map((p) => p.size))]
  const palette = { '决策树': '#dd8452', '随机森林': '#4c72b0', 'SVM-RBF': '#55a868' }
  const series = []
  models.forEach((mo) => {
    const pts = lc.filter((p) => p.model === mo)
    series.push({
      name: `${mo} 验证`, type: 'line', smooth: true, symbolSize: 5,
      data: sizes.map((s) => pts.find((p) => p.size === s)?.valAuc ?? null),
      lineStyle: { width: 2.2, color: palette[mo] }, itemStyle: { color: palette[mo] },
    })
    series.push({
      name: `${mo} 训练`, type: 'line', smooth: true, symbolSize: 5,
      data: sizes.map((s) => pts.find((p) => p.size === s)?.trainAuc ?? null),
      lineStyle: { width: 1.5, type: 'dashed', color: palette[mo] }, itemStyle: { color: palette[mo] },
    })
  })
  init(lcEl.value, {
    tooltip: { trigger: 'axis', valueFormatter: (v) => (v == null ? '—' : Number(v).toFixed(4)) },
    legend: { bottom: 0, itemWidth: 16, itemHeight: 8, textStyle: { fontSize: 11 } },
    grid: { left: 50, right: 20, top: 20, bottom: 52 },
    xAxis: { type: 'category', data: sizes.map(String), name: '训练样本数', axisTick: { show: false } },
    yAxis: { type: 'value', min: 0.7, max: 1.0, name: 'ROC-AUC' },
    series,
  })
}

onMounted(async () => {
  try {
    data.value = await api.dashboardOverview()
    await nextTick()
    render()
    window.addEventListener('resize', onResize)
  } catch (e) {
    ElMessage.error(`加载模型信息失败：${e.message}`)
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
.rule-alert { margin-bottom: 16px; border-radius: 10px; }
.stat { display: flex; flex-direction: column; gap: 2px; }
.stat-label { font-size: 13px; color: #8a94a6; }
.stat-value { font-size: 26px; font-weight: 700; line-height: 1.3; }
.stat-note { font-size: 12px; color: #8a94a6; }
.chart { height: 300px; }
</style>
