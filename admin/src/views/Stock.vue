<template>
  <div class="page">
    <div class="section-card">
      <div class="section-head">
        <h3>低库存商品</h3>
        <span class="chip red">{{ lowStock.length }} 个待补货</span>
      </div>
      <div v-if="!lowStock.length" class="empty-tip">库存充足</div>
      <div class="low-grid">
        <div v-for="p in lowStock" :key="p.id" class="low-card">
          <img :src="p.imageUrl" />
          <div class="low-main">
            <p>{{ p.name }}</p>
            <span class="muted">剩余 {{ p.stock }} / 阈值 {{ p.stockThreshold }}</span>
          </div>
          <el-button size="small" type="primary" @click="replenish(p)">补货</el-button>
        </div>
      </div>
    </div>

    <div class="section-card" style="margin-top: 16px">
      <div class="section-head">
        <h3>库存流水</h3>
        <el-radio-group v-model="filter" size="small" @change="loadFlows">
          <el-radio-button label="">全部</el-radio-button>
          <el-radio-button label="SALE">销售</el-radio-button>
          <el-radio-button label="REPLENISH">补货</el-radio-button>
          <el-radio-button label="ADJUST">盘点</el-radio-button>
        </el-radio-group>
      </div>
      <el-table :data="flows" size="small" max-height="520">
        <el-table-column label="商品" min-width="180">
          <template #default="{ row }">{{ row.product_name }}</template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="typeMeta(row.type).type" effect="plain" size="small">{{ typeMeta(row.type).text }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="变动" width="90">
          <template #default="{ row }">
            <span :class="row.change_qty > 0 ? 'up' : 'down'">{{ row.change_qty > 0 ? '+' : '' }}{{ row.change_qty }}</span>
          </template>
        </el-table-column>
        <el-table-column label="变动前" prop="before_stock" width="80" />
        <el-table-column label="变动后" prop="after_stock" width="80" />
        <el-table-column label="订单号" min-width="180">
          <template #default="{ row }"><span class="mono">{{ row.order_no || '-' }}</span></template>
        </el-table-column>
        <el-table-column prop="operator" label="操作人" width="120" />
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ formatTime(row.created_at) }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'
import { formatTime } from '../store'

const lowStock = ref([])
const flows = ref([])
const filter = ref('')

onMounted(() => {
  loadLow()
  loadFlows()
})

async function loadLow() {
  lowStock.value = await http.get('/stock/low-stock')
}

async function loadFlows() {
  const data = await http.get('/stock/flows', { params: { limit: 100 } })
  flows.value = filter.value ? data.filter((f) => f.type === filter.value) : data
}

function typeMeta(type) {
  return {
    SALE: { text: '销售', type: 'primary' },
    REPLENISH: { text: '补货', type: 'success' },
    ADJUST: { text: '盘点', type: 'warning' },
    RESTORE: { text: '回滚', type: 'info' }
  }[type] || { text: type, type: 'info' }
}

async function replenish(p) {
  const { value } = await ElMessageBox.prompt(`为「${p.name}」补货数量：`, '补货', {
    inputValue: String(Math.max(p.stockThreshold * 2 - p.stock, 5)),
    inputPattern: /^[1-9]\d*$/,
    inputErrorMessage: '请输入正整数'
  })
  await http.post(`/products/${p.id}/replenish`, { quantity: Number(value), remark: '库存页补货' })
  ElMessage.success('补货成功')
  loadLow()
  loadFlows()
}
</script>

<style scoped>
.low-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 12px;
}

.low-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 14px;
  background: #fafafc;
}

.low-card img {
  width: 42px;
  height: 42px;
  object-fit: contain;
  border-radius: 11px;
  background: #fff;
}

.low-main {
  flex: 1;
}

.low-main p {
  margin: 0 0 2px;
  font-size: 13px;
  font-weight: 500;
}

.up {
  color: #248a3d;
  font-weight: 600;
}

.down {
  color: #c9271f;
  font-weight: 600;
}

.empty-tip {
  color: var(--text-tertiary);
  font-size: 13px;
  padding: 10px 0;
}
</style>
