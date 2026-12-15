<template>
  <div class="page pay-page">
    <div class="nav-bar">
      <button class="nav-action" @click="router.back()">返回</button>
      <span class="nav-title">收银台</span>
      <span style="width: 34px"></span>
    </div>

    <div v-if="detail" class="pay-body">
      <div class="amount-block">
        <p class="muted">需支付</p>
        <div class="amount"><span>¥</span>{{ Number(detail.order.totalAmount).toFixed(2) }}</div>
        <p class="muted">订单号 {{ detail.order.orderNo }}</p>
        <p class="countdown">支付剩余 {{ countdownText }}</p>
      </div>

      <div class="card order-brief">
        <div v-for="i in detail.items" :key="i.id" class="brief-item">
          <img :src="i.productImage" />
          <div class="brief-main">
            <p>{{ i.productName }}</p>
            <span class="muted">x{{ i.quantity }}</span>
          </div>
          <span>¥{{ Number(i.amount).toFixed(2) }}</span>
        </div>
      </div>

      <div class="card pay-method">
        <div class="method-row">
          <span class="wx-icon">💚</span>
          <div class="method-main">
            <p>微信支付（模拟）</p>
            <span class="muted">课程演示网关 · 不产生真实交易</span>
          </div>
          <span class="check">✓</span>
        </div>
      </div>

      <button class="pill-btn pay-btn" :disabled="paying" @click="startPay">
        {{ paying ? '处理中…' : '立即支付' }}
      </button>
      <p class="muted tip">支付将走「统一下单 → 回调验签 → 扣减库存 → 生成出货码」完整链路</p>
    </div>

    <van-popup v-model:show="showCashier" position="bottom" round :style="{ padding: '24px 20px 28px' }">
      <div class="cashier">
        <div class="cashier-icon">🔒</div>
        <h3>微信支付 · 模拟收银台</h3>
        <p class="muted">以下参数由后端统一签名，契约对齐微信支付 APIv3</p>
        <div class="param-list">
          <div><span>商户号</span><b>{{ prepayInfo?.appId ? '1900000001' : '-' }}</b></div>
          <div><span>prepay_id</span><b class="mono">{{ prepayInfo?.package }}</b></div>
          <div><span>签名类型</span><b>{{ prepayInfo?.signType }}</b></div>
          <div><span>支付金额</span><b>¥{{ (Number(prepayInfo?.amountFen || 0) / 100).toFixed(2) }}</b></div>
        </div>
        <button class="pill-btn" :disabled="paying" @click="confirmPay">确认支付 {{ amountText }}</button>
        <button class="pill-btn ghost cancel" @click="showCashier = false">取消</button>
      </div>
    </van-popup>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import http from '../api'

const route = useRoute()
const router = useRouter()
const detail = ref(null)
const prepayInfo = ref(null)
const showCashier = ref(false)
const paying = ref(false)
const remainSeconds = ref(0)
let timer = null

const amountText = computed(() => `¥${Number(detail.value?.order.totalAmount || 0).toFixed(2)}`)
const countdownText = computed(() => {
  const s = Math.max(remainSeconds.value, 0)
  return `${String(Math.floor(s / 60)).padStart(2, '0')}:${String(s % 60).padStart(2, '0')}`
})

onMounted(async () => {
  try {
    detail.value = await http.get(`/orders/${route.params.orderNo}`)
    if (detail.value.order.status === 'PAID' || detail.value.order.status === 'COMPLETED') {
      router.replace({ name: 'result', params: { orderNo: route.params.orderNo } })
      return
    }
    const expire = new Date(String(detail.value.order.expireAt).replace(' ', 'T')).getTime()
    remainSeconds.value = Math.max(Math.floor((expire - Date.now()) / 1000), 0)
    timer = setInterval(() => {
      remainSeconds.value -= 1
      if (remainSeconds.value <= 0) clearInterval(timer)
    }, 1000)
  } catch (e) {
    /* toast */
  }
})

onBeforeUnmount(() => timer && clearInterval(timer))

async function startPay() {
  paying.value = true
  try {
    prepayInfo.value = await http.post('/pay/prepay', { orderNo: route.params.orderNo })
    showCashier.value = true
  } catch (e) {
    /* toast */
  } finally {
    paying.value = false
  }
}

async function confirmPay() {
  paying.value = true
  try {
    await http.post(`/pay/mock/${prepayInfo.value.paymentNo}`)
    showCashier.value = false
    router.replace({ name: 'result', params: { orderNo: route.params.orderNo } })
  } catch (e) {
    showToast('支付失败，请重试')
  } finally {
    paying.value = false
  }
}
</script>

<style scoped>
.pay-body {
  padding-top: 12px;
}

.amount-block {
  text-align: center;
  padding: 26px 0 20px;
}

.amount {
  font-size: 46px;
  font-weight: 700;
  letter-spacing: -1.5px;
}

.amount span {
  font-size: 24px;
  margin-right: 2px;
}

.countdown {
  margin: 8px 0 0;
  font-size: 12px;
  color: var(--orange);
}

.order-brief {
  padding: 6px 16px;
}

.brief-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 0.5px solid var(--line);
}

.brief-item:last-child {
  border-bottom: none;
}

.brief-item img {
  width: 40px;
  height: 40px;
  object-fit: contain;
  border-radius: 10px;
  background: #f6f7f9;
}

.brief-main {
  flex: 1;
}

.brief-main p {
  margin: 0;
  font-size: 14px;
  font-weight: 500;
}

.pay-method {
  padding: 8px 16px;
}

.method-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
}

.wx-icon {
  width: 40px;
  height: 40px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  background: rgba(52, 199, 89, 0.12);
  font-size: 20px;
}

.method-main {
  flex: 1;
}

.method-main p {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
}

.check {
  color: var(--blue);
  font-weight: 700;
}

.pay-btn {
  margin-top: 24px;
}

.tip {
  text-align: center;
  margin-top: 12px;
  font-size: 11px;
}

.cashier {
  text-align: center;
}

.cashier-icon {
  width: 54px;
  height: 54px;
  margin: 0 auto 10px;
  display: grid;
  place-items: center;
  font-size: 26px;
  border-radius: 16px;
  background: rgba(0, 113, 227, 0.08);
}

.cashier h3 {
  margin: 0 0 4px;
  font-size: 19px;
}

.param-list {
  margin: 16px 0;
  padding: 4px 14px;
  border-radius: 14px;
  background: #f5f5f7;
  text-align: left;
}

.param-list div {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 9px 0;
  font-size: 12px;
  border-bottom: 0.5px solid rgba(0, 0, 0, 0.05);
}

.param-list div:last-child {
  border-bottom: none;
}

.param-list span {
  color: var(--text-secondary);
}

.mono {
  font-family: 'SF Mono', Menlo, monospace;
  font-size: 11px;
  max-width: 60%;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cancel {
  margin-top: 10px;
}
</style>
