<template>
  <div class="page">
    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索商品名称" clearable style="width: 220px" @keyup.enter="load">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-select v-model="status" placeholder="全部状态" clearable style="width: 140px" @change="load">
        <el-option label="上架中" :value="1" />
        <el-option label="已下架" :value="0" />
      </el-select>
      <el-button type="primary" @click="openCreate">＋ 上架商品</el-button>
    </div>

    <div class="section-card">
      <el-table :data="rows" v-loading="loading" stripe>
        <el-table-column label="商品" min-width="220">
          <template #default="{ row }">
            <div class="goods">
              <img :src="row.imageUrl" />
              <div>
                <p class="g-name">{{ row.name }}</p>
                <span class="muted">{{ row.category }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="售价" width="100">
          <template #default="{ row }"><span class="price">¥{{ Number(row.price).toFixed(2) }}</span></template>
        </el-table-column>
        <el-table-column label="成本" width="90">
          <template #default="{ row }">¥{{ Number(row.costPrice).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="库存" width="130">
          <template #default="{ row }">
            <span :class="{ 'low-stock': row.stock <= row.stockThreshold }">{{ row.stock }}</span>
            <span class="muted"> / 阈值 {{ row.stockThreshold }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="salesCount" label="累计销量" width="100" />
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              inline-prompt
              active-text="上架"
              inactive-text="下架"
              style="--el-switch-on-color: #0071e3; width: 58px"
              @change="(v) => toggle(row, v)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openReplenish(row)">补货</el-button>
            <el-button link type="info" @click="adjust(row)">盘点</el-button>
          </template>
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

    <el-dialog v-model="formVisible" :title="form.id ? '编辑商品' : '上架商品'" width="560px">
      <el-form :model="form" label-width="86px">
        <el-form-item label="商品名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="分类">
          <el-select v-model="form.category" style="width: 100%">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="售价（元）">
          <el-input-number v-model="form.price" :precision="2" :min="0.01" :step="0.5" style="width: 100%" />
        </el-form-item>
        <el-form-item label="成本（元）">
          <el-input-number v-model="form.costPrice" :precision="2" :min="0" :step="0.5" style="width: 100%" />
        </el-form-item>
        <el-form-item label="库存">
          <el-input-number v-model="form.stock" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="预警阈值">
          <el-input-number v-model="form.stockThreshold" :min="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="图片地址"><el-input v-model="form.imageUrl" placeholder="/images/coke.svg" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="replenishVisible" title="补货" width="420px">
      <p class="muted" style="margin-top: 0">{{ current?.name }} · 当前库存 {{ current?.stock }} 件</p>
      <el-input-number v-model="replenishQty" :min="1" :max="200" style="width: 100%" />
      <el-input v-model="replenishRemark" placeholder="备注（可选）" style="margin-top: 12px" />
      <template #footer>
        <el-button @click="replenishVisible = false">取消</el-button>
        <el-button type="primary" @click="doReplenish">确认补货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const keyword = ref('')
const status = ref(null)
const loading = ref(false)
const formVisible = ref(false)
const replenishVisible = ref(false)
const replenishQty = ref(12)
const replenishRemark = ref('')
const current = ref(null)
const categories = ['饮料', '零食', '膨化', '饼干', '泡面', '巧克力', '乳饮', '功能饮料']

const form = reactive({
  id: null,
  cabinetId: 1,
  name: '',
  category: '零食',
  price: 3,
  costPrice: 2,
  stock: 10,
  stockThreshold: 5,
  imageUrl: '/images/coke.svg',
  description: '',
  status: 1
})

onMounted(load)

async function load() {
  loading.value = true
  const data = await http.get('/products', {
    params: { page: page.value, size, keyword: keyword.value || undefined, status: status.value ?? undefined }
  })
  rows.value = data.records
  total.value = data.total
  loading.value = false
}

function onPage(p) {
  page.value = p
  load()
}

function openCreate() {
  Object.assign(form, {
    id: null,
    cabinetId: 1,
    name: '',
    category: '零食',
    price: 3,
    costPrice: 2,
    stock: 10,
    stockThreshold: 5,
    imageUrl: '/images/coke.svg',
    description: '',
    status: 1
  })
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  formVisible.value = true
}

async function save() {
  if (!form.name) return ElMessage.warning('请填写商品名称')
  if (form.id) {
    await http.put('/products', form)
  } else {
    await http.post('/products', form)
  }
  ElMessage.success('已保存')
  formVisible.value = false
  load()
}

async function toggle(row, value) {
  await http.put(`/products/${row.id}/status/${value ? 1 : 0}`)
  row.status = value ? 1 : 0
  ElMessage.success(value ? '已上架' : '已下架')
}

function openReplenish(row) {
  current.value = row
  replenishQty.value = Math.max(row.stockThreshold * 2 - row.stock, 5)
  replenishRemark.value = ''
  replenishVisible.value = true
}

async function doReplenish() {
  await http.post(`/products/${current.value.id}/replenish`, {
    quantity: replenishQty.value,
    remark: replenishRemark.value
  })
  ElMessage.success('补货成功')
  replenishVisible.value = false
  load()
}

async function adjust(row) {
  const { value } = await ElMessageBox.prompt(`将「${row.name}」库存调整为：`, '库存盘点', {
    inputValue: String(row.stock),
    inputPattern: /^\d+$/,
    inputErrorMessage: '请输入非负整数'
  })
  await http.post(`/products/${row.id}/adjust/${value}`, null, { params: { remark: '管理端盘点' } })
  ElMessage.success('盘点完成')
  load()
}
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.goods {
  display: flex;
  align-items: center;
  gap: 10px;
}

.goods img {
  width: 38px;
  height: 38px;
  object-fit: contain;
  border-radius: 10px;
  background: #f6f7f9;
}

.g-name {
  margin: 0 0 2px;
  font-weight: 500;
}

.low-stock {
  color: var(--red);
  font-weight: 700;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
