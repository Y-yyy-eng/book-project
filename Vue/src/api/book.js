import axios from 'axios'

// 图书服务统一请求实例：/api 由 Vite 代理转发到网关（见 vite.config.js）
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

// 与 auth.js 保持一致：业务异常以 HTTP 200 + code 返回
request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && typeof res.code === 'number' && res.code !== 200) {
      return Promise.reject(new Error(res.msg || '请求失败'))
    }
    return res ? res.data : res
  },
  (error) => {
    const msg =
      error.response?.data?.msg ||
      error.message ||
      '网络异常，请稍后重试'
    return Promise.reject(new Error(msg))
  }
)

// ===== 前台（公开） =====
/** 分页 + 条件查询：{ page, size, title, categoryId, sort } */
export const fetchBooks = (params) => request.get('/books', { params })

/** 热点图书 */
export const fetchHotBooks = (limit = 8) =>
  request.get('/books/hot', { params: { limit } })

/** 图书详情 */
export const fetchBookDetail = (id) => request.get(`/books/${id}`)

/** 启用中的分类 */
export const fetchCategories = () => request.get('/categories')

// ===== 后台（需 ADMIN） =====
export const adminFetchBooks = (params) => request.get('/admin/books', { params })
export const adminCreateBook = (data) => request.post('/admin/books', data)
export const adminUpdateBook = (id, data) => request.put(`/admin/books/${id}`, data)
export const adminDeleteBook = (id) => request.delete(`/admin/books/${id}`)

export const adminFetchCategories = () => request.get('/admin/categories')
export const adminCreateCategory = (data) => request.post('/admin/categories', data)
export const adminUpdateCategory = (id, data) => request.put(`/admin/categories/${id}`, data)
export const adminDeleteCategory = (id) => request.delete(`/admin/categories/${id}`)
