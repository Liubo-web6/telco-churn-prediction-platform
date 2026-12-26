import axios from 'axios'

// 所有请求走 /api 前缀，由 vite 代理到 SpringBoot 业务后端（127.0.0.1:8080）
const http = axios.create({ baseURL: '/api', timeout: 120000 })

// 请求拦截：自动带上登录后保存的 JWT（Authorization: Bearer <token>）
http.interceptors.request.use((config) => {
  const token = localStorage.getItem('churn_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

// 响应拦截：成功直接返回 data；失败统一提取后端 {code, message}；
// 受保护接口返回 401（未登录 / 过期）时清掉登录态并回登录页
http.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const status = err.response?.status
    const data = err.response?.data
    const isLogin = String(err.config?.url || '').includes('/auth/login')
    let msg = data?.message || data?.detail || err.message || '请求失败'
    if (typeof msg !== 'string') msg = '请求失败'
    if (status === 401 && !isLogin) {
      localStorage.removeItem('churn_token')
      localStorage.removeItem('churn_user')
      if (window.location.pathname !== '/login') window.location.href = '/login'
    }
    return Promise.reject(new Error(msg))
  }
)

// 后端返回 camelCase（churnProbability / riskLevel / riskFactors...），
// 页面沿用原来的 snake_case 结构，这里统一转换一次，图表与表格代码不用改
function adaptItem(it) {
  return {
    customerID: it.customerID,
    churn_probability: Number(it.churnProbability),
    predicted_churn: it.predictedChurn ? 1 : 0,
    risk_level: it.riskLevel,
    risk_factors: it.riskFactors || [],
    threshold: it.threshold,
    model: it.model,
    recordId: it.recordId,
    createdAt: it.createdAt,
  }
}

function adaptRecords(list) {
  return (list || []).map((r) => ({
    ...adaptItem(r),
    id: r.id,
    batchId: r.batchId,
    predictType: r.predictType,
    createdBy: r.createdBy,
  }))
}

export const api = {
  // ---------------- 认证 ----------------
  async login(username, password) {
    const res = await http.post('/auth/login', { username, password })
    localStorage.setItem('churn_token', res.token)
    localStorage.setItem('churn_user', JSON.stringify(res.user || {}))
    return res
  },
  logout() {
    localStorage.removeItem('churn_token')
    localStorage.removeItem('churn_user')
  },
  currentUser() {
    try {
      return JSON.parse(localStorage.getItem('churn_user') || '{}')
    } catch {
      return {}
    }
  },

  // ---------------- 系统 ----------------
  health: () => http.get('/health'),

  // ---------------- 看板（P3-5） ----------------
  dashboardOverview: () => http.get('/dashboard/overview'),
  dashboardSummary: () => http.get('/dashboard/summary'),
  async riskSummary() {
    const s = await http.get('/dashboard/summary')
    const count = (name) => s.riskDistribution.find((x) => x.name === name)?.value ?? 0
    return {
      total: s.predictedCustomers,
      high_risk: count('高风险'),
      medium_risk: count('中风险'),
      low_risk: count('低风险'),
      predicted_churn: s.predictedChurn,
      avg_probability: s.avgProbability,
    }
  },

  // ---------------- 客户（P3-4） ----------------
  customers: (params) => http.get('/customers', { params }),
  customer: (id) => http.get(`/customers/${encodeURIComponent(id)}`),

  // ---------------- 预测（P3-4） ----------------
  // 单条：传 customerID，后端从数据库取客户信息调 P2 模型并落库
  async predictSingle(customerID) {
    return adaptItem(await http.post('/predict/single', { customerID }))
  },
  // 批量：传 customerIDs；不传或空数组 = 全部客户
  async predictBatch(customerIDs) {
    const body = customerIDs && customerIDs.length ? { customerIDs } : {}
    const res = await http.post('/predict/batch', body)
    return { ...res, items: adaptRecords(res.items) }
  },
  // 风险名单：每个客户最新一条预测（去重），参数 page / size / riskLevel / keyword
  async predictions(params) {
    const res = await http.get('/predictions/latest', { params })
    return { ...res, records: adaptRecords(res.records) }
  },
  // 全部预测记录（含历史重复），参数 page / size / riskLevel / customerID
  rawPredictions: (params) => http.get('/predictions', { params }),
}
