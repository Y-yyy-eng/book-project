import { reactive, watch } from 'vue'
import { ORDERS, SEED_REVIEWS, DEMO_CATEGORIES, DEMO_BOOKS } from './data.js'
import { loginApi, registerApi, logoutApi } from './api/auth.js'
import {
  fetchBooks, fetchHotBooks, fetchBookDetail, fetchCategories,
  adminFetchBooks, adminCreateBook, adminUpdateBook, adminDeleteBook,
  adminFetchCategories, adminCreateCategory, adminUpdateCategory, adminDeleteCategory,
} from './api/book.js'
import {
  fetchCart, addCartItem, updateCartItem, removeCartItem, mergeCart,
} from './api/cart.js'

// ===== localStorage 持久化 =====
const LS_KEY = 'booksea-demo-v2'

function loadSaved() {
  try {
    const raw = localStorage.getItem(LS_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}
const saved = loadSaved()

// 刷新页面后把持久化的 token 同步回独立 key，供 axios 拦截器读取
if (saved?.accessToken) {
  try { localStorage.setItem('accessToken', saved.accessToken) } catch { /* ignore */ }
}

// 从 JWT 载荷解析角色，用于路由守卫的 requiresAdmin
function roleFromToken(token) {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(atob(payload)).role || ''
  } catch {
    return ''
  }
}

// ===== 响应式全局状态 =====
// 图书/分类来自 book-service，通过 loadBooks / loadCategories 填充
export const books = reactive([])
export const categories = reactive([])
export const orders = reactive(saved?.orders?.length ? saved.orders : ORDERS.map(o => ({ ...o, items: [...o.items] })))

export const state = reactive({
  cart: saved?.cart || {},
  loggedIn: !!(saved?.accessToken || saved?.loggedIn),
  accessToken: saved?.accessToken || '',
  refreshToken: saved?.refreshToken || '',
  user: saved?.user || { account: '', nickname: '书海会员' },
  loginOpen: false,
  authMode: 'login',
  toasts: [],
  favorites: saved?.favorites || [],
  addresses: saved?.addresses || [
    { id: 1, name: '张小明', phone: '13800138000', region: '北京市 朝阳区', detail: '望京街道XX小区3号楼502室', tag: '家', isDefault: true },
  ],
  coupons: saved?.coupons || ['c1'],
  reviews: saved?.reviews || SEED_REVIEWS.map(r => ({ ...r })),
  recent: saved?.recent || [],
  isAdmin: roleFromToken(saved?.accessToken) === 'ADMIN',
})

// 数据变更自动落盘
watch(
  () => ({
    books: books.map(b => ({ ...b })),
    orders: orders.map(o => ({ ...o, items: o.items.map(i => ({ ...i })) })),
    cart: { ...state.cart },
    loggedIn: state.loggedIn,
    accessToken: state.accessToken,
    refreshToken: state.refreshToken,
    user: { ...state.user },
    favorites: [...state.favorites],
    addresses: state.addresses.map(a => ({ ...a })),
    coupons: [...state.coupons],
    reviews: state.reviews.map(r => ({ ...r })),
    recent: [...state.recent],
  }),
  (snap) => {
    try { localStorage.setItem(LS_KEY, JSON.stringify(snap)) } catch { /* 存储已满或被禁用时静默忽略 */ }
  },
  { deep: true }
)

export function resetDemo() {
  try { localStorage.removeItem(LS_KEY) } catch { /* ignore */ }
  location.reload()
}

// ===== Toast =====
let toastId = 0
export function toast(msg) {
  const id = ++toastId
  state.toasts.push({ id, msg })
  setTimeout(() => {
    const i = state.toasts.findIndex(t => t.id === id)
    if (i > -1) state.toasts.splice(i, 1)
  }, 2400)
}

// ===== 登录 / 注册 / 退出 =====
export function openLogin() {
  state.authMode = 'login'
  state.loginOpen = true
}
export function openRegister() {
  state.authMode = 'register'
  state.loginOpen = true
}
export function closeLogin() { state.loginOpen = false }
export function closeAll() { state.loginOpen = false }

// 保存 token 到 localStorage（供 axios 请求拦截器读取）
function persistTokens(access, refresh) {
  state.accessToken = access || ''
  state.refreshToken = refresh || ''
  state.isAdmin = roleFromToken(access) === 'ADMIN'
  // axios 拦截器从独立 key 读取 token
  try {
    if (access) localStorage.setItem('accessToken', access)
    else localStorage.removeItem('accessToken')
  } catch { /* ignore */ }
}

export function doLogin(account, password) {
  return loginApi(account, password).then(async (data) => {
    persistTokens(data.accessToken, data.refreshToken)
    state.loggedIn = true
    state.user = {
      account,
      nickname: account.includes('@') ? account.split('@')[0] : account,
    }
    state.loginOpen = false
    state.authMode = 'login'
    // 把游客购物车合并进账号，并拉取账号已有的购物车
    await mergeGuestCart()
    toast('登录成功，欢迎回来！')
  })
}

export function doRegister({ username, email, password, confirmPassword, captchaKey, captchaCode }) {
  return registerApi({ username, email, password, confirmPassword, captchaKey, captchaCode }).then(async (data) => {
    persistTokens(data.accessToken, data.refreshToken)
    state.loggedIn = true
    state.user = { account: email, nickname: username }
    state.loginOpen = false
    state.authMode = 'login'
    // 新账号同样接收游客购物车
    await mergeGuestCart()
    toast('注册成功，已自动登录！')
  })
}

export function logout() {
  // 登出为 best-effort：无论后端是否成功都清除本地登录态
  const refresh = state.refreshToken
  state.loggedIn = false
  state.isAdmin = false
  state.user = { account: '', nickname: '书海会员' }
  // 购物车随账号走，退出后必须清空，避免下一个登录用户看到别人的购物车
  resetCart()
  toast('已退出登录')
  // persistTokens 放在请求之后，保证请求拦截器能从 localStorage 取到 access token
  return logoutApi(refresh)
    .catch(() => { /* 忽略后端异常，本地已登出 */ })
    .finally(() => persistTokens('', ''))
}

// ===== 购物车 =====
// 飞球动画
export function flyToCart(e) {
  if (!e) return
  const badge = document.querySelector('.cart-badge')
  if (!badge) return
  const dot = document.createElement('div')
  dot.style.cssText =
    'position:fixed;width:12px;height:12px;border-radius:50%;background:#E0522D;z-index:500;pointer-events:none;transition:all .7s cubic-bezier(.5,-.2,.6,1)'
  const r = badge.getBoundingClientRect()
  dot.style.left = e.clientX + 'px'
  dot.style.top = e.clientY + 'px'
  document.body.appendChild(dot)
  requestAnimationFrame(() => {
    dot.style.left = r.left + r.width / 2 - 6 + 'px'
    dot.style.top = r.top + r.height / 2 - 6 + 'px'
    dot.style.opacity = '0'
    dot.style.transform = 'scale(.3)'
  })
  setTimeout(() => dot.remove(), 750)
}

// 后端返回的 Cart 写回本地，保持 { bookId: qty } 结构，页面无需改动
function applyServerCart(cart) {
  const next = {}
  ;(cart?.items || []).forEach(it => { next[it.bookId] = it.qty })
  Object.keys(state.cart).forEach(k => delete state.cart[k])
  Object.assign(state.cart, next)
}

// 购物车属于当前账号，退出时必须清空，否则下一个登录用户会看到别人的车
function resetCart() {
  Object.keys(state.cart).forEach(k => delete state.cart[k])
}

/**
 * 刷新页面时拉取服务端购物车，直接覆盖本地副本
 * 注意：这里不能做 merge，否则每次刷新都会把本地副本再合并一次，数量成倍增长
 */
export async function loadCart() {
  if (!state.loggedIn) return
  try {
    applyServerCart(await fetchCart())
  } catch {
    // 网络异常时保留 localStorage 里的副本，不阻塞页面渲染
  }
}

/**
 * 登录瞬间调用：把未登录时挑选的游客购物车合并进账号
 * 合并后本地被服务端结果覆盖，之后刷新走 loadCart
 */
export async function mergeGuestCart() {
  if (!state.loggedIn) return
  const guest = Object.entries(state.cart).map(([bookId, qty]) => ({
    bookId: Number(bookId),
    qty,
  }))
  try {
    const cart = guest.length ? await mergeCart(guest) : await fetchCart()
    applyServerCart(cart)
  } catch {
    // 合并失败时保留本地副本，下次登录仍可重试
  }
}

export async function addToCart(id, e, qty = 1) {
  const b = books.find(x => x.id === id)
  if (!b) return false
  if (b.stock <= 0) { toast('该图书已售罄'); return false }
  // 已在车内的数量也要算进去，否则连点会超库存
  const inCart = state.cart[id] || 0
  if (inCart + qty > b.stock) {
    toast(inCart > 0 ? `库存不足，最多还能加 ${b.stock - inCart} 本` : `库存不足，仅剩 ${b.stock} 本`)
    return false
  }
  try {
    if (state.loggedIn) {
      applyServerCart(await addCartItem(id, qty))
    } else {
      state.cart[id] = inCart + qty
    }
  } catch (err) {
    toast(err.message)
    return false
  }
  flyToCart(e)
  toast(`已加入购物车 · 《${b.title}》`)
  return true
}

export async function changeQty(id, d) {
  const b = books.find(x => x.id === id)
  const next = (state.cart[id] || 0) + d
  if (next <= 0) {
    await removeFromCart(id)
    return
  }
  if (b && next > b.stock) { toast(`库存不足，仅剩 ${b.stock} 本`); return }
  try {
    if (state.loggedIn) {
      applyServerCart(await updateCartItem(id, next))
    } else {
      state.cart[id] = next
    }
  } catch (err) {
    toast(err.message)
  }
}

export async function removeFromCart(id) {
  try {
    if (state.loggedIn) {
      applyServerCart(await removeCartItem(id))
    } else {
      delete state.cart[id]
    }
  } catch (err) {
    toast(err.message)
  }
}

export async function clearSelected(ids) {
  if (state.loggedIn) {
    for (const id of ids) {
      try {
        applyServerCart(await removeCartItem(id))
      } catch {
        // 单条失败不影响其余商品
      }
    }
  } else {
    ids.forEach(id => { delete state.cart[id] })
  }
}

// 立即购买：跳过购物车直接下单
export function buyNow(id, qty = 1) {
  const b = books.find(x => x.id === id)
  if (!b) return null
  if (b.stock < qty) { toast(`库存不足，仅剩 ${b.stock} 本`); return null }
  b.stock -= qty
  const no = genOrderNo()
  orders.unshift({
    no,
    status: 'pending',
    items: [{ id: b.id, title: b.title, qty, price: b.price }],
    total: b.price * qty,
    payAmount: b.price * qty,
    time: nowLabel(),
    createdAt: Date.now(),
    address: '未填写地址',
  })
  toast('订单已生成，请在订单页完成支付')
  return no
}

// ===== 结算下单 =====
function genOrderNo() {
  return 'TS' + new Date().toISOString().slice(0, 10).replace(/-/g, '') + String(orders.length + 1).padStart(3, '0')
}
function nowLabel() {
  const now = new Date()
  return `今天 ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
}

export function checkout({ address = '', phone = '', coupon = null, ids = null } = {}) {
  const entries = Object.entries(state.cart).filter(([id]) => !ids || ids.includes(Number(id)))
  if (entries.length === 0) return null
  const items = entries.map(([id, qty]) => {
    const b = books.find(x => x.id === Number(id))
    return { id: Number(id), title: b.title, qty, price: b.price }
  })
  const total = items.reduce((sum, it) => sum + it.price * it.qty, 0)
  const discount = coupon && total >= coupon.min ? coupon.off : 0
  const payAmount = Math.max(0, total - discount)
  const no = genOrderNo()
  orders.unshift({
    no,
    status: 'pending',
    items,
    total,
    discount,
    payAmount,
    time: nowLabel(),
    createdAt: Date.now(),
    address: address || '未填写地址',
    phone,
  })
  // 清空已结算的购物车项：只删本次结算的，未选中的要保留
  entries.forEach(([id]) => {
    delete state.cart[id]
    if (state.loggedIn) removeCartItem(Number(id)).catch(() => {})
  })
  toast('下单成功！订单已生成')
  return no
}

// ===== 订单状态流转 =====
export function payOrder(order) {
  order.status = 'paid'
  // 支付成功累计销量
  order.items.forEach(it => {
    const b = books.find(x => x.id === it.id)
    if (b) b.sales += it.qty
  })
  toast('支付成功，订单进入备货流程')
}

export function shipOrder(order) {
  order.status = 'shipped'
  toast('已标记为发货')
}

export function completeOrder(order) {
  order.status = 'done'
  toast('订单已完成')
}

export function cancelOrder(order) {
  order.status = 'cancel'
  // 取消订单回补库存
  order.items.forEach(it => {
    const b = books.find(x => x.id === it.id)
    if (b) b.stock += it.qty
  })
  toast('订单已取消，库存已回补')
}

export function deleteOrder(no) {
  const i = orders.findIndex(o => o.no === no)
  if (i > -1) {
    orders.splice(i, 1)
    toast('订单已删除')
  }
}

// 待支付订单超时自动取消（15 分钟）
export const PAY_DEADLINE = 15 * 60 * 1000
export function sweepExpired() {
  orders.forEach(o => {
    if (o.status === 'pending' && o.createdAt && Date.now() - o.createdAt > PAY_DEADLINE) {
      cancelOrder(o)
    }
  })
}

// ===== 收藏 / 书架 =====
export function toggleFav(id) {
  const i = state.favorites.indexOf(id)
  if (i > -1) {
    state.favorites.splice(i, 1)
    toast('已从书架移除')
  } else {
    state.favorites.push(id)
    toast('已加入书架')
  }
}
export const isFav = id => state.favorites.includes(id)

// ===== 收货地址 =====
export function addAddress(a) {
  const id = Math.max(0, ...state.addresses.map(x => x.id)) + 1
  state.addresses.push({ ...a, id })
  if (a.isDefault || state.addresses.length === 1) setDefaultAddress(id)
  toast('地址已添加')
}
export function updateAddress(id, a) {
  const i = state.addresses.findIndex(x => x.id === id)
  if (i > -1) {
    state.addresses[i] = { ...state.addresses[i], ...a, id }
    if (a.isDefault) setDefaultAddress(id)
    toast('地址已更新')
  }
}
export function removeAddress(id) {
  const i = state.addresses.findIndex(x => x.id === id)
  if (i > -1) {
    state.addresses.splice(i, 1)
    toast('地址已删除')
  }
}
export function setDefaultAddress(id) {
  state.addresses.forEach(a => { a.isDefault = a.id === id })
}

// ===== 优惠券 =====
export function claimCoupon(id) {
  if (state.coupons.includes(id)) { toast('你已领取过该优惠券'); return }
  state.coupons.push(id)
  toast('领取成功，可在结算时使用')
}
export const hasCoupon = id => state.coupons.includes(id)

// ===== 评论 =====
export function addReview(bookId, rating, text) {
  const name = state.loggedIn ? state.user.nickname : '匿名读者'
  state.reviews.unshift({
    bookId,
    user: name,
    rating,
    text,
    time: new Date().toISOString().slice(0, 10),
  })
  // 更新图书评分（加权平均）
  const b = books.find(x => x.id === bookId)
  if (b) {
    const list = state.reviews.filter(r => r.bookId === bookId)
    b.rating = Math.round(((b.rating + rating / list.length) / 2) * 10) / 10
  }
  toast('评价发布成功，感谢分享！')
}
export const reviewsOf = bookId => state.reviews.filter(r => r.bookId === bookId)

// ===== 最近浏览 =====
export function pushRecent(id) {
  const i = state.recent.indexOf(id)
  if (i > -1) state.recent.splice(i, 1)
  state.recent.unshift(id)
  if (state.recent.length > 8) state.recent.pop()
}

// ===== 图书 / 分类数据（book-service） =====
// 后端字段 → 页面字段：categoryName→cat、description→desc
function normalizeBook(raw) {
  const stock = Number(raw.stock ?? 0)
  return {
    ...raw,
    price: Number(raw.price ?? 0),
    stock,
    rating: Number(raw.rating ?? 0),
    sales: Number(raw.sales ?? 0),
    description: raw.description ?? raw.desc ?? '',
    desc: raw.description ?? raw.desc ?? '',
    cat: raw.categoryName ?? raw.cat ?? '未分类',
    // 前端原有的“限量”角标：库存紧张时展示
    limit: stock > 0 && stock <= 5,
  }
}

function upsertBooks(list) {
  list.forEach((raw) => {
    if (!raw) return
    const b = normalizeBook(raw)
    const i = books.findIndex(x => x.id === b.id)
    if (i > -1) Object.assign(books[i], b)
    else books.push(b)
  })
}

export const bookById = id => books.find(b => b.id === Number(id))

// 后端离线时注入一份完整的演示馆藏，保证界面仍可浏览
function seedDemoCatalog() {
  if (!categories.length) categories.splice(0, categories.length, ...DEMO_CATEGORIES)
  DEMO_BOOKS.forEach(raw => upsertBooks([raw]))
}

function demoPage(params = {}) {
  seedDemoCatalog()
  const page = Number(params.page || 1)
  const size = Number(params.size || 8)
  let list = DEMO_BOOKS.filter(raw => {
    const hitTitle = !params.title || raw.title.includes(params.title) || raw.author.includes(params.title)
    const hitCat = !params.categoryId || raw.categoryId === Number(params.categoryId)
    return hitTitle && hitCat
  })
  if (params.sort === 'price-asc') list = [...list].sort((a, b) => a.price - b.price)
  if (params.sort === 'price-desc') list = [...list].sort((a, b) => b.price - a.price)
  if (params.sort === 'sales') list = [...list].sort((a, b) => b.sales - a.sales)
  if (params.sort === 'rating') list = [...list].sort((a, b) => b.rating - a.rating)
  return {
    records: list.slice((page - 1) * size, page * size).map(b => ({ ...b })),
    total: list.length,
    page,
    size,
  }
}

export async function loadCategories() {
  try {
    const list = await fetchCategories()
    if (list?.length) {
      categories.splice(0, categories.length, ...list)
      return categories
    }
  } catch { /* 后端不可用时使用演示分类 */ }
  seedDemoCatalog()
  return categories
}

/** 前台分页查询：{ page, size, title, categoryId, sort } */
export async function loadBooks(params = {}) {
  try {
    const page = await fetchBooks(params)
    upsertBooks(page?.records || [])
    return page
  } catch {
    const page = demoPage(params)
    upsertBooks(page.records)
    return page
  }
}

export async function loadHotBooks(limit = 8) {
  try {
    const list = await fetchHotBooks(limit)
    upsertBooks(list || [])
    return (list || []).map(b => bookById(b.id)).filter(Boolean)
  } catch {
    seedDemoCatalog()
    return DEMO_BOOKS
      .filter(b => b.hot)
      .slice(0, limit)
      .map(b => bookById(b.id))
      .filter(Boolean)
  }
}

export async function loadBookDetail(id) {
  try {
    const raw = await fetchBookDetail(id)
    upsertBooks([raw])
    return bookById(id)
  } catch {
    seedDemoCatalog()
    return bookById(id)
  }
}

/** 按分类取同类推荐（排除当前书） */
export async function loadRelatedBooks(book, limit = 4) {
  if (!book) return []
  const page = await loadBooks({
    page: 1,
    size: limit + 1,
    categoryId: book.categoryId,
  })
  return (page?.records || [])
    .filter(b => b.id !== book.id)
    .slice(0, limit)
    .map(b => bookById(b.id))
}

/** 补齐购物车/收藏中尚未进入缓存的图书 */
export async function hydrateBooks(ids) {
  const missing = [...new Set(ids.map(Number))]
    .filter(id => !books.some(b => b.id === id))
  if (!missing.length) return
  await Promise.all(
    missing.map(id => fetchBookDetail(id).then(raw => upsertBooks([raw])).catch(() => { const demo = DEMO_BOOKS.find(b => b.id === Number(id)); if (demo) upsertBooks([demo]) }))
  )
}

export const categoryIdOf = name => (categories.find(c => c.name === name) || {}).id

/** 表单字段 → 后端 Book 实体 */
function toBookPayload(form) {
  return {
    title: form.title,
    author: form.author,
    isbn: form.isbn,
    categoryId: form.categoryId ?? categoryIdOf(form.cat),
    price: Number(form.price),
    stock: Number(form.stock),
    cover: form.cover,
    publisher: form.publisher,
    pages: form.pages ? Number(form.pages) : null,
    description: form.description ?? form.desc ?? '',
    rating: form.rating != null ? Number(form.rating) : 0,
    sales: Number(form.sales) || 0,
    hot: !!form.hot,
    status: form.status ?? 1,
  }
}

// ===== 管理员功能 =====
/** 后台图书列表（含下架） */
export async function loadAdminBooks(params = { page: 1, size: 100 }) {
  const page = await adminFetchBooks(params)
  upsertBooks(page?.records || [])
  return page
}

export async function addBook(book) {
  const created = await adminCreateBook(toBookPayload(book))
  upsertBooks([created])
  toast(`新书上架：《${created.title}》`)
  return created
}

export async function updateBook(id, updates) {
  const updated = await adminUpdateBook(id, toBookPayload(updates))
  upsertBooks([updated])
  toast(`已更新：《${updated.title}》`)
  return updated
}

export async function deleteBook(id) {
  const title = bookById(id)?.title
  await adminDeleteBook(id)
  const idx = books.findIndex(b => b.id === Number(id))
  if (idx > -1) books.splice(idx, 1)
  toast(title ? `已删除：《${title}》` : '已删除该图书')
}

// ===== 管理员：分类管理 =====
export async function loadAdminCategories() {
  const list = await adminFetchCategories()
  categories.splice(0, categories.length, ...list)
  return categories
}

export async function addCategory({ name, sortOrder, status }) {
  const created = await adminCreateCategory({
    name,
    sortOrder: sortOrder ?? 0,
    status: status ?? 1,
  })
  categories.push(created)
  toast(`分类已新增：${created.name}`)
  return created
}

export async function updateCategory(id, payload) {
  const updated = await adminUpdateCategory(id, payload)
  const i = categories.findIndex(c => c.id === Number(id))
  if (i > -1) Object.assign(categories[i], updated)
  toast(`分类已更新：${updated.name}`)
  return updated
}

export async function deleteCategory(id) {
  await adminDeleteCategory(id)
  const i = categories.findIndex(c => c.id === Number(id))
  if (i > -1) categories.splice(i, 1)
  toast('分类已删除')
}

