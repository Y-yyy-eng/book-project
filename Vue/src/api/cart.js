import axios from 'axios'

// 与 book.js 一致：/api 由 Vite 代理转发到网关
const request = axios.create({
  baseURL: '/api',
  timeout: 10000,
})

request.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && typeof res.code === 'number' && res.code !== 200) {
      return Promise.reject(new Error(res.msg || '请求失败'))
    }
    return res ? res.data : res
  },
  (error) => {
    const msg = error.response?.data?.msg || error.message || '网络异常，请稍后重试'
    return Promise.reject(new Error(msg))
  }
)

/** 购物车快照 { items[], totalQty, totalAmount } */
export const fetchCart = () => request.get('/cart')

/** 商品总件数，用于顶栏角标 */
export const fetchCartCount = () => request.get('/cart/count')

/** 加入购物车（数量累加） */
export const addCartItem = (bookId, qty = 1) =>
  request.post('/cart/items', { bookId, qty })

/** 修改数量（覆盖） */
export const updateCartItem = (bookId, qty) =>
  request.put(`/cart/items/${bookId}`, null, { params: { qty } })

/** 删除单个商品 */
export const removeCartItem = (bookId) => request.delete(`/cart/items/${bookId}`)

/** 清空购物车 */
export const clearCart = () => request.delete('/cart')

/** 登录后合并游客购物车 */
export const mergeCart = (items) => request.post('/cart/merge', { items })
