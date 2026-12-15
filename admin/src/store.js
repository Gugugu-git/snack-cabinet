import { reactive } from 'vue'

const savedToken = localStorage.getItem('admin_token') || ''
const savedUser = localStorage.getItem('admin_user')

export const auth = reactive({
  token: savedToken,
  user: savedUser ? JSON.parse(savedUser) : null,
  set(token, user) {
    this.token = token
    this.user = user
    localStorage.setItem('admin_token', token)
    localStorage.setItem('admin_user', JSON.stringify(user))
  },
  clear() {
    this.token = ''
    this.user = null
    localStorage.removeItem('admin_token')
    localStorage.removeItem('admin_user')
  }
})

export const ORDER_STATUS = {
  PENDING_PAYMENT: { text: '待支付', type: 'warning' },
  PAID: { text: '待取货', type: 'primary' },
  COMPLETED: { text: '已完成', type: 'success' },
  CANCELLED: { text: '已取消', type: 'info' },
  CLOSED: { text: '已关闭', type: 'info' },
  STOCK_FAILED: { text: '库存不足退款', type: 'danger' }
}

export function formatTime(str) {
  return str ? String(str).replace('T', ' ').slice(0, 19) : '-'
}
