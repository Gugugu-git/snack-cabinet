<template>
  <div class="layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-logo">🍿</div>
        <div>
          <p class="brand-name">宿舍零食柜</p>
          <p class="brand-sub">Console</p>
        </div>
      </div>

      <nav class="nav">
        <router-link v-for="m in menus" :key="m.path" :to="m.path" class="nav-item" active-class="active">
          <el-icon><component :is="m.icon" /></el-icon>
          <span>{{ m.text }}</span>
        </router-link>
      </nav>

      <div class="sidebar-foot">
        <div class="ws-state" :class="{ online: wsOnline }">
          <span class="dot"></span>
          {{ wsOnline ? '实时提醒已连接' : '实时提醒离线' }}
        </div>
        <p class="version">v1.0.0 · Mock 支付</p>
      </div>
    </aside>

    <div class="main">
      <header class="topbar glass">
        <div>
          <h1>{{ route.meta.title }}</h1>
          <p class="topbar-sub">{{ today }}</p>
        </div>
        <div class="topbar-actions">
          <el-popover placement="bottom-end" :width="360" trigger="click" @show="loadNotices">
            <template #reference>
              <button class="icon-btn">
                <el-icon><Bell /></el-icon>
                <span v-if="unread" class="badge">{{ unread > 99 ? '99+' : unread }}</span>
              </button>
            </template>
            <div class="notice-panel">
              <div class="notice-head">
                <b>站内通知</b>
                <el-button link type="primary" size="small" @click="readAll">全部已读</el-button>
              </div>
              <div v-if="!notices.length" class="muted" style="padding: 12px 0">暂无通知</div>
              <div v-for="n in notices" :key="n.id" class="notice-item" :class="{ unread: !n.readFlag }">
                <div class="notice-title">
                  <span>{{ n.title }}</span>
                  <span class="muted">{{ formatTime(n.createdAt) }}</span>
                </div>
                <p class="notice-content">{{ n.content }}</p>
              </div>
            </div>
          </el-popover>

          <el-dropdown trigger="click" @command="onCommand">
            <div class="user">
              <span class="avatar">{{ (auth.user?.nickname || 'A').slice(0, 1) }}</span>
              <span class="uname">{{ auth.user?.nickname }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item disabled>{{ auth.user?.username }} · 管理员</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="content">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElNotification } from 'element-plus'
import http from '../api'
import { auth, formatTime } from '../store'

const route = useRoute()
const router = useRouter()
const wsOnline = ref(false)
const unread = ref(0)
const notices = ref([])
let socket = null
let retryTimer = null

const menus = [
  { path: '/dashboard', text: '经营看板', icon: 'DataLine' },
  { path: '/products', text: '商品管理', icon: 'Goods' },
  { path: '/cabinets', text: '柜机与二维码', icon: 'Grid' },
  { path: '/orders', text: '订单管理', icon: 'Tickets' },
  { path: '/stock', text: '库存与流水', icon: 'Box' },
  { path: '/dividend', text: '分红结算', icon: 'Wallet' },
  { path: '/ai', text: 'AI 补货建议', icon: 'MagicStick' }
]

const today = new Date().toLocaleDateString('zh-CN', {
  year: 'numeric',
  month: 'long',
  day: 'numeric',
  weekday: 'long'
})

onMounted(() => {
  connect()
  loadUnread()
})

onBeforeUnmount(() => {
  clearTimeout(retryTimer)
  socket?.close()
})

function connect() {
  const protocol = location.protocol === 'https:' ? 'wss' : 'ws'
  socket = new WebSocket(`${protocol}://${location.host}/ws/alerts?token=${auth.token}`)
  socket.onopen = () => (wsOnline.value = true)
  socket.onclose = () => {
    wsOnline.value = false
    retryTimer = setTimeout(connect, 5000)
  }
  socket.onmessage = (event) => {
    try {
      const data = JSON.parse(event.data)
      if (data.type === 'ALERT') {
        ElNotification({
          title: data.title,
          message: data.content,
          type: 'warning',
          duration: 6000
        })
        loadUnread()
        window.dispatchEvent(new CustomEvent('snack-alert', { detail: data }))
      }
    } catch (e) {
      /* ignore */
    }
  }
}

async function loadUnread() {
  const data = await http.get('/notices/unread-count')
  unread.value = data.count
}

async function loadNotices() {
  notices.value = await http.get('/notices', { params: { limit: 20 } })
}

async function readAll() {
  await http.post('/notices/read-all')
  unread.value = 0
  loadNotices()
}

function onCommand(cmd) {
  if (cmd === 'logout') {
    auth.clear()
    router.replace('/login')
  }
}
</script>

<style scoped>
.layout {
  display: flex;
  min-height: 100vh;
  background: var(--bg);
}

.sidebar {
  position: fixed;
  top: 0;
  bottom: 0;
  left: 0;
  width: 232px;
  display: flex;
  flex-direction: column;
  padding: 22px 16px;
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: saturate(180%) blur(24px);
  -webkit-backdrop-filter: saturate(180%) blur(24px);
  border-right: 0.5px solid rgba(0, 0, 0, 0.06);
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 4px 8px 22px;
}

.brand-logo {
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: #fff;
  box-shadow: 0 6px 16px rgba(0, 0, 0, 0.08);
  font-size: 20px;
}

.brand-name {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.2px;
}

.brand-sub {
  margin: 0;
  font-size: 11px;
  color: var(--text-tertiary);
}

.nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 11px;
  color: var(--text-secondary);
  text-decoration: none;
  font-size: 14px;
  transition: all 0.2s var(--ease);
}

.nav-item:hover {
  background: rgba(0, 0, 0, 0.035);
  color: var(--text);
}

.nav-item.active {
  background: var(--blue-soft);
  color: var(--blue);
  font-weight: 600;
}

.sidebar-foot {
  margin-top: auto;
  padding: 10px 8px 0;
}

.ws-state {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11px;
  color: var(--text-tertiary);
}

.ws-state .dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c7c7cc;
}

.ws-state.online {
  color: #248a3d;
}

.ws-state.online .dot {
  background: var(--green);
  animation: pulse-ring 2s infinite;
}

.version {
  margin: 8px 0 0;
  font-size: 10px;
  color: var(--text-tertiary);
}

.main {
  flex: 1;
  margin-left: 232px;
  min-width: 0;
}

.topbar {
  position: sticky;
  top: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 70px;
  padding: 0 30px;
  border-radius: 0;
  border-bottom: 0.5px solid rgba(0, 0, 0, 0.06);
}

.topbar h1 {
  margin: 0;
  font-size: 19px;
  font-weight: 650;
  letter-spacing: -0.3px;
}

.topbar-sub {
  margin: 2px 0 0;
  font-size: 11px;
  color: var(--text-tertiary);
}

.topbar-actions {
  display: flex;
  align-items: center;
  gap: 14px;
}

.icon-btn {
  position: relative;
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  border: none;
  border-radius: 11px;
  background: #fff;
  color: var(--text-secondary);
  cursor: pointer;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.05);
}

.badge {
  position: absolute;
  top: -4px;
  right: -4px;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border-radius: 9px;
  background: var(--red);
  color: #fff;
  font-size: 10px;
  line-height: 17px;
  text-align: center;
}

.user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--text-secondary);
  font-size: 13px;
}

.avatar {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: linear-gradient(135deg, #0071e3, #63a4ff);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
}

.content {
  padding-bottom: 20px;
}

.notice-panel {
  max-height: 420px;
  overflow: auto;
}

.notice-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 8px;
  border-bottom: 0.5px solid var(--line);
}

.notice-item {
  padding: 10px 0;
  border-bottom: 0.5px solid var(--line);
  opacity: 0.7;
}

.notice-item.unread {
  opacity: 1;
}

.notice-title {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
  font-weight: 600;
}

.notice-content {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.5;
}
</style>
