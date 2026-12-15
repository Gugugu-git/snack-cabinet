<template>
  <div class="login-wrap">
    <div class="login-card">
      <div class="brand-side">
        <div class="brand-logo">🍿</div>
        <h1>宿舍零食柜<br />管理控制台</h1>
        <p class="brand-desc">共享零售 · 扫码即取 · 宿舍分红</p>
        <ul class="feature-list">
          <li><span>01</span> 商品与柜机二维码管理</li>
          <li><span>02</span> Mock 微信支付与库存原子扣减</li>
          <li><span>03</span> 销售看板、分红结算与 AI 补货</li>
        </ul>
        <p class="brand-foot">24 级《软件开发综合训练》选题 19</p>
      </div>

      <div class="form-side">
        <h2>登录</h2>
        <p class="muted">使用管理员账号进入控制台</p>
        <el-form label-position="top" @submit.prevent>
          <el-form-item label="账号">
            <el-input v-model="form.username" size="large" placeholder="admin" />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" size="large" type="password" placeholder="admin123" show-password @keyup.enter="submit" />
          </el-form-item>
          <el-button type="primary" size="large" class="submit" :loading="loading" @click="submit">进入控制台</el-button>
        </el-form>
        <p class="hint">演示账号 admin / admin123</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api'
import { auth } from '../store'

const router = useRouter()
const loading = ref(false)
const form = reactive({ username: 'admin', password: '' })

async function submit() {
  if (!form.username || !form.password) return ElMessage.warning('请输入账号与密码')
  loading.value = true
  try {
    const data = await http.post('/auth/login', form)
    if (data.user.role !== 'ADMIN') {
      ElMessage.error('该账号不是管理员')
      return
    }
    auth.set(data.token, data.user)
    router.replace('/dashboard')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
  display: grid;
  place-items: center;
  background: radial-gradient(120% 80% at 20% 0%, #eef4ff 0%, #f5f5f7 45%, #eceff5 100%);
}

.login-card {
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  width: min(940px, 92vw);
  min-height: 520px;
  border-radius: 28px;
  overflow: hidden;
  background: #fff;
  box-shadow: 0 30px 80px rgba(0, 0, 0, 0.12);
}

.brand-side {
  padding: 46px 44px;
  color: #fff;
  background: linear-gradient(150deg, #0a2540 0%, #123a63 45%, #0b63c5 100%);
  display: flex;
  flex-direction: column;
}

.brand-logo {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.14);
  font-size: 26px;
  backdrop-filter: blur(10px);
}

.brand-side h1 {
  margin: 26px 0 10px;
  font-size: 34px;
  line-height: 1.25;
  letter-spacing: -0.8px;
}

.brand-desc {
  margin: 0;
  color: rgba(255, 255, 255, 0.7);
  font-size: 14px;
}

.feature-list {
  list-style: none;
  padding: 0;
  margin: 34px 0 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.9);
}

.feature-list span {
  display: inline-block;
  width: 26px;
  color: rgba(255, 255, 255, 0.45);
  font-family: 'SF Mono', Menlo, monospace;
  font-size: 11px;
}

.brand-foot {
  margin-top: auto;
  font-size: 11px;
  color: rgba(255, 255, 255, 0.45);
}

.form-side {
  padding: 56px 48px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.form-side h2 {
  margin: 0 0 4px;
  font-size: 28px;
  letter-spacing: -0.6px;
}

.form-side .muted {
  margin: 0 0 26px;
}

.submit {
  width: 100%;
  height: 46px;
  border-radius: 12px;
  font-size: 15px;
  margin-top: 6px;
}

.hint {
  margin-top: 18px;
  font-size: 11px;
  color: var(--text-tertiary);
  text-align: center;
}
</style>
