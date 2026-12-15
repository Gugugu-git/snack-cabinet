<template>
  <div class="page">
    <div class="ai-banner">
      <div>
        <h2>智能补货建议</h2>
        <p>基于近 {{ days }} 天销量的移动平均与线性回归，叠加 {{ leadDays }} 天补货提前期与安全库存测算</p>
      </div>
      <div class="banner-actions">
        <el-select v-model="days" style="width: 110px" @change="load">
          <el-option :value="7" label="近 7 天" />
          <el-option :value="14" label="近 14 天" />
          <el-option :value="30" label="近 30 天" />
        </el-select>
        <el-select v-model="leadDays" style="width: 120px" @change="load">
          <el-option :value="3" label="提前 3 天" />
          <el-option :value="7" label="提前 7 天" />
          <el-option :value="14" label="提前 14 天" />
        </el-select>
      </div>
    </div>

    <div class="advice-grid" v-loading="loading">
      <div v-for="s in list" :key="s.productId" class="advice-card" :class="s.level.toLowerCase()">
        <div class="advice-head">
          <img :src="s.imageUrl" />
          <div class="advice-title">
            <p>{{ s.name }}</p>
            <span class="muted">当前库存 {{ s.stock }} 件 · 阈值 {{ s.stockThreshold }}</span>
          </div>
          <span class="chip" :class="levelMeta(s.level).cls">{{ levelMeta(s.level).text }}</span>
        </div>

        <div class="metrics">
          <div><span class="muted">7 日均销</span><b>{{ s.avg7 }}</b></div>
          <div><span class="muted">14 日均销</span><b>{{ s.avg14 }}</b></div>
          <div><span class="muted">趋势斜率</span><b>{{ s.slope > 0 ? '+' : '' }}{{ s.slope }}</b></div>
          <div><span class="muted">安全库存</span><b>{{ s.safetyStock }}</b></div>
        </div>

        <p class="reason">{{ s.reason }}</p>

        <div class="advice-foot">
          <div class="suggest">
            建议补货 <b>{{ s.suggestedQty }}</b> 件
          </div>
          <el-button type="primary" size="small" :disabled="s.suggestedQty === 0" @click="replenish(s)">
            一键补货
          </el-button>
        </div>
      </div>
    </div>

    <p class="muted footer-note">
      算法说明：预测日销 = 0.6 × 近 7 日均销 + 0.4 × 全周期日均销 + 3 × 回归斜率；建议量 =
      ⌈预测日销 × 提前期 + 1.65 × 日销标准差 × √提前期 − 当前库存⌉。
    </p>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api'

const list = ref([])
const days = ref(14)
const leadDays = ref(7)
const loading = ref(false)

onMounted(load)

async function load() {
  loading.value = true
  list.value = await http.get('/ai/replenish', { params: { days: days.value, leadDays: leadDays.value } })
  loading.value = false
}

function levelMeta(level) {
  return {
    HIGH: { text: '急需补货', cls: 'red' },
    MEDIUM: { text: '建议补货', cls: 'orange' },
    LOW: { text: '库存充足', cls: 'green' }
  }[level] || { text: level, cls: '' }
}

async function replenish(s) {
  await http.post(`/products/${s.productId}/replenish`, {
    quantity: s.suggestedQty,
    remark: 'AI 补货建议'
  })
  ElMessage.success(`已补货 ${s.suggestedQty} 件`)
  load()
}
</script>

<style scoped>
.ai-banner {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24px 26px;
  border-radius: var(--radius-lg);
  color: #fff;
  background: linear-gradient(120deg, #0a2540 0%, #0b63c5 65%, #4c9bff 100%);
  box-shadow: 0 18px 40px rgba(11, 99, 197, 0.25);
}

.ai-banner h2 {
  margin: 0 0 4px;
  font-size: 22px;
  letter-spacing: -0.4px;
}

.ai-banner p {
  margin: 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.75);
}

.banner-actions {
  display: flex;
  gap: 8px;
}

.advice-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(380px, 1fr));
  gap: 16px;
  margin-top: 16px;
}

.advice-card {
  background: #fff;
  border-radius: var(--radius-lg);
  padding: 18px 20px;
  box-shadow: var(--shadow-card);
  border-top: 3px solid var(--green);
}

.advice-card.high {
  border-top-color: var(--red);
}

.advice-card.medium {
  border-top-color: var(--orange);
}

.advice-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.advice-head img {
  width: 44px;
  height: 44px;
  object-fit: contain;
  border-radius: 12px;
  background: #f6f7f9;
}

.advice-title {
  flex: 1;
}

.advice-title p {
  margin: 0 0 2px;
  font-size: 14px;
  font-weight: 600;
}

.metrics {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
  margin: 14px 0;
  padding: 12px;
  border-radius: 12px;
  background: #fafafc;
}

.metrics div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  text-align: center;
}

.metrics b {
  font-size: 15px;
}

.reason {
  margin: 0 0 14px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-secondary);
}

.advice-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.suggest {
  font-size: 13px;
  color: var(--text-secondary);
}

.suggest b {
  font-size: 20px;
  color: var(--blue);
  margin: 0 2px;
}

.footer-note {
  margin-top: 18px;
  line-height: 1.7;
}
</style>
