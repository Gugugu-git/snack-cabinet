<template>
  <div class="page">
    <div class="cabinet-grid">
      <div v-for="c in cabinets" :key="c.id" class="cabinet-card">
        <div class="cabinet-head">
          <div>
            <p class="cabinet-name">{{ c.name }}</p>
            <p class="muted">{{ c.dormName }} · {{ c.location }}</p>
          </div>
          <span class="chip" :class="c.status === 1 ? 'green' : 'red'">{{ c.status === 1 ? '运行中' : '已停用' }}</span>
        </div>

        <div class="qr-wrap">
          <canvas :ref="(el) => setCanvas(c.id, el)"></canvas>
          <p class="scan-tip">扫码进入 H5 购买页</p>
        </div>

        <div class="meta-row">
          <span class="muted">编号</span>
          <span class="mono">{{ c.cabinetNo }}</span>
        </div>
        <div class="meta-row">
          <span class="muted">商品数</span>
          <span>{{ c.productCount }} 个</span>
        </div>
        <div class="meta-row">
          <span class="muted">二维码 token</span>
          <span class="mono">{{ c.qrToken }}</span>
        </div>

        <div class="scan-url">{{ scanUrl(c) }}</div>
        <div class="card-actions">
          <el-button size="small" @click="copy(c)">复制链接</el-button>
          <el-button size="small" type="primary" plain @click="reset(c)">重置二维码</el-button>
        </div>
      </div>
    </div>

    <div class="section-card" style="margin-top: 18px">
      <div class="section-head">
        <h3>新增柜机</h3>
        <span class="muted">新增后自动生成二维码 token</span>
      </div>
      <el-form :inline="true" :model="form">
        <el-form-item label="编号"><el-input v-model="form.cabinetNo" style="width: 160px" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="form.name" style="width: 180px" /></el-form-item>
        <el-form-item label="宿舍">
          <el-input-number v-model="form.dormId" :min="1" :controls="false" style="width: 90px" />
        </el-form-item>
        <el-form-item label="位置"><el-input v-model="form.location" style="width: 180px" /></el-form-item>
        <el-button type="primary" @click="create">创建柜机</el-button>
      </el-form>
      <p class="muted">提示：H5 扫码地址为 {{ h5Base }}/s/{qrToken}，演示环境直接访问该地址即可。</p>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import QRCode from 'qrcode'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'

const cabinets = ref([])
const canvases = {}
const h5Base = `${location.protocol}//${location.hostname}:5173`

const form = reactive({ cabinetNo: '', name: '', dormId: 1, location: '' })

onMounted(load)

async function load() {
  cabinets.value = await http.get('/cabinets')
  await nextTick()
  cabinets.value.forEach((c) => drawQr(c))
}

function setCanvas(id, el) {
  if (el) canvases[id] = el
}

function scanUrl(c) {
  return `${h5Base}/s/${c.qrToken}`
}

function drawQr(c) {
  const canvas = canvases[c.id]
  if (!canvas) return
  QRCode.toCanvas(canvas, scanUrl(c), {
    width: 168,
    margin: 1,
    color: { dark: '#1d1d1f', light: '#ffffff' }
  })
}

async function create() {
  if (!form.cabinetNo || !form.name) return ElMessage.warning('请填写编号与名称')
  await http.post('/cabinets', form)
  ElMessage.success('柜机已创建')
  Object.assign(form, { cabinetNo: '', name: '', dormId: 1, location: '' })
  load()
}

async function reset(c) {
  await ElMessageBox.confirm('重置后旧二维码将失效，确定继续？', '重置二维码', { type: 'warning' })
  const data = await http.post(`/cabinets/${c.id}/reset-token`)
  c.qrToken = data.qrToken
  drawQr(c)
  ElMessage.success('二维码已重置')
}

async function copy(c) {
  await navigator.clipboard.writeText(scanUrl(c))
  ElMessage.success('链接已复制')
}
</script>

<style scoped>
.cabinet-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}

.cabinet-card {
  background: #fff;
  border-radius: var(--radius-lg);
  padding: 20px 22px;
  box-shadow: var(--shadow-card);
}

.cabinet-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
}

.cabinet-name {
  margin: 0 0 2px;
  font-size: 16px;
  font-weight: 600;
}

.qr-wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px 0 8px;
}

.qr-wrap canvas {
  border-radius: 14px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
}

.scan-tip {
  margin: 10px 0 0;
  font-size: 11px;
  color: var(--text-tertiary);
}

.meta-row {
  display: flex;
  justify-content: space-between;
  padding: 7px 0;
  font-size: 12px;
  border-bottom: 0.5px solid var(--line);
}

.scan-url {
  margin: 10px 0;
  padding: 8px 10px;
  border-radius: 9px;
  background: #f5f5f7;
  font-size: 11px;
  color: var(--text-secondary);
  word-break: break-all;
}

.card-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}
</style>
