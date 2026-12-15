<template>
  <div class="page">
    <div class="stat-grid">
      <div class="stat-card">
        <p class="stat-label">今日销售额</p>
        <p class="stat-value"><small>¥</small>{{ money(data.todayAmount) }}</p>
        <span class="stat-foot">{{ data.todayOrders }} 笔订单</span>
      </div>
      <div class="stat-card">
        <p class="stat-label">本月销售额</p>
        <p class="stat-value"><small>¥</small>{{ money(data.monthAmount) }}</p>
        <span class="stat-foot">{{ data.monthOrders }} 笔 · 客单价 ¥{{ money(data.avgOrderAmount) }}</span>
      </div>
      <div class="stat-card">
        <p class="stat-label">待取货订单</p>
        <p class="stat-value">{{ data.pendingPickup || 0 }}<small>笔</small></p>
        <span class="stat-foot">凭出货码到柜机取货</span>
      </div>
      <div class="stat-card">
        <p class="stat-label">低库存商品</p>
        <p class="stat-value" :style="{ color: data.lowStockCount ? 'var(--red)' : 'var(--text)' }">
          {{ data.lowStockCount || 0 }}<small>个</small>
        </p>
        <span class="stat-foot">低于阈值自动告警</span>
      </div>
    </div>

    <div class="grid-2">
      <div class="section-card">
        <div class="section-head">
          <h3>近 14 天销售趋势</h3>
          <span class="chip blue">销售额 / 订单数</span>
        </div>
        <div ref="trendRef" class="chart-lg"></div>
      </div>

      <div class="section-card">
        <div class="section-head">
          <h3>订单状态分布</h3>
        </div>
        <div ref="pieRef" class="chart-lg"></div>
      </div>
    </div>

    <div class="grid-2">
      <div class="section-card">
        <div class="section-head">
          <h3>Top 商品（近 7 天）</h3>
          <router-link to="/products" class="link">管理商品</router-link>
        </div>
        <div v-for="(p, idx) in data.topProducts" :key="p.productId" class="top-row">
          <span class="rank" :class="{ hot: idx < 3 }">{{ idx + 1 }}</span>
          <div class="top-main">
            <p>{{ p.name }}</p>
            <div class="bar"><i :style="{ width: barWidth(p.quantity) }"></i></div>
          </div>
          <div class="top-num">
            <b>{{ p.quantity }}</b>
            <span class="muted">件</span>
          </div>
          <span class="price">¥{{ money(p.amount) }}</span>
        </div>
      </div>

      <div class="section-card">
        <div class="section-head">
          <h3>低库存预警</h3>
          <router-link to="/stock" class="link">查看流水</router-link>
        </div>
        <div v-if="!lowStock.length" class="empty-tip">库存充足，暂无预警</div>
        <div v-for="p in lowStock" :key="p.id" class="low-row">
          <img :src="p.imageUrl" />
          <div class="low-main">
            <p>{{ p.name }}</p>
            <span class="muted">阈值 {{ p.stockThreshold }} 件</span>
          </div>
          <span class="chip red">剩 {{ p.stock }}</span>
          <el-button size="small" link type="primary" @click="replenish(p)">补货</el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, onBeforeUnmount, ref } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import http from '../api'

const data = ref({})
const lowStock = ref([])
const trendRef = ref(null)
const pieRef = ref(null)
let trendChart = null
let pieChart = null
let timer = null

onMounted(async () => {
  await load()
  timer = setInterval(load, 30000)
  window.addEventListener('resize', resize)
  window.addEventListener('snack-alert', load)
})

onBeforeUnmount(() => {
  clearInterval(timer)
  window.removeEventListener('resize', resize)
  window.removeEventListener('snack-alert', load)
  trendChart?.dispose()
  pieChart?.dispose()
})

function resize() {
  trendChart?.resize()
  pieChart?.resize()
}

async function load() {
  data.value = await http.get('/stats/dashboard')
  lowStock.value = await http.get('/products/low-stock')
  renderTrend()
  renderPie()
}

function money(v) {
  return Number(v || 0).toFixed(2)
}

function barWidth(qty) {
  const max = Math.max(...(data.value.topProducts || []).map((p) => Number(p.quantity)), 1)
  return `${Math.max((Number(qty) / max) * 100, 6)}%`
}

function renderTrend() {
  if (!trendRef.value) return
  trendChart = trendChart || echarts.init(trendRef.value)
  const trend = data.value.trend || []
  trendChart.setOption({
    grid: { left: 8, right: 12, top: 24, bottom: 4, containLabel: true },
    tooltip: { trigger: 'axis', borderRadius: 10 },
    legend: { right: 0, top: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#86868b' } },
    xAxis: {
      type: 'category',
      data: trend.map((t) => String(t.date).slice(5)),
      axisLine: { lineStyle: { color: 'rgba(0,0,0,0.08)' } },
      axisLabel: { color: '#86868b', fontSize: 10 }
    },
    yAxis: [
      {
        type: 'value',
        splitLine: { lineStyle: { color: 'rgba(0,0,0,0.05)' } },
        axisLabel: { color: '#86868b', fontSize: 10 }
      }
    ],
    series: [
      {
        name: '销售额',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 5,
        data: trend.map((t) => Number(t.amount)),
        lineStyle: { width: 2.5, color: '#0071e3' },
        itemStyle: { color: '#0071e3' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(0,113,227,0.22)' },
            { offset: 1, color: 'rgba(0,113,227,0.02)' }
          ])
        }
      },
      {
        name: '订单数',
        type: 'bar',
        barWidth: 8,
        data: trend.map((t) => Number(t.orders)),
        itemStyle: { color: 'rgba(0,113,227,0.16)', borderRadius: 4 }
      }
    ]
  })
}

function renderPie() {
  if (!pieRef.value) return
  pieChart = pieChart || echarts.init(pieRef.value)
  const dist = (data.value.statusDistribution || []).filter((d) => Number(d.count) > 0)
  pieChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} 笔' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11, color: '#86868b' } },
    color: ['#ff9500', '#0071e3', '#34c759', '#c7c7cc', '#aeaeb2', '#ff3b30'],
    series: [
      {
        type: 'pie',
        radius: ['52%', '72%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
        label: { show: false },
        data: dist.map((d) => ({ name: d.label, value: Number(d.count) }))
      }
    ]
  })
}

async function replenish(p) {
  await http.post(`/products/${p.id}/replenish`, {
    quantity: Math.max(p.stockThreshold * 2 - p.stock, 5),
    remark: '看板快捷补货'
  })
  ElMessage.success('补货成功')
  load()
}
</script>

<style scoped>
.chart-lg {
  height: 280px;
}

.top-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 9px 0;
  border-bottom: 0.5px solid var(--line);
}

.top-row:last-child {
  border-bottom: none;
}

.rank {
  width: 20px;
  height: 20px;
  display: grid;
  place-items: center;
  border-radius: 6px;
  background: rgba(0, 0, 0, 0.04);
  color: var(--text-tertiary);
  font-size: 11px;
  font-weight: 600;
}

.rank.hot {
  background: var(--blue-soft);
  color: var(--blue);
}

.top-main {
  flex: 1;
  min-width: 0;
}

.top-main p {
  margin: 0 0 5px;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.bar {
  height: 5px;
  border-radius: 3px;
  background: rgba(0, 0, 0, 0.04);
  overflow: hidden;
}

.bar i {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #0071e3, #63a4ff);
}

.top-num {
  width: 46px;
  text-align: right;
  font-size: 12px;
}

.low-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 0.5px solid var(--line);
}

.low-row:last-child {
  border-bottom: none;
}

.low-row img {
  width: 38px;
  height: 38px;
  object-fit: contain;
  border-radius: 10px;
  background: #f6f7f9;
}

.low-main {
  flex: 1;
}

.low-main p {
  margin: 0 0 2px;
  font-size: 13px;
  font-weight: 500;
}

.empty-tip {
  padding: 30px 0;
  text-align: center;
  color: var(--text-tertiary);
  font-size: 13px;
}

.link {
  font-size: 12px;
  color: var(--blue);
  text-decoration: none;
}
</style>
