<template>
  <div class="login-wrap">
    <div class="brand-side">
      <div class="brand-top">
        <div class="logo"><el-icon :size="26"><TrendCharts /></el-icon></div>
        <span>Telco Churn AI</span>
      </div>
      <div class="brand-main">
        <h1>电信客户流失<br />预测与预警平台</h1>
        <p>用机器学习提前识别可能流失的客户，把“事后挽留”变成“事前预警”。</p>
        <div class="features">
          <div class="feature">
            <el-icon :size="18"><Cpu /></el-icon>
            <div>
              <b>随机森林模型</b>
              <span>测试集 ROC-AUC 0.8421，5 折交叉验证 0.8481</span>
            </div>
          </div>
          <div class="feature">
            <el-icon :size="18"><Warning /></el-icon>
            <div>
              <b>智能风险分级</b>
              <span>判定阈值 0.35，高 / 中 / 低三级，自动生成挽留名单</span>
            </div>
          </div>
          <div class="feature">
            <el-icon :size="18"><DataAnalysis /></el-icon>
            <div>
              <b>批量预测与看板</b>
              <span>单条预测、CSV 批量筛查、模型指标一目了然</span>
            </div>
          </div>
        </div>
      </div>
      <div class="brand-foot">《大型数据库技术与数据挖掘》期末作品 · 数据来源：Telco Customer Churn（7043 条）</div>
    </div>

    <div class="form-side">
      <div class="form-box">
        <h2>欢迎登录</h2>
        <p class="form-sub">登录后进入客户流失预警工作台</p>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="submit">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="账号" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="密码" :prefix-icon="Lock" />
          </el-form-item>
          <el-button type="primary" class="login-btn" :loading="loading" @click="submit">登 录</el-button>
        </el-form>

        <div class="tip">
          <el-icon :size="14"><InfoFilled /></el-icon>
          <span>演示账号：<b>admin</b>　密码：<b>123456</b>（由 SpringBoot 后端校验密码并签发 JWT，12 小时内有效）</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { InfoFilled, Lock, User } from '@element-plus/icons-vue'
import { api } from '../api'

const router = useRouter()
const route = useRoute()
const formRef = ref(null)
const loading = ref(false)
const form = reactive({ username: 'admin', password: '123456' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
}

async function submit() {
  formRef.value.validate(async (ok) => {
    if (!ok) return
    loading.value = true
    try {
      await api.login(form.username, form.password)
      ElMessage.success('登录成功')
      router.replace(route.query.redirect || '/dashboard')
    } catch (e) {
      ElMessage.error(e.message || '登录失败')
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.login-wrap { display: flex; height: 100vh; min-height: 600px; }
.brand-side {
  width: 46%;
  padding: 36px 48px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  color: #fff;
  background: radial-gradient(circle at 20% 15%, #2f5fd0 0%, transparent 45%),
              radial-gradient(circle at 85% 85%, #0ea5e9 0%, transparent 40%),
              linear-gradient(140deg, #0d1b3a 0%, #16306b 60%, #1d4ed8 100%);
}
.brand-top { display: flex; align-items: center; gap: 10px; font-size: 16px; font-weight: 700; letter-spacing: 1px; }
.logo {
  width: 42px; height: 42px; border-radius: 12px;
  background: linear-gradient(135deg, #3b82f6, #22d3ee);
  display: flex; align-items: center; justify-content: center;
}
.brand-main h1 { font-size: 38px; line-height: 1.3; margin: 0 0 16px; letter-spacing: 2px; }
.brand-main p { color: #c7d5f5; font-size: 15px; line-height: 1.8; margin: 0 0 34px; max-width: 420px; }
.features { display: flex; flex-direction: column; gap: 14px; }
.feature {
  display: flex; align-items: center; gap: 12px;
  background: rgba(255, 255, 255, .08);
  border: 1px solid rgba(255, 255, 255, .12);
  border-radius: 12px;
  padding: 12px 16px;
  max-width: 430px;
  backdrop-filter: blur(4px);
}
.feature b { display: block; font-size: 14px; margin-bottom: 2px; }
.feature span { font-size: 12px; color: #b9c9ee; }
.brand-foot { font-size: 12px; color: #8fa4d4; }
.form-side { flex: 1; display: flex; align-items: center; justify-content: center; background: #f7f9fc; }
.form-box { width: 380px; background: #fff; border-radius: 16px; padding: 40px 36px; box-shadow: 0 12px 40px rgba(15, 30, 70, .1); }
.form-box h2 { margin: 0 0 6px; font-size: 26px; }
.form-sub { color: #8a94a6; font-size: 13px; margin: 0 0 28px; }
.login-btn { width: 100%; height: 46px; font-size: 15px; letter-spacing: 4px; margin-top: 4px; }
.tip {
  display: flex; align-items: flex-start; gap: 6px;
  margin-top: 22px; padding: 10px 12px;
  background: #f0f6ff; border-radius: 8px;
  color: #5b6b8c; font-size: 12px; line-height: 1.7;
}
.tip b { color: #2563eb; }
@media (max-width: 900px) {
  .brand-side { display: none; }
}
</style>
