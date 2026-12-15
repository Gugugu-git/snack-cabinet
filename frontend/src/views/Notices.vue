<template>
  <div class="page">
    <div class="nav-bar">
      <button class="nav-action" @click="router.back()">返回</button>
      <span class="nav-title">通知</span>
      <button class="nav-action" @click="readAll">全部已读</button>
    </div>

    <div v-if="!list.length" class="empty">
      <div class="empty-icon">🔔</div>
      <p class="muted">暂无通知</p>
    </div>

    <div class="notice-list">
      <div v-for="n in list" :key="n.id" class="notice" :class="{ unread: !n.readFlag }" @click="read(n)">
        <div class="notice-head">
          <span class="chip" :class="typeClass(n.type)">{{ typeText(n.type) }}</span>
          <span class="muted">{{ formatTime(n.createdAt) }}</span>
        </div>
        <p class="notice-title">{{ n.title }}</p>
        <p class="notice-content">{{ n.content }}</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import http from '../api'
import { formatTime } from '../store'

const router = useRouter()
const list = ref([])

onMounted(load)

async function load() {
  list.value = await http.get('/notices', { params: { limit: 50 } })
}

function typeText(t) {
  return { LOW_STOCK: '库存提醒', ORDER: '订单', PAYMENT: '支付', SYSTEM: '系统' }[t] || t
}

function typeClass(t) {
  return { LOW_STOCK: 'orange', ORDER: 'blue', PAYMENT: 'green' }[t] || ''
}

async function read(n) {
  if (!n.readFlag) {
    await http.post(`/notices/${n.id}/read`)
    n.readFlag = 1
  }
}

async function readAll() {
  await http.post('/notices/read-all')
  list.value.forEach((n) => (n.readFlag = 1))
}
</script>

<style scoped>
.notice-list {
  padding-top: 14px;
}

.notice {
  padding: 14px 16px;
  background: #fff;
  border-radius: var(--radius-lg);
  margin-bottom: 10px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
  opacity: 0.72;
  transition: opacity 0.2s var(--ease);
}

.notice.unread {
  opacity: 1;
  border-left: 3px solid var(--blue);
}

.notice-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.notice-title {
  margin: 8px 0 4px;
  font-size: 15px;
  font-weight: 600;
}

.notice-content {
  margin: 0;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.6;
}

.empty {
  margin-top: 24vh;
  text-align: center;
}

.empty-icon {
  font-size: 44px;
}
</style>
