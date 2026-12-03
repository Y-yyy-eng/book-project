<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { state, books, checkout, setDefaultAddress, hydrateBooks } from '../store.js'
import { COUPONS } from '../data.js'
import BookCover from '../components/BookCover.vue'

const route = useRoute()
const router = useRouter()

// 结算范围：购物车选中项 或 立即购买生成的待支付订单不走本页
const selIds = computed(() =>
  route.query.ids ? String(route.query.ids).split(',').map(Number) : null
)

const items = computed(() =>
  Object.entries(state.cart)
    .map(([id, qty]) => ({ ...books.find(x => x.id === Number(id)), qty }))
    .filter(x => x && x.title)
    .filter(x => !selIds.value || selIds.value.includes(x.id))
)
const total = computed(() => items.value.reduce((a, b) => a + b.qty * b.price, 0))

// ===== 收货地址选择 =====
const addrId = ref(null)
const addr = computed(() => state.addresses.find(a => a.id === addrId.value) || null)
onMounted(async () => {
  // 先补齐购物车图书，再判断是否为空，避免刷新页面时误跳回购物车
  await hydrateBooks(Object.keys(state.cart)).catch(() => {})
  if (items.value.length === 0) {
    router.replace('/cart')
    return
  }
  const def = state.addresses.find(a => a.isDefault) || state.addresses[0]
  if (def) addrId.value = def.id
})
function pickAddress(id) {
  addrId.value = id
  setDefaultAddress(id)
}

// ===== 优惠券 =====
const couponId = ref('')
const coupon = computed(() => COUPONS.find(c => c.id === couponId.value) || null)
const myCoupons = computed(() => COUPONS.filter(c => state.coupons.includes(c.id)))
const discount = computed(() =>
  coupon.value && total.value >= coupon.value.min ? coupon.value.off : 0
)
const payAmount = computed(() => Math.max(0, total.value - discount.value))

function submitOrder() {
  if (!addr.value) {
    alert('请选择收货地址（可在「我的账户」中添加）')
    return
  }
  checkout({
    address: `${addr.value.region} ${addr.value.detail}`,
    phone: addr.value.phone,
    coupon: coupon.value,
    ids: selIds.value,
  })
  router.push('/orders')
}
</script>

<template>
 <div>
  <div class="section-head">
    <div>
      <div class="kicker">CHECKOUT</div>
      <h2>确认订单</h2>
    </div>
  </div>

  <div class="checkout-grid">
    <div class="checkout-form">
      <h3>收货地址</h3>
      <div v-if="state.addresses.length === 0" class="co-noaddr">
        暂无收货地址，请先到 <b @click="router.push('/account')">我的账户</b> 添加
      </div>
      <div v-else class="addr-list">
        <div
          v-for="a in state.addresses"
          :key="a.id"
          class="addr-card"
          :class="{ on: addrId === a.id }"
          @click="pickAddress(a.id)"
        >
          <div class="ac-top">
            <b>{{ a.name }}</b>
            <span class="ac-phone">{{ a.phone }}</span>
            <span v-if="a.isDefault" class="ac-tag">默认</span>
          </div>
          <div class="ac-body">{{ a.region }} {{ a.detail }}</div>
        </div>
      </div>

      <h3 style="margin-top:26px;">优惠券</h3>
      <div v-if="myCoupons.length === 0" class="co-noaddr">暂无可用优惠券，可到「我的账户 → 优惠券」领取</div>
      <div v-else class="coupon-pick">
        <label class="check-row">
          <input type="radio" name="cp" value="" v-model="couponId" />
          <span>不使用优惠券</span>
        </label>
        <label v-for="c in myCoupons" :key="c.id" class="check-row">
          <input type="radio" name="cp" :value="c.id" v-model="couponId" />
          <span>
            {{ c.name }} · 减 ¥{{ c.off }}（满 {{ c.min }} 可用）
            <em v-if="total < c.min" class="cp-na">未达门槛</em>
          </span>
        </label>
      </div>
    </div>

    <div class="checkout-summary">
      <h3>订单明细</h3>
      <div class="checkout-items">
        <div v-for="it in items" :key="it.id" class="co-item">
          <span class="co-cover"><BookCover :book="it" size="sm" /></span>
          <span class="co-title">{{ it.title }}</span>
          <span class="co-qty">x{{ it.qty }}</span>
          <span class="co-price">¥{{ it.qty * it.price }}</span>
        </div>
      </div>
      <div class="sum-row"><span>商品小计</span><span>¥{{ total }}</span></div>
      <div class="sum-row"><span>运费</span><span>免运费</span></div>
      <div class="sum-row" v-if="discount"><span>优惠券抵扣</span><span style="color:var(--accent);font-weight:600;">-¥{{ discount }}</span></div>
      <div class="sum-row total"><span>应付合计</span><b>¥{{ payAmount }}</b></div>
      <button class="checkout-btn" @click="submitOrder">提交订单</button>
    </div>
  </div>
 </div>
</template>
