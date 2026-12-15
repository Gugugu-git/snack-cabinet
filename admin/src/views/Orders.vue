<template>
  <div class="page">
    <div class="toolbar">
      <el-input v-model="keyword" placeholder="订单号搜索" clearable style="width: 220px" @keyup.enter="load">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 160px" @change="load">
        <el-option v-for="(v, k) in ORDER_STATUS" :key="k" :label="v.text" :value="k" />
      </el-select>
    </div>

    <div class="section-card">
      <el-table :data="rows" v-loading="loading" stripe @row-click="openDetail">
        <el-table-column prop="orderNo" label="订单号" min-width="190">
          <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column label="金额" width="110">
          <template #default="{ row }"><span class="price">¥{{ Number(row.totalAmount).toFixed(2) }}</span></template>
        </el-table-column>
        <el-table-column prop="itemCount" label="件数" width="70" />
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="ORDER_STATUS[row.status]?.type || 'info'" effect="light" round>
              {{ ORDER_STATUS[row.status]?.text || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="出货码" width="100">
          <template #default="{ row }"><span class="mono">{{ row.pickupCode || '-' }}</span></template>
        </el-table-column>
        <el-table-column label="下单时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="支付时间" width="170">
          <template #default="{ row }">{{ formatTime(row.payTime) }}</template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          layout="total, prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPage"
        />
      </div>
    </div>

    <el-drawer v-model="drawer" title="订单详情" size="460px">
      <div v-if="detail">
        <div class="d-head">
          <span class="mono">{{ detail.order.orderNo }}</span>
          <el-tag :type="ORDER_STATUS[detail.order.status]?.type" effect="light" round>
            {{ ORDER_STATUS[detail.order.status]?.text }}
          </el-tag>
        </div>
        <div class="pickup" v-if="detail.order.pickupCode">
          出货码 <b>{{ detail.order.pickupCode }}</b>
        </div>
        <div class="d-item" v-for="i in detail.items" :key="i.id">
          <img :src="i.productImage" />
          <div class="d-main">
            <p>{{ i.productName }}</p>
            <span class="muted">¥{{ Number(i.price).toFixed(2) }} × {{ i.quantity }}</span>
          </div>
          <span class="price">¥{{ Number(i.amount).toFixed(2) }}</span>
        </div>
        <div class="d-total">
          <span>合计</span><b>¥{{ Number(detail.order.totalAmount).toFixed(2) }}</b>
        </div>
        <div class="d-meta">
          <div><span>柜机</span><b>{{ detail.cabinetName }}</b></div>
          <div><span>支付渠道</span><b>微信支付（Mock）</b></div>
          <div><span>模拟交易号</span><b class="mono">{{ detail.payment?.transactionId || '-' }}</b></div>
          <div><span>支付时间</span><b>{{ detail.order.payTime || '-' }}</b></div>
          <div><span>取货时间</span><b>{{ detail.order.finishTime || '-' }}</b></div>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import http from '../api'
import { formatTime, ORDER_STATUS } from '../store'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const keyword = ref('')
const status = ref('')
const loading = ref(false)
const drawer = ref(false)
const detail = ref(null)

onMounted(load)

async function load() {
  loading.value = true
  const data = await http.get('/orders/admin/page', {
    params: { page: page.value, size, keyword: keyword.value || undefined, status: status.value || undefined }
  })
  rows.value = data.records
  total.value = data.total
  loading.value = false
}

function onPage(p) {
  page.value = p
  load()
}

async function openDetail(row) {
  detail.value = await http.get(`/orders/${row.orderNo}`)
  drawer.value = true
}
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}

.d-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 12px;
  border-bottom: 0.5px solid var(--line);
}

.pickup {
  margin: 14px 0;
  padding: 14px;
  border-radius: 14px;
  background: var(--blue-soft);
  text-align: center;
  color: var(--blue);
  font-size: 13px;
}

.pickup b {
  display: block;
  font-size: 28px;
  letter-spacing: 4px;
  margin-top: 4px;
}

.d-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 0.5px solid var(--line);
}

.d-item img {
  width: 40px;
  height: 40px;
  object-fit: contain;
  border-radius: 10px;
  background: #f6f7f9;
}

.d-main {
  flex: 1;
}

.d-main p {
  margin: 0 0 2px;
  font-size: 13px;
}

.d-total {
  display: flex;
  justify-content: space-between;
  padding: 14px 0;
  font-size: 15px;
}

.d-meta div {
  display: flex;
  justify-content: space-between;
  padding: 8px 0;
  font-size: 12px;
  border-bottom: 0.5px solid var(--line);
}

.d-meta span {
  color: var(--text-secondary);
}

.d-meta b {
  font-weight: 500;
  max-width: 62%;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
