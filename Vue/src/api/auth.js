import axios from 'axios'

// 统一请求实例：通过 Vite 代理把 /api 转发到后端（见 vite.config.js）
const request = axios.create({
  baseURL: '/api/auth',
  timeout: 10000,
})

// 请求拦截：自动附带 access token
request.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

// 响应拦截：后端业务异常也以 HTTP 200 返回，靠 code 字段判断
request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && typeof res.code === 'number' && res.code !== 200) {
      return Promise.reject(new Error(res.msg || '请求失败'))
    }
    // 成功时直接返回业务数据 data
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

/** 获取图形验证码 */
export const captchaApi = () => request.get('/captcha')

/** 登录（账号支持用户名或邮箱） */
export const loginApi = (account, password) =>
  request.post('/login', { account, password })

/** 注册 */
export const registerApi = (data) => request.post('/register', data)

/** 登出（后端为 best-effort，前端无论成功都清本地态） */
export const logoutApi = (refreshToken) =>
  request.post('/logout', refreshToken ? { refreshToken } : null)
