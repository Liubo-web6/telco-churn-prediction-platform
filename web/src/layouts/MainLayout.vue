<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="brand">
        <div class="brand-logo"><el-icon :size="22"><TrendCharts /></el-icon></div>
        <div>
          <div class="brand-name">流失预警平台</div>
          <div class="brand-sub">Telco Churn AI</div>
        </div>
      </div>

      <el-menu :default-active="route.path" router class="menu" background-color="transparent" text-color="#aab6cf" active-text-color="#ffffff">
        <el-menu-item index="/dashboard">
          <el-icon><DataAnalysis /></el-icon><span>首页看板</span>
        </el-menu-item>
        <el-menu-item index="/risk">
          <el-icon><Warning /></el-icon><span>风险名单</span>
        </el-menu-item>
        <el-menu-item index="/predict">
          <el-icon><MagicStick /></el-icon><span>流失预测</span>
        </el-menu-item>
        <el-menu-item index="/model">
          <el-icon><Cpu /></el-icon><span>模型信息</span>
        </el-menu-item>
      </el-menu>

      <div class="aside-foot">
        <div>课程作品 · 数据分析 + AI 应用</div>
        <div>数据：Telco Customer Churn</div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="crumb">
          <span class="crumb-root">首页</span>
          <el-icon :size="12"><ArrowRight /></el-icon>
          <span class="crumb-cur">{{ route.meta.title || '' }}</span>
        </div>
        <div class="header-right">
          <el-tooltip :content="online ? '业务后端（127.0.0.1:8080）运行正常，数据库已连接' : '业务后端未启动：VSCode 按 Ctrl+Shift+P → 运行任务 → 启动-业务后端(8080)'">
            <el-tag :type="online ? 'success' : 'danger'" effect="light" round>
              <span class="dot" :class="online ? 'on' : 'off'"></span>
              服务 {{ online ? '在线' : '离线' }}
            </el-tag>
          </el-tooltip>
          <el-dropdown @command="onCommand">
            <span class="user">
              <el-avatar :size="28" class="avatar">{{ avatarText }}</el-avatar>
              <span>{{ displayName }}</span>
              <el-icon :size="12"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '../api'

const route = useRoute()
const router = useRouter()
const online = ref(false)
let timer = null

// 当前登录用户（登录成功后存入 localStorage）
const user = api.currentUser()
const displayName = user.nickname || user.username || '用户'
const avatarText = (displayName || 'U').slice(0, 1).toUpperCase()

async function checkHealth() {
  try {
    const r = await api.health()
    online.value = r.status === 'ok' && r.database === 'ok'
  } catch {
    online.value = false
  }
}

function onCommand(cmd) {
  if (cmd === 'logout') {
    api.logout()
    router.replace('/login')
  }
}

onMounted(() => {
  checkHealth()
  timer = setInterval(checkHealth, 10000)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<style scoped>
.layout { height: 100vh; }
.aside {
  background: #16233f;
  display: flex;
  flex-direction: column;
  padding: 0 12px;
  overflow: hidden;
}
.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 8px 22px;
  color: #fff;
}
.brand-logo {
  width: 38px; height: 38px; border-radius: 10px;
  background: linear-gradient(135deg, #3b82f6, #22d3ee);
  display: flex; align-items: center; justify-content: center;
  flex-shrink: 0;
}
.brand-name { font-size: 16px; font-weight: 700; letter-spacing: 1px; }
.brand-sub { font-size: 11px; color: #7f8db0; margin-top: 2px; }
.menu { border-right: none; flex: 1; }
.menu :deep(.el-menu-item) {
  height: 46px;
  border-radius: 8px;
  margin-bottom: 6px;
  font-size: 14px;
}
.menu :deep(.el-menu-item:hover) { background: #1f3157; color: #fff; }
.menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, #2563eb, #3b82f6);
  color: #fff;
  box-shadow: 0 4px 12px rgba(37, 99, 235, .35);
}
.aside-foot {
  padding: 14px 8px 18px;
  font-size: 11px;
  line-height: 1.8;
  color: #6b7a9e;
  border-top: 1px solid rgba(255, 255, 255, .06);
}
.header {
  height: 60px;
  background: #fff;
  border-bottom: 1px solid #e9edf5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
}
.crumb { display: flex; align-items: center; gap: 6px; font-size: 13px; color: #8a94a6; }
.crumb-cur { color: #1f2d3d; font-weight: 600; }
.header-right { display: flex; align-items: center; gap: 18px; }
.dot { display: inline-block; width: 7px; height: 7px; border-radius: 50%; margin-right: 5px; vertical-align: 1px; }
.dot.on { background: #22c55e; }
.dot.off { background: #ef4444; }
.user { display: flex; align-items: center; gap: 6px; cursor: pointer; font-size: 13px; color: #1f2d3d; }
.avatar { background: #2563eb; font-size: 13px; }
.main { padding: 0; background: #f4f6fb; overflow-y: auto; }
</style>
