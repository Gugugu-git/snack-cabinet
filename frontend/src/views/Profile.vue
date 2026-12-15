<template>
  <div class="page profile-page">
    <div class="nav-bar">
      <button class="nav-action" @click="router.push('/orders')">我的订单</button>
      <span class="nav-title">我的</span>
      <button class="nav-action" @click="router.push('/notices')">通知</button>
    </div>

    <div class="profile-card glass">
      <div class="avatar">{{ (auth.user?.nickname || '?').slice(0, 1) }}</div>
      <div class="profile-main">
        <h2>{{ auth.user?.nickname }}</h2>
        <p class="muted">@{{ auth.user?.username }} · {{ roleText }}</p>
      </div>
      <span class="chip blue">{{ roleText }}</span>
    </div>

    <div class="card menu">
      <div class="menu-item" @click="router.push('/orders')">
        <span>我的订单</span>
        <span class="arrow">›</span>
      </div>
      <div class="menu-item" @click="router.push('/notices')">
        <span>站内通知</span>
        <span class="arrow">›</span>
      </div>
      <div v-if="isShareholder" class="menu-item" @click="showDividend = true">
        <span>我的分红</span>
        <span class="arrow">›</span>
      </div>
    </div>

    <div v-if="isShareholder" class="card">
      <p class="section-title">分红记录</p>
      <div v-if="!dividends.length" class="muted">暂无分红结算</div>
      <div v-for="d in dividends" :key="d.id" class="dividend-row">
        <div>
          <p>{{ d.period }} 结算</p>
          <span class="muted">{{ d.status === 'CONFIRMED' ? '已确认' : '待确认' }} · 比例 {{ (Number(d.shareRatio) * 100).toFixed(0) }}%</span>
        </div>
        <span class="price">{{ Number(d.amount).toFixed(2) }}</span>
      </div>
    </div>

    <div class="card">
      <div class="menu-item" @click="scan">
        <span>扫码购买</span>
        <span class="arrow">›</span>
      </div>
      <div class="menu-item" @click="logout">
        <span style="color: var(--red)">退出登录</span>
        <span class="arrow">›</span>
      </div>
    </div>

    <p class="version">宿舍零食柜 v1.0 · 课程演示版本</p>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import http from '../api'
import { auth } from '../store'

const router = useRouter()
const dividends = ref([])
const showDividend = ref(false)

const roleText = computed(() => ({ STUDENT: '学生', SHAREHOLDER: '宿舍股东', ADMIN: '管理员' }[auth.user?.role] || '学生'))
const isShareholder = computed(() => auth.user?.role === 'SHAREHOLDER')

onMounted(async () => {
  if (isShareholder.value) {
    try {
      dividends.value = await http.get('/dividend/my')
    } catch (e) {
      /* ignore */
    }
  }
})

function scan() {
  router.push('/s/qrc_cab502_2026')
}

function logout() {
  auth.clear()
  router.replace('/login')
}
</script>

<style scoped>
.profile-card {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 20px;
  padding: 20px;
}

.avatar {
  width: 58px;
  height: 58px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: linear-gradient(135deg, #0071e3, #63a4ff);
  color: #fff;
  font-size: 24px;
  font-weight: 600;
}

.profile-main {
  flex: 1;
}

.profile-main h2 {
  margin: 0;
  font-size: 20px;
}

.profile-main p {
  margin: 2px 0 0;
}

.menu {
  padding: 0 16px;
  margin-top: 16px;
}

.menu-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 15px 0;
  border-bottom: 0.5px solid var(--line);
  font-size: 15px;
}

.menu-item:last-child {
  border-bottom: none;
}

.arrow {
  color: var(--text-tertiary);
  font-size: 18px;
}

.section-title {
  margin: 0 0 10px;
  font-size: 14px;
  font-weight: 600;
}

.dividend-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 0;
  border-bottom: 0.5px solid var(--line);
}

.dividend-row:last-child {
  border-bottom: none;
}

.dividend-row p {
  margin: 0 0 2px;
  font-size: 14px;
}

.version {
  margin-top: 26px;
  text-align: center;
  font-size: 11px;
  color: var(--text-tertiary);
}
</style>
