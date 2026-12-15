<template>
  <div class="page">
    <div class="grid-2" style="margin-top: 0">
      <div class="section-card">
        <div class="section-head">
          <h3>分红规则</h3>
          <el-tag effect="light" round>{{ rule.name }}</el-tag>
        </div>
        <div class="rule-row">
          <div class="rule-item">
            <span class="muted">平台服务费率</span>
            <b>{{ (Number(rule.platformFeeRate || 0) * 100).toFixed(0) }}%</b>
          </div>
          <div class="rule-item">
            <span class="muted">结算周期</span>
            <b>按月</b>
          </div>
        </div>
        <el-form :inline="true" style="margin-top: 8px">
          <el-form-item label="服务费率">
            <el-input-number v-model="feeRate" :min="0" :max="0.5" :step="0.01" :precision="2" />
          </el-form-item>
          <el-button type="primary" @click="saveRule">保存规则</el-button>
        </el-form>

        <el-divider />

        <div class="section-head">
          <h3>生成周期结算单</h3>
        </div>
        <el-form :inline="true">
          <el-form-item label="周期">
            <el-date-picker v-model="period" type="month" value-format="YYYY-MM" placeholder="选择月份" />
          </el-form-item>
          <el-button type="primary" @click="generate">生成结算单</el-button>
        </el-form>
        <p class="muted">计算公式：销售额 − 成本 = 毛利；毛利 − 平台服务费 = 可分配金额，按成员持股比例分配。</p>
      </div>

      <div class="section-card">
        <div class="section-head">
          <h3>宿舍成员（持股比例）</h3>
        </div>
        <div v-for="m in members" :key="m.userId" class="member-row">
          <span class="avatar">{{ m.nickname.slice(0, 1) }}</span>
          <div class="member-main">
            <p>{{ m.nickname }}</p>
            <span class="muted">@{{ m.username }}</span>
          </div>
          <div class="ratio-bar"><i :style="{ width: Number(m.shareRatio) * 100 + '%' }"></i></div>
          <b class="ratio">{{ (Number(m.shareRatio) * 100).toFixed(0) }}%</b>
        </div>
      </div>
    </div>

    <div class="section-card" style="margin-top: 16px">
      <div class="section-head">
        <h3>结算单</h3>
        <span class="muted">仅 DRAFT 状态可重复生成</span>
      </div>
      <el-table :data="settlements" v-loading="loading">
        <el-table-column label="结算单号" min-width="150">
          <template #default="{ row }"><span class="mono">{{ row.settlement.settlementNo }}</span></template>
        </el-table-column>
        <el-table-column label="周期" width="100">
          <template #default="{ row }">{{ row.settlement.period }}</template>
        </el-table-column>
        <el-table-column label="销售额" width="110">
          <template #default="{ row }">¥{{ money(row.settlement.revenue) }}</template>
        </el-table-column>
        <el-table-column label="毛利" width="110">
          <template #default="{ row }">¥{{ money(row.settlement.grossProfit) }}</template>
        </el-table-column>
        <el-table-column label="平台费" width="100">
          <template #default="{ row }">¥{{ money(row.settlement.platformFee) }}</template>
        </el-table-column>
        <el-table-column label="可分配" width="110">
          <template #default="{ row }"><b>¥{{ money(row.settlement.distributable) }}</b></template>
        </el-table-column>
        <el-table-column label="人数" prop="settlement.memberCount" width="70" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.settlement.status === 'CONFIRMED' ? 'success' : 'warning'" effect="light" round>
              {{ row.settlement.status === 'CONFIRMED' ? '已确认' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="detail(row.settlement.id)">明细</el-button>
            <el-button
              v-if="row.settlement.status !== 'CONFIRMED'"
              link
              type="success"
              @click="confirm(row.settlement)"
            >确认</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="drawer" title="分红明细" width="560px">
      <div v-if="selected">
        <div class="detail-head">
          <div>
            <p class="detail-no">{{ selected.settlement.settlementNo }}</p>
            <span class="muted">{{ selected.dormName }} · {{ selected.settlement.period }}</span>
          </div>
          <div class="detail-amount">
            <span class="muted">可分配</span>
            <b>¥{{ money(selected.settlement.distributable) }}</b>
          </div>
        </div>
        <div class="formula">
          销售额 ¥{{ money(selected.settlement.revenue) }} − 成本 ¥{{ money(selected.settlement.cost) }} =
          毛利 ¥{{ money(selected.settlement.grossProfit) }}；扣除平台费 ¥{{ money(selected.settlement.platformFee) }}
        </div>
        <div v-for="i in selected.items" :key="i.id" class="item-row">
          <span class="avatar">{{ i.nickname.slice(0, 1) }}</span>
          <div class="member-main">
            <p>{{ i.nickname }}</p>
            <span class="muted">比例 {{ (Number(i.shareRatio) * 100).toFixed(0) }}% · {{ i.remark }}</span>
          </div>
          <b>¥{{ money(i.amount) }}</b>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api'

const rule = ref({})
const feeRate = ref(0.1)
const period = ref('')
const members = ref([])
const settlements = ref([])
const loading = ref(false)
const drawer = ref(false)
const selected = ref(null)

onMounted(load)

async function load() {
  loading.value = true
  rule.value = await http.get('/dividend/rule', { params: { dormId: 1 } })
  feeRate.value = Number(rule.value.platformFeeRate || 0.1)
  members.value = await http.get('/dividend/members', { params: { dormId: 1 } })
  settlements.value = await http.get('/dividend/settlements')
  loading.value = false
}

async function saveRule() {
  await http.post('/dividend/rule', {
    dormId: 1,
    name: rule.value.name,
    platformFeeRate: feeRate.value,
    remark: '管理端调整'
  })
  ElMessage.success('规则已保存')
  load()
}

async function generate() {
  if (!period.value) return ElMessage.warning('请选择结算周期')
  await http.post('/dividend/settlements', { dormId: 1, period: period.value })
  ElMessage.success('结算单已生成')
  load()
}

async function detail(id) {
  selected.value = await http.get(`/dividend/settlements/${id}`)
  drawer.value = true
}

async function confirm(settlement) {
  await http.post(`/dividend/settlements/${settlement.id}/confirm`)
  ElMessage.success('已确认结算单')
  load()
}

function money(v) {
  return Number(v || 0).toFixed(2)
}
</script>

<style scoped>
.rule-row {
  display: flex;
  gap: 14px;
}

.rule-item {
  flex: 1;
  padding: 14px;
  border-radius: 14px;
  background: #fafafc;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.rule-item b {
  font-size: 22px;
  letter-spacing: -0.5px;
}

.member-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 0.5px solid var(--line);
}

.member-row:last-child {
  border-bottom: none;
}

.avatar {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: linear-gradient(135deg, #0071e3, #63a4ff);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
}

.member-main {
  flex: 1;
}

.member-main p {
  margin: 0 0 1px;
  font-size: 13px;
  font-weight: 500;
}

.ratio {
  width: 44px;
  text-align: right;
}

.ratio-bar {
  width: 110px;
  height: 6px;
  border-radius: 3px;
  background: rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.ratio-bar i {
  display: block;
  height: 100%;
  border-radius: 3px;
  background: linear-gradient(90deg, #0071e3, #63a4ff);
}

.detail-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.detail-no {
  margin: 0 0 2px;
  font-family: 'SF Mono', Menlo, monospace;
  font-weight: 600;
}

.detail-amount {
  text-align: right;
}

.detail-amount b {
  display: block;
  font-size: 24px;
  color: var(--blue);
}

.formula {
  padding: 12px;
  border-radius: 12px;
  background: #f5f5f7;
  font-size: 12px;
  color: var(--text-secondary);
  line-height: 1.7;
  margin-bottom: 8px;
}

.item-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 0.5px solid var(--line);
}

.item-row:last-child {
  border-bottom: none;
}
</style>
