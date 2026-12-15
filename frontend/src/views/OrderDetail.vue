<template>
  <div class="page detail-page" v-if="detail">
    <div class="nav-bar">
      <button class="nav-action" @click="router.back()">返回</button>
      <span class="nav-title">订单详情</span>
      <span style="width: 34px"></span>
    </div>

    <div class="status-block">
      <span class="chip" :class="statusMeta.class">{{ statusMeta.text }}</span>
      <h2>{{ statusTitle }}</h2>
      <p class="muted">{{ statusDesc }}</p>
    </div>

    <div v-if="detail.order.pickupCode && ['PAID', 'COMPLETED'].includes(detail.order.status)" class="code-card glass">
      <p class="muted">出货码</p>
      <div class="code">{{ detail.order.pickupCode }}</div>
    </div>

    <div class="card">
      <div v-for="i in detail.items" :key="i.id" class="item">
        <img :src="i.productImage" />
        <div class="item-main">
          <p>{{ i.productName }}</p>
          <span class="muted">¥{{ Number(i.price).toFixed(2) }} × {{ i.quantity }}</span>
        </div>
        <span class="price">{{ Number(i.amount).toFixed(2) }}</span>
      </div>
      <div class="total-row">
        <span class="muted">合计</span>
        <span class="price big">{{ Number(detail.order.totalAmount).toFixed(2) }}</span>
      </div>
    </div>

    <div class="card meta">
      <div class="row-between"><span class="muted">订单号</span><span class="mono">{{ detail.order.orderNo }}</span></div>
      <div class="row-between"><span class="muted">下单时间</span><span>{{ detail.order.createdAt }}</span></div>
      <div class="row-between" v-if="detail.order.payTime"><span class="muted">支付时间</span><span>{{ detail.order.payTime }}</span></div>
      <div class="row-between"><span class="muted">柜机</span><span>{{ detail.cabinetName }}</span></div>
      <div class="row-between" v-if="detail.payment">
        <span class="muted">支付渠道</span><span>微信支付（Mock）</span>
      </div>
      <div class="row-between" v-if="detail.payment?.transactionId">
        <span class="muted">模拟交易号</span><span class="mono small">{{ detail.payment.transactionId }}</span>
      </div>
    </div>

    <div class="actions">
      <button v-if="detail.order.status === 'PENDING_PAYMENT'" class="pill-btn" @click="goPay">去支付</button>
      <button v-if="detail.order.status === 'PENDING_PAYMENT'" class="pill-btn ghost" @click="cancel">取消订单</button>
      <button v-if="detail.order.status === 'PAID'" class="pill-btn" @click="confirm">确认取货</button>
      <button v-if="detail.order.status === 'COMPLETED'" class="pill-btn ghost" @click="router.push('/s/qrc_cab502_2026')">
        再来一单
      </button>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showConfirmDialog, showSuccessToast } from 'vant'
import http from '../api'
import { ORDER_STATUS } from '../store'

const route = useRoute()
const router = useRouter()
const detail = ref(null)

const statusMeta = computed(() => ORDER_STATUS[detail.value?.order?.status] || { text: '', class: '' })

const statusTitle = computed(() => {
  const s = detail.value?.order?.status
  return {
    PENDING_PAYMENT: '等待支付',
    PAID: '等待取货',
    COMPLETED: '已完成',
    CANCELLED: '订单已取消',
    CLOSED: '订单已关闭',
    STOCK_FAILED: '库存不足，已自动退款'
  }[s] || s
})

const statusDesc = computed(() => {
  const s = detail.value?.order?.status
  return {
    PENDING_PAYMENT: '请在 15 分钟内完成支付，超时订单会自动关闭',
    PAID: '请凭出货码到柜机取货',
    COMPLETED: '取货完成，感谢使用',
    CANCELLED: '你已取消该订单',
    CLOSED: '支付超时，订单已关闭',
    STOCK_FAILED: '支付时库存已被抢完，已模拟退款'
  }[s] || ''
})

onMounted(load)

async function load() {
  detail.value = await http.get(`/orders/${route.params.orderNo}`)
}

function goPay() {
  router.push({ name: 'pay', params: { orderNo: route.params.orderNo } })
}

async function cancel() {
  await showConfirmDialog({ title: '取消订单', message: '确定取消该订单吗？' })
  await http.post(`/orders/${route.params.orderNo}/cancel`)
  showSuccessToast('已取消')
  load()
}

async function confirm() {
  await http.post(`/orders/${route.params.orderNo}/confirm`)
  showSuccessToast('取货完成')
  load()
}
</script>

<style scoped>
.status-block {
  padding: 22px 4px 10px;
}

.status-block h2 {
  margin: 10px 0 4px;
  font-size: 26px;
  letter-spacing: -0.5px;
}

.status-block .muted {
  margin: 0;
}

.code-card {
  margin-bottom: 14px;
  padding: 18px;
  text-align: center;
}

.code-card .muted {
  margin: 0;
  letter-spacing: 2px;
  font-size: 11px;
}

.code {
  font-size: 34px;
  font-weight: 700;
  letter-spacing: 6px;
  font-family: 'SF Mono', Menlo, monospace;
  margin-top: 4px;
}

.item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 0.5px solid var(--line);
}

.item img {
  width: 46px;
  height: 46px;
  object-fit: contain;
  border-radius: 12px;
  background: #f6f7f9;
}

.item-main {
  flex: 1;
}

.item-main p {
  margin: 0 0 2px;
  font-size: 14px;
  font-weight: 500;
}

.total-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 14px;
}

.price.big {
  font-size: 24px;
}

.meta {
  padding: 6px 16px;
  margin-top: 14px;
}

.meta .row-between {
  padding: 10px 0;
  font-size: 13px;
  border-bottom: 0.5px solid var(--line);
}

.meta .row-between:last-child {
  border-bottom: none;
}

.mono {
  font-family: 'SF Mono', Menlo, monospace;
  font-size: 12px;
}

.mono.small {
  font-size: 10px;
  max-width: 60%;
  overflow: hidden;
  text-overflow: ellipsis;
}

.actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 20px;
}
</style>
