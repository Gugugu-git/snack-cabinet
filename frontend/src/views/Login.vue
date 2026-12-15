<template>
  <div class="page login-page">
    <div class="brand">
      <div class="logo">🍿</div>
      <h1 class="hero-title">宿舍零食柜</h1>
      <p class="hero-sub">扫码即取 · 宿舍共享零售</p>
    </div>

    <div class="glass form-card">
      <div class="segmented">
        <button :class="{ active: mode === 'login' }" @click="mode = 'login'">登录</button>
        <button :class="{ active: mode === 'register' }" @click="mode = 'register'">注册</button>
      </div>

      <van-field v-model="form.username" label="账号" placeholder="请输入账号" clearable />
      <van-field v-model="form.password" type="password" label="密码" placeholder="请输入密码" clearable />
      <van-field v-if="mode === 'register'" v-model="form.nickname" label="昵称" placeholder="怎么称呼你" clearable />
      <van-field
        v-if="mode === 'register'"
        v-model="form.dormId"
        label="宿舍"
        placeholder="选择宿舍（可选）"
        readonly
        is-link
        @click="showDormPicker = true"
      />

      <button class="pill-btn submit" :disabled="loading" @click="submit">
        {{ loading ? '请稍候…' : mode === 'login' ? '登录' : '注册并登录' }}
      </button>

      <p class="demo-tip">
        演示账号：<b>student / 123456</b>（学生）<br />
        管理端：<b>admin / admin123</b>
      </p>
    </div>

    <van-popup v-model:show="showDormPicker" position="bottom" round>
      <van-picker
        :columns="dormColumns"
        @confirm="onDormConfirm"
        @cancel="showDormPicker = false"
        title="选择宿舍"
      />
    </van-popup>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showSuccessToast, showToast } from 'vant'
import http from '../api'
import { auth } from '../store'

const router = useRouter()
const route = useRoute()
const mode = ref('login')
const loading = ref(false)
const showDormPicker = ref(false)
const dormColumns = ref([])
const form = reactive({ username: '', password: '', nickname: '', dormId: null })

onMounted(async () => {
  try {
    const dorms = await http.get('/public/dorms')
    dormColumns.value = dorms.map((d) => ({ text: d.name, value: d.id }))
  } catch (e) {
    /* 登录页静默失败 */
  }
})

function onDormConfirm({ selectedOptions }) {
  form.dormId = selectedOptions[0]?.value
  showDormPicker.value = false
}

async function submit() {
  if (!form.username || !form.password) {
    showToast('请输入账号和密码')
    return
  }
  if (mode.value === 'register' && !form.nickname) {
    showToast('请输入昵称')
    return
  }
  loading.value = true
  try {
    const url = mode.value === 'login' ? '/auth/login' : '/auth/register'
    const payload =
      mode.value === 'login'
        ? { username: form.username, password: form.password }
        : { username: form.username, password: form.password, nickname: form.nickname, dormId: form.dormId }
    const data = await http.post(url, payload)
    auth.set(data.token, data.user)
    showSuccessToast(mode.value === 'login' ? '欢迎回来' : '注册成功')
    const redirect = route.query.redirect || '/orders'
    router.replace(redirect)
  } catch (e) {
    /* toast 已提示 */
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  padding-top: 48px;
  background: radial-gradient(120% 60% at 50% 0%, #ffffff 0%, #f5f5f7 55%, #eef1f6 100%);
}

.brand {
  text-align: center;
  margin-bottom: 26px;
}

.logo {
  width: 76px;
  height: 76px;
  margin: 0 auto 12px;
  display: grid;
  place-items: center;
  font-size: 38px;
  border-radius: 22px;
  background: #fff;
  box-shadow: 0 16px 36px rgba(0, 0, 0, 0.1);
}

.brand .hero-title {
  margin: 0;
  font-size: 30px;
}

.brand .hero-sub {
  margin-top: 6px;
}

.form-card {
  padding: 18px 18px 22px;
}

.segmented {
  display: flex;
  padding: 4px;
  margin-bottom: 14px;
  border-radius: 12px;
  background: rgba(118, 118, 128, 0.1);
}

.segmented button {
  flex: 1;
  height: 36px;
  border: none;
  border-radius: 9px;
  background: transparent;
  font-size: 15px;
  color: var(--text-secondary);
  transition: all 0.22s var(--ease);
}

.segmented button.active {
  background: #fff;
  color: var(--text);
  font-weight: 600;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

:deep(.van-cell) {
  padding: 14px 4px;
  background: transparent;
}

:deep(.van-cell::after) {
  border-color: var(--line);
}

.submit {
  margin-top: 18px;
}

.demo-tip {
  margin: 16px 0 0;
  text-align: center;
  font-size: 12px;
  line-height: 1.8;
  color: var(--text-tertiary);
}
</style>
