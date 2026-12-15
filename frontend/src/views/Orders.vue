<template>
  <div class="page orders-page">
    <div class="nav-bar">
      <button class="nav-action" @click="router.push('/s/qrc_cab502_2026')">去逛逛</button>
      <span class="nav-title">我的订单</span>
      <button class="nav-action" @click="router.push('/notices')">通知</button>
    </div>

    <div class="tabs">
      <button v-for="t in tabs" :key="t.value" :class="{ active: tab === t.value }" @click="switchTab(t.value)">
        {{ t.text }}
      </button>
    </div>

    <div v-if="!loading && !orders.length" class="empty">
      <div class="empty-icon">🧺</div>
      <p>还没有订单</p>
      <button class="pill-btn ghost" @click="router.push('/s/qrc_cab502_2026')">去扫码购买</button>
    </div>

    <div class="order-list">
      <div v-for="o in orders" :key="o.id" class="order-card" @click="open(o)">
        <div class="row-between head">
          <span class="muted">{{ formatTime(o.createdAt) }}</span>
          <span class="chip" :class="statusOf(o.status).class">{{ statusOf(o.status).text }}</span>
        </div>
        <div class="row-between body">
          <div class="o-left">
            <p class="o-no">{{ o.orderNo }}</p>
            <p class="muted">{{ o.itemCount }} 件商品</p>
            <p v-if="o.pickupCode && (o.status === 'PAID' || o.status === 'COMPLETED')" class="pickup">
              出货码 <b>{{ o.pickupCode }}</b>
            </p>
          </div>
          <div class="o-right">
            <span class="price">{{ Number(o.totalAmount).toFixed(2) }}</span>
            <span class="arrow">›</span>
          </div>
        </div>
      </div>
    </div>

    <div v-if="hasMore && orders.length" class="load-more" @click="loadMore">加载更多</div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import http from '../api'
import { formatTime, ORDER_STATUS } from '../store'

const router = useRouter()
const tabs = [
  { text: '全部', value: '' },
  { text: '待支付', value: 'PENDING_PAYMENT' },
  { text: '待取货', value: 'PAID' },
  { text: '已完成', value: 'COMPLETED' }
]
const tab = ref('')
const orders = ref([])
const page = ref(1)
const hasMore = ref(false)
const loading = ref(true)

onMounted(load)

function statusOf(status) {
  return ORDER_STATUS[status] || { text: status, class: '' }
}

async function load(reset = true) {
  loading.value = true
  if (reset) page.value = 1
  const data = await http.get('/orders/mine', { params: { page: page.value, size: 10 } })
  let records = data.records || []
  if (tab.value) records = records.filter((o) => o.status === tab.value)
  orders.value = reset ? records : [...orders.value, ...records]
  hasMore.value = orders.value.length < data.total
  loading.value = false
}

function switchTab(v) {
  tab.value = v
  load()
}

function loadMore() {
  page.value += 1
  load(false)
}

function open(o) {
  router.push({ name: 'order-detail', params: { orderNo: o.orderNo } })
}
</script>

<style scoped>
.tabs {
  display: flex;
  gap: 8px;
  padding: 16px 0 12px;
  overflow-x: auto;
}

.tabs button {
  flex: none;
  padding: 8px 16px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: var(--text-secondary);
  font-size: 14px;
}

.tabs button.active {
  background: #fff;
  color: var(--text);
  font-weight: 600;
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.06);
}

.order-card {
  background: var(--surface);
  border-radius: var(--radius-lg);
  padding: 16px;
  margin-bottom: 12px;
  box-shadow: var(--shadow-card);
  transition: transform 0.2s var(--ease);
}

.order-card:active {
  transform: scale(0.99);
}

.head {
  padding-bottom: 10px;
  border-bottom: 0.5px solid var(--line);
}

.body {
  padding-top: 12px;
}

.o-no {
  margin: 0;
  font-size: 13px;
  font-weight: 500;
  font-family: 'SF Mono', Menlo, monospace;
}

.body .muted {
  margin: 4px 0 0;
}

.pickup {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--blue);
}

.pickup b {
  letter-spacing: 1px;
}

.o-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.o-right .price {
  font-size: 20px;
}

.arrow {
  color: var(--text-tertiary);
  font-size: 20px;
}

.empty {
  margin-top: 22vh;
  text-align: center;
  color: var(--text-secondary);
}

.empty-icon {
  font-size: 44px;
  margin-bottom: 8px;
}

.empty .pill-btn {
  margin-top: 14px;
  width: 200px;
  height: 44px;
}

.load-more {
  text-align: center;
  padding: 14px;
  color: var(--text-tertiary);
  font-size: 13px;
}
</style>
