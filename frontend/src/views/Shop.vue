<template>
  <div class="page shop-page">
    <div class="nav-bar">
      <button class="nav-action" @click="goOrders">订单</button>
      <span class="nav-title">{{ cabinet?.name || '扫码购' }}</span>
      <button class="nav-action" @click="goProfile">{{ auth.user?.nickname || '登录' }}</button>
    </div>

    <div class="cabinet-hero">
      <div class="hero-row">
        <div>
          <p class="muted">{{ cabinet?.dormName }} · {{ cabinet?.location }}</p>
          <h2 class="hero-title small">扫码即取</h2>
          <p class="hero-sub tight">选好商品，模拟微信支付后凭出货码取货</p>
        </div>
        <div class="hero-badge">🧊</div>
      </div>
      <div class="scan-strip">
        <span class="chip blue">柜机 {{ cabinet?.cabinetNo }}</span>
        <span class="chip green">实时库存</span>
        <span class="chip">自助购买</span>
      </div>
    </div>

    <div class="category-row">
      <button
        v-for="c in categories"
        :key="c"
        class="cat-chip"
        :class="{ active: category === c }"
        @click="category = c"
      >
        {{ c }}
      </button>
    </div>

    <div v-if="loading" class="skeleton-grid">
      <div v-for="i in 4" :key="i" class="skeleton-card"></div>
    </div>

    <div v-else class="product-grid">
      <div v-for="p in visibleProducts" :key="p.id" class="product-card">
        <div class="thumb">
          <img :src="p.imageUrl" :alt="p.name" />
          <span v-if="p.stock <= p.stockThreshold" class="stock-pill low">仅剩 {{ p.stock }}</span>
          <span v-else class="stock-pill">库存 {{ p.stock }}</span>
        </div>
        <div class="p-body">
          <p class="p-name">{{ p.name }}</p>
          <p class="p-desc">{{ p.description }}</p>
          <div class="p-foot">
            <span class="price">{{ Number(p.price).toFixed(2) }}</span>
            <div v-if="qtyOf(p.id) === 0" class="add-btn" @click="add(p)">+</div>
            <van-stepper
              v-else
              :model-value="qtyOf(p.id)"
              :max="Math.min(p.stock, 20)"
              min="0"
              theme="round"
              button-size="22"
              @change="(v) => setQty(p, v)"
            />
          </div>
        </div>
      </div>
    </div>

    <transition name="fade-slide">
      <div v-if="cart.count" class="cart-bar glass">
        <div class="cart-info">
          <span class="cart-count">{{ cart.count }} 件</span>
          <span class="price">{{ cart.total.toFixed(2) }}</span>
        </div>
        <button class="pill-btn checkout" @click="openCheckout">去结算</button>
      </div>
    </transition>

    <van-popup v-model:show="showCheckout" position="bottom" round :style="{ padding: '20px 18px 26px' }">
      <div class="sheet-head">
        <h3>确认订单</h3>
        <span class="muted">{{ cabinet?.dormName }}</span>
      </div>
      <div class="sheet-list">
        <div v-for="i in cart.items" :key="i.productId" class="sheet-item">
          <img :src="i.imageUrl" />
          <div class="sheet-item-main">
            <p>{{ i.name }}</p>
            <span class="muted">x{{ i.quantity }}</span>
          </div>
          <span class="price">{{ (Number(i.price) * i.quantity).toFixed(2) }}</span>
        </div>
      </div>
      <div class="sheet-total">
        <span>合计</span>
        <span class="price big">{{ cart.total.toFixed(2) }}</span>
      </div>
      <p class="muted mock-note">金额由后端按商品价格重新计算，前端不参与定价</p>
      <button class="pill-btn" :disabled="submitting" @click="submitOrder">
        {{ submitting ? '提交中…' : '提交订单并支付' }}
      </button>
    </van-popup>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import http from '../api'
import { auth, cart } from '../store'

const route = useRoute()
const router = useRouter()
const cabinet = ref(null)
const products = ref([])
const loading = ref(true)
const category = ref('全部')
const showCheckout = ref(false)
const submitting = ref(false)

const categories = computed(() => {
  const set = new Set(products.value.map((p) => p.category))
  return ['全部', ...Array.from(set)]
})

const visibleProducts = computed(() =>
  category.value === '全部' ? products.value : products.value.filter((p) => p.category === category.value)
)

onMounted(load)

async function load() {
  loading.value = true
  try {
    const data = await http.get(`/public/cabinet/${route.params.token}`)
    cabinet.value = data.cabinet
    products.value = data.products
  } catch (e) {
    /* toast */
  } finally {
    loading.value = false
  }
}

function ensureLogin() {
  if (!auth.token) {
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return false
  }
  return true
}

function add(p) {
  if (!ensureLogin()) return
  if (p.stock <= 0) {
    showToast('该商品已售罄')
    return
  }
  cart.add(p, 1)
}

function setQty(p, value) {
  if (!ensureLogin()) return
  cart.setQty(p.id, Number(value))
}

function qtyOf(id) {
  return cart.qtyOf(id)
}

function openCheckout() {
  if (!ensureLogin()) return
  showCheckout.value = true
}

async function submitOrder() {
  if (!ensureLogin()) return
  submitting.value = true
  try {
    const order = await http.post('/orders', {
      cabinetToken: route.params.token,
      items: cart.items.map((i) => ({ productId: i.productId, quantity: i.quantity }))
    })
    cart.clear()
    showCheckout.value = false
    router.push({ name: 'pay', params: { orderNo: order.orderNo } })
  } catch (e) {
    /* toast */
  } finally {
    submitting.value = false
  }
}

function goOrders() {
  if (!ensureLogin()) return
  router.push('/orders')
}

function goProfile() {
  router.push(auth.token ? '/profile' : '/login')
}
</script>

<style scoped>
.shop-page {
  padding-bottom: 120px;
}

.cabinet-hero {
  margin: 18px 0 8px;
  padding: 20px;
  border-radius: var(--radius-xl);
  background: linear-gradient(135deg, #ffffff 0%, #f0f4fb 100%);
  box-shadow: var(--shadow-card);
}

.hero-row {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.hero-title.small {
  margin: 4px 0 2px;
  font-size: 26px;
}

.hero-sub.tight {
  margin: 0;
  font-size: 13px;
}

.hero-badge {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  font-size: 26px;
  border-radius: 16px;
  background: rgba(0, 113, 227, 0.08);
}

.scan-strip {
  display: flex;
  gap: 8px;
  margin-top: 14px;
}

.category-row {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding: 10px 0 14px;
  scrollbar-width: none;
}

.category-row::-webkit-scrollbar {
  display: none;
}

.cat-chip {
  flex: none;
  padding: 8px 16px;
  border: none;
  border-radius: 999px;
  background: #fff;
  color: var(--text-secondary);
  font-size: 13px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  transition: all 0.2s var(--ease);
}

.cat-chip.active {
  background: var(--text);
  color: #fff;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.product-card {
  background: var(--surface);
  border-radius: var(--radius-lg);
  overflow: hidden;
  box-shadow: var(--shadow-card);
  transition: transform 0.22s var(--ease);
}

.product-card:active {
  transform: scale(0.985);
}

.thumb {
  position: relative;
  height: 108px;
  display: grid;
  place-items: center;
  background: linear-gradient(160deg, #fbfbfd, #f2f4f8);
}

.thumb img {
  width: 72%;
  height: 76%;
  object-fit: contain;
}

.stock-pill {
  position: absolute;
  top: 10px;
  right: 10px;
  padding: 3px 8px;
  font-size: 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.9);
  color: var(--text-secondary);
  backdrop-filter: blur(8px);
}

.stock-pill.low {
  color: #c9271f;
  background: rgba(255, 59, 48, 0.12);
}

.p-body {
  padding: 12px 14px 14px;
}

.p-name {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: -0.1px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.p-desc {
  margin: 3px 0 10px;
  font-size: 11px;
  color: var(--text-tertiary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.p-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.p-foot .price {
  font-size: 17px;
  color: var(--text);
}

.add-btn {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--blue);
  color: #fff;
  font-size: 19px;
  line-height: 1;
  box-shadow: 0 6px 14px rgba(0, 113, 227, 0.35);
  transition: transform 0.18s var(--ease);
}

.add-btn:active {
  transform: scale(0.9);
}

.skeleton-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px;
}

.skeleton-card {
  height: 196px;
  border-radius: var(--radius-lg);
  background: linear-gradient(100deg, #f0f0f2 30%, #f8f8fa 50%, #f0f0f2 70%);
  background-size: 200% 100%;
  animation: shimmer 1.2s infinite;
}

@keyframes shimmer {
  to {
    background-position: -200% 0;
  }
}

.cart-bar {
  position: fixed;
  left: 14px;
  right: 14px;
  bottom: calc(14px + env(safe-area-inset-bottom));
  z-index: 30;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 10px 10px 20px;
  border-radius: 999px;
}

.cart-info {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.cart-count {
  font-size: 11px;
  color: var(--text-secondary);
}

.cart-info .price {
  font-size: 20px;
}

.checkout {
  width: auto;
  padding: 0 26px;
  height: 46px;
  border-radius: 23px;
}

.sheet-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 12px;
}

.sheet-head h3 {
  margin: 0;
  font-size: 20px;
  letter-spacing: -0.3px;
}

.sheet-list {
  max-height: 38vh;
  overflow: auto;
}

.sheet-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 0.5px solid var(--line);
}

.sheet-item img {
  width: 42px;
  height: 42px;
  object-fit: contain;
  border-radius: 10px;
  background: #f6f7f9;
}

.sheet-item-main {
  flex: 1;
}

.sheet-item-main p {
  margin: 0;
  font-size: 14px;
}

.sheet-total {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 0 6px;
  font-size: 15px;
}

.price.big {
  font-size: 26px;
}

.mock-note {
  margin: 0 0 14px;
  font-size: 11px;
  text-align: center;
}
</style>
