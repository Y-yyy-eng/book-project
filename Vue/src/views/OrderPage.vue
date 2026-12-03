<script setup>
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { orders, payOrder, cancelOrder, deleteOrder, sweepExpired, PAY_DEADLINE } from '../store.js'
import { FSM_STATES, STATUS_META } from '../data.js'

const router = useRouter()
const activeStatus = ref('all')
const searchNo = ref('')

const tabs = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待支付' },
  { key: 'paid', label: '已支付' },
  { key: 'shipped', label: '已发货' },
  { key: 'done', label: '已完成' },
  { key: 'cancel', label: '已取消' },
]

const list = computed(() =>
  orders
    .filter(o => activeStatus.value === 'all' || o.status === activeStatus.value)
    .filter(o => !searchNo.value.trim() || o.no.includes(searchNo.value.trim()))
)

// ===== 待支付倒计时（15 分钟自动取消） =====
const now = ref(Date.now())
let timer = null
onMounted(() => {
  sweepExpired()
  timer = setInterval(() => {
    now.value = Date.now()
    sweepExpired()
  }, 1000)
})
onBeforeUnmount(() => clearInterval(timer))

function remainText(o) {
  if (o.status !== 'pending' || !o.createdAt) return ''
  const ms = PAY_DEADLINE - (now.value - o.createdAt)
  if (ms <= 0) return '即将自动取消'
  const m = Math.floor(ms / 60000)
  const s = Math.floor((ms % 60000) / 1000)
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')} 后自动取消`
}

const stepIcon = ['¥', '📦', '🚚', '⭐']
function stepIdx(key) { return FSM_STATES.findIndex(s => s.key === key) }

function nodeCls(o, key) {
  if (o.status === 'cancel') return 'cancel'
  const cur = stepIdx(o.status)
  const k = stepIdx(key)
  if (k === cur) return 'current'
  if (k < cur) return 'done'
  return ''
}
function nodeIcon(o, key) {
  if (o.status === 'cancel') return '✕'
  if (stepIdx(key) < stepIdx(o.status)) return '✓'
  return stepIcon[stepIdx(key)]
}
function lineDone(o, i) {
  return o.status !== 'cancel' && i < stepIdx(o.status)
}
function tip(o) {
  const map = {
    pending: '订单待支付，请尽快完成支付',
    paid: '已支付，商家正在备货',
    shipped: '包裹运输中，预计明日送达',
    done: '交易完成，感谢惠顾',
    cancel: '订单已取消',
  }
  return map[o.status] || ''
}

const confirmDel = ref('')
</script>

<template>
 <div>
  <div class="section-head">
    <div>
      <div class="kicker">MY ORDERS</div>
      <h2>我的订单</h2>
    </div>
    <div class="sub">共 {{ list.length }} 笔订单</div>
  </div>

  <div class="order-toolbar">
    <button
      v-for="t in tabs"
      :key="t.key"
      class="chip"
      :class="{ active: activeStatus === t.key }"
      @click="activeStatus = t.key"
    >{{ t.label }}</button>
    <div class="order-search">
      <input v-model="searchNo" type="text" placeholder="按订单号搜索…" />
    </div>
  </div>

  <div v-if="list.length === 0" class="cart-empty" style="padding: 60px 0;">
    <div class="e-ic">🗒️</div>
    <p>暂无相关订单</p>
    <button class="btn btn-primary" style="margin-top: 12px;" @click="router.push('/books')">去选购图书</button>
  </div>

  <div v-for="o in list" :key="o.no" class="order-card">
    <div class="order-top">
      <span class="order-no">订单号 {{ o.no }}</span>
      <span class="order-status" :class="STATUS_META[o.status].cls">{{ STATUS_META[o.status].label }}</span>
    </div>

    <div v-if="o.status === 'pending'" class="order-countdown">⏳ {{ remainText(o) }}</div>

    <div class="order-items">
      <span v-for="(it, i) in o.items" :key="i" class="oi" :title="`${it.title} x${it.qty}`">
        <span class="oi-title">{{ it.title }}</span>
        <span class="oi-qty">×{{ it.qty }}</span>
      </span>
    </div>
    <div class="order-addr" v-if="o.address">📍 {{ o.address }}</div>

    <div class="fsm-wrap">
      <div class="fsm-label"><span class="live"></span>订单进度</div>
      <div class="fsm">
        <template v-for="(s, i) in FSM_STATES" :key="s.key">
          <div class="fsm-node" :class="nodeCls(o, s.key)">
            <div class="node">{{ nodeIcon(o, s.key) }}</div>
            <div class="lbl">{{ s.lbl }}</div>
          </div>
          <div v-if="i < FSM_STATES.length - 1" class="fsm-line" :class="{ done: lineDone(o, i) }"></div>
        </template>
      </div>
      <div class="fsm-tip">{{ tip(o) }}</div>
    </div>

    <div class="order-foot">
      <div>
        <div class="price"><small>¥</small>{{ o.payAmount ?? o.total }}</div>
        <div v-if="o.discount" class="order-discount">已优惠 ¥{{ o.discount }}</div>
      </div>
      <div>
        <button v-if="o.status === 'pending'" class="btn btn-primary" @click="payOrder(o)">去支付</button>
        <button v-if="o.status === 'pending'" class="btn btn-ghost-dark" style="margin-left:8px" @click="cancelOrder(o)">取消订单</button>
        <template v-if="o.status === 'done' || o.status === 'cancel'">
          <button v-if="confirmDel !== o.no" class="btn btn-ghost-dark btn-sm" @click="confirmDel = o.no">删除订单</button>
          <button v-else class="btn btn-primary btn-sm" @click="deleteOrder(o.no); confirmDel = ''">确认删除</button>
        </template>
      </div>
    </div>
  </div>
 </div>
</template>
