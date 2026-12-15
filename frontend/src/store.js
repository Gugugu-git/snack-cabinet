import { reactive } from 'vue'

const savedToken = localStorage.getItem('snack_token') || ''
const savedUser = localStorage.getItem('snack_user')

export const auth = reactive({
  token: savedToken,
  user: savedUser ? JSON.parse(savedUser) : null,
  set(token, user) {
    this.token = token
    this.user = user
    localStorage.setItem('snack_token', token)
    localStorage.setItem('snack_user', JSON.stringify(user))
  },
  clear() {
    this.token = ''
    this.user = null
    localStorage.removeItem('snack_token')
    localStorage.removeItem('snack_user')
  },
  get loggedIn() {
    return !!this.token
  }
})

export const cart = reactive({
  items: [],
  add(product, qty = 1) {
    const found = this.items.find((i) => i.productId === product.id)
    if (found) {
      found.quantity += qty
    } else {
      this.items.push({
        productId: product.id,
        name: product.name,
        price: product.price,
        imageUrl: product.imageUrl,
        quantity: qty
      })
    }
  },
  setQty(productId, qty) {
    const found = this.items.find((i) => i.productId === productId)
    if (!found) return
    if (qty <= 0) {
      this.items = this.items.filter((i) => i.productId !== productId)
    } else {
      found.quantity = qty
    }
  },
  qtyOf(productId) {
    return this.items.find((i) => i.productId === productId)?.quantity || 0
  },
  get count() {
    return this.items.reduce((s, i) => s + i.quantity, 0)
  },
  get total() {
    return this.items.reduce((s, i) => s + Number(i.price) * i.quantity, 0)
  },
  clear() {
    this.items = []
  }
})

export function formatTime(str) {
  if (!str) return ''
  return String(str).replace('T', ' ').slice(0, 16)
}

export const ORDER_STATUS = {
  PENDING_PAYMENT: { text: '待支付', class: 'orange' },
  PAID: { text: '待取货', class: 'blue' },
  COMPLETED: { text: '已完成', class: 'green' },
  CANCELLED: { text: '已取消', class: '' },
  CLOSED: { text: '已关闭', class: '' },
  STOCK_FAILED: { text: '库存不足已退款', class: 'red' }
}
