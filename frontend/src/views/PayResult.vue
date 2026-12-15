<template>
  <div class="page result-page">
    <div v-if="detail" class="result-wrap">
      <div class="success-mark">✓</div>
      <h1 class="result-title">支付成功</h1>
      <p class="muted">请到 {{ detail.cabinetName }} 取货</p>

      <div class="code-card glass">
        <p class="code-label">出货码</p>
        <div class="code">{{ formattedCode }}</div>
        <p class="muted">向柜机输入出货码即可开柜</p>
      </div>

      <div class="card detail-card">
        <div class="row-between">
          <span class="muted">订单号</span>
          <span class="mono">{{ detail.order.orderNo }}</span>
        </div>
        <div class="row-between">
          <span class="muted">支付金额</span>
          <span class="price">{{ Number(detail.order.totalAmount).toFixed(2) }}</span>
        </div>
        <div class="row-between">
          <span class="muted">支付时间</span>
          <span>{{ detail.order.payTime }}</span>
        </div>
        <div class="row-between">
          <span class="muted">模拟交易号</span>
          <span class="mono small">{{ detail.payment?.transactionId || '-' }}</span>
        </div>
      </div>

      <p class="mock-hint">本系统为课程演示，支付由 Mock 网关完成，未发生真实扣款。</p>

      <div class="actions">
        <button class="pill-btn" :disabled="confirming" @click="confirmPickup">
          {{ confirming ? '处理中…' : '我已取货' }}
        </button>
        <button class="pill-btn ghost" @click="router.push('/orders')">查看订单</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast } from 'vant'
import http from '../api'
import { formatTime } from '../store'

const route = useRoute()
const router = useRouter()
const detail = ref(null)
const confirming = ref(false)

const formattedCode = computed(() => {
  const code = detail.value?.order?.pickupCode || '------'
  return code.replace(/(\d{3})(\d{3})/, '$1 $2')
})

onMounted(load)

async function load() {
  const data = await http.get(`/orders/${route.params.orderNo}`)
  data.order.payTime = formatTime(data.order.payTime)
  detail.value = data
}

async function confirmPickup() {
  confirming.value = true
  try {
    await http.post(`/orders/${route.params.orderNo}/confirm`)
    showSuccessToast('取货完成，祝你吃得开心')
    router.replace('/orders')
  } catch (e) {
    /* toast */
  } finally {
    confirming.value = false
  }
}
</script>

<style scoped>
.result-page {
  background: radial-gradient(120% 50% at 50% 0%, #ffffff 0%, #f5f5f7 60%, #eef2f8 100%);
}

.result-wrap {
  padding-top: 40px;
  text-align: center;
}

.success-mark {
  width: 72px;
  height: 72px;
  margin: 0 auto 14px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: var(--green);
  color: #fff;
  font-size: 36px;
  box-shadow: 0 16px 32px rgba(52, 199, 89, 0.35);
  animation: pop 0.5s var(--ease);
}

.result-title {
  margin: 0;
  font-size: 26px;
  letter-spacing: -0.5px;
}

.code-card {
  margin: 24px 0 14px;
  padding: 24px 20px;
}

.code-label {
  margin: 0;
  font-size: 12px;
  letter-spacing: 2px;
  color: var(--text-secondary);
}

.code {
  font-size: 40px;
  font-weight: 700;
  letter-spacing: 6px;
  font-family: 'SF Mono', Menlo, monospace;
  margin: 6px 0 4px;
}

.detail-card {
  text-align: left;
  padding: 8px 16px;
}

.detail-card .row-between {
  padding: 12px 0;
  font-size: 13px;
  border-bottom: 0.5px solid var(--line);
}

.detail-card .row-between:last-child {
  border-bottom: none;
}

.mono {
  font-family: 'SF Mono', Menlo, monospace;
  font-size: 12px;
}

.mono.small {
  font-size: 10px;
  max-width: 58%;
  overflow: hidden;
  text-overflow: ellipsis;
}

.mock-hint {
  font-size: 11px;
  color: var(--text-tertiary);
  margin: 14px 0;
}

.actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 8px;
}
</style>
