<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import { state, closeLogin, openLogin, openRegister, doLogin, doRegister, toast } from '../store.js'
import { captchaApi } from '../api/auth.js'

// 登录表单
const account = ref('')
const password = ref('')

// 注册表单
const username = ref('')
const email = ref('')
const regPassword = ref('')
const confirmPassword = ref('')

// 图形验证码（由后端下发图片 + captchaKey）
const captchaInput = ref('')
const captchaKey = ref('')
const captchaImage = ref('')

// 通用
const agreed = ref(false)
const adminMode = ref(false)
const errors = ref({})
const submitting = ref(false)

const isLogin = () => state.authMode === 'login'

// ===== 拉取后端图形验证码 =====
async function fetchCaptcha() {
  try {
    const data = await captchaApi()
    captchaKey.value = data.captchaKey
    captchaImage.value = data.captchaImage // 已带 data:image/png;base64, 前缀
  } catch (e) {
    toast(e.message || '验证码获取失败')
  }
}

// 校验邮箱
const validEmail = computed(() => /^[\w.+-]+@[\w-]+\.[\w.-]+$/.test(email.value))
// 校验账号（用户名或邮箱），与后端一致
const validAccount = computed(() => {
  const v = account.value.trim()
  if (!v) return false
  return /^[A-Za-z0-9_]{4,32}$/.test(v) || /^[\w.+-]+@[\w-]+\.[\w.-]+$/.test(v)
})

function validateLogin() {
  errors.value = {}
  let ok = true
  if (!account.value.trim()) { errors.value.account = '请输入用户名或邮箱'; ok = false }
  else if (!validAccount.value) { errors.value.account = '用户名 4-32 位字母/数字/下划线，或合法邮箱'; ok = false }
  if (!password.value) { errors.value.password = '请输入密码'; ok = false }
  else if (password.value.length < 8 || password.value.length > 64) { errors.value.password = '密码长度 8-64 位'; ok = false }
  return ok
}

function validateRegister() {
  errors.value = {}
  let ok = true
  if (!username.value.trim()) { errors.value.username = '请输入用户名'; ok = false }
  else if (!/^[A-Za-z0-9_]{4,32}$/.test(username.value)) { errors.value.username = '4-32 位字母/数字/下划线'; ok = false }
  if (!email.value.trim()) { errors.value.email = '请输入邮箱'; ok = false }
  else if (!validEmail.value) { errors.value.email = '邮箱格式不正确'; ok = false }
  if (!regPassword.value) { errors.value.regPassword = '请输入密码'; ok = false }
  else if (regPassword.value.length < 8 || regPassword.value.length > 64) { errors.value.regPassword = '密码长度 8-64 位'; ok = false }
  if (!confirmPassword.value) { errors.value.confirmPassword = '请再次输入密码'; ok = false }
  else if (confirmPassword.value !== regPassword.value) { errors.value.confirmPassword = '两次密码不一致'; ok = false }
  if (!captchaInput.value.trim()) { errors.value.captcha = '请输入图形验证码'; ok = false }
  if (!agreed.value) { errors.value.agree = '请先阅读并同意用户协议'; ok = false }
  return ok
}

async function submit() {
  if (submitting.value) return
  if (isLogin()) {
    if (!validateLogin()) return
  } else {
    if (!validateRegister()) return
  }
  submitting.value = true
  try {
    if (isLogin()) {
      await doLogin(account.value.trim(), password.value)
    } else {
      await doRegister({
        username: username.value.trim(),
        email: email.value.trim(),
        password: regPassword.value,
        confirmPassword: confirmPassword.value,
        captchaKey: captchaKey.value,
        captchaCode: captchaInput.value.trim(),
      })
    }
  } catch (e) {
    toast(e.message || '操作失败')
    // 验证码一次性，注册失败后必须重新拉取
    if (!isLogin()) {
      captchaInput.value = ''
      fetchCaptcha()
    }
  } finally {
    submitting.value = false
  }
  if (isLogin() && adminMode.value) state.isAdmin = true
}

function switchMode(mode) {
  errors.value = {}
  agreed.value = false
  captchaInput.value = ''
  mode === 'login' ? openLogin() : openRegister()
  if (mode === 'register') {
    adminMode.value = false
    nextTick(() => fetchCaptcha())
  }
}

onMounted(() => {
  if (!isLogin()) fetchCaptcha()
})

// 监听模式切换，注册时拉取验证码
watch(() => state.authMode, (m) => {
  if (m === 'register') nextTick(() => fetchCaptcha())
})
</script>

<template>
  <div class="modal" :class="{ show: state.loginOpen }" @click.self="closeLogin">
    <div class="modal-card">
      <button class="modal-close" @click="closeLogin" aria-label="关闭">
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" width="18" height="18"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
      </button>

      <h3>{{ isLogin() ? '欢迎回来' : '加入书海' }}</h3>
      <div class="m-sub">{{ isLogin() ? '登录后可同步购物车与订单' : '注册新账号，解锁会员权益' }}</div>

      <div class="auth-tabs">
        <button class="auth-tab" :class="{ active: isLogin() }" @click="switchMode('login')">登录</button>
        <button class="auth-tab" :class="{ active: !isLogin() }" @click="switchMode('register')">注册</button>
      </div>

      <!-- 登录：账号（用户名或邮箱）+ 密码 -->
      <template v-if="isLogin()">
        <div class="field">
          <label>用户名 / 邮箱</label>
          <input v-model="account" type="text" placeholder="请输入用户名或邮箱" :class="{ invalid: errors.account }" />
          <div v-if="errors.account" class="field-err">{{ errors.account }}</div>
        </div>

        <div class="field">
          <label>密码</label>
          <input v-model="password" type="password" placeholder="请输入密码（8-64 位）" :class="{ invalid: errors.password }" />
          <div v-if="errors.password" class="field-err">{{ errors.password }}</div>
        </div>
      </template>

      <!-- 注册：用户名 + 邮箱 + 密码 + 确认密码 + 图形验证码 -->
      <template v-else>
        <div class="field">
          <label>用户名</label>
          <input v-model="username" type="text" placeholder="4-32 位字母/数字/下划线" :class="{ invalid: errors.username }" />
          <div v-if="errors.username" class="field-err">{{ errors.username }}</div>
        </div>

        <div class="field">
          <label>邮箱</label>
          <input v-model="email" type="email" placeholder="请输入邮箱地址" :class="{ invalid: errors.email }" />
          <div v-if="errors.email" class="field-err">{{ errors.email }}</div>
        </div>

        <div class="field">
          <label>密码</label>
          <input v-model="regPassword" type="password" placeholder="8-64 位" :class="{ invalid: errors.regPassword }" />
          <div v-if="errors.regPassword" class="field-err">{{ errors.regPassword }}</div>
        </div>

        <div class="field">
          <label>确认密码</label>
          <input v-model="confirmPassword" type="password" placeholder="请再次输入密码" :class="{ invalid: errors.confirmPassword }" />
          <div v-if="errors.confirmPassword" class="field-err">{{ errors.confirmPassword }}</div>
        </div>

        <div class="field">
          <label>图形验证码</label>
          <div class="captcha-row">
            <input
              v-model="captchaInput"
              type="text"
              maxlength="4"
              placeholder="不区分大小写"
              :class="{ invalid: errors.captcha }"
            />
            <img
              v-if="captchaImage"
              :src="captchaImage"
              class="captcha-canvas"
              @click="fetchCaptcha"
              title="点击刷新"
              alt="验证码"
            />
          </div>
          <div v-if="errors.captcha" class="field-err">{{ errors.captcha }}</div>
          <div class="field-hint">看不清？点击图片刷新</div>
        </div>

        <label class="check-row">
          <input v-model="agreed" type="checkbox" />
          <span>我已阅读并同意《用户协议》与《隐私政策》</span>
        </label>
        <div v-if="errors.agree" class="field-err" style="margin-top:-10px;">{{ errors.agree }}</div>
      </template>

      <label v-if="isLogin()" class="check-row admin-row">
        <input v-model="adminMode" type="checkbox" />
        <span>以管理员身份登录（解锁后台管理）</span>
      </label>

      <button class="login-btn" :disabled="submitting" @click="submit">
        {{ submitting ? '处理中…' : (isLogin() ? '登 录' : '注 册') }}
      </button>

      <div class="auth-switch">
        <span v-if="isLogin()">还没有账号？</span><span v-else>已有账号？</span>
        <button @click="switchMode(isLogin() ? 'register' : 'login')">{{ isLogin() ? '立即注册' : '去登录' }}</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.captcha-row {
  display: flex;
  gap: 10px;
  align-items: center;
}
.captcha-row input {
  flex: 1;
}
.captcha-canvas {
  flex: none;
  width: 120px;
  height: 44px;
  border-radius: 12px;
  cursor: pointer;
  border: 1.5px solid var(--line-strong);
  transition: transform 0.2s;
  object-fit: cover;
}
.captcha-canvas:hover {
  transform: scale(1.03);
}
.field-hint {
  font-size: 11.5px;
  color: var(--ink-faint);
  margin-top: 6px;
}
.login-btn[disabled] {
  opacity: 0.6;
  cursor: not-allowed;
}
</style>
