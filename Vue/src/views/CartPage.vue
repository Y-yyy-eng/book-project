<script setup>
import { computed, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { state, books, changeQty, removeFromCart, hydrateBooks, loadCart } from '../store.js'
import BookCover from '../components/BookCover.vue'

const router = useRouter()

// 购物车里可能含有不在本地缓存中的图书，先同步服务端再按 id 补齐
onMounted(async () => {
  await loadCart()
  hydrateBooks(Object.keys(state.cart)).catch(() => {})
})

const items = computed(() =>
  Object.entries(state.cart)
    .map(([id, qty]) => ({ ...books.find(x => x.id === Number(id)), qty }))
    .filter(x => x && x.title)
)

// ===== 单选 / 全选 =====
const selected = ref([])
const allChecked = computed(() => items.value.length > 0 && selected.value.length === items.value.length)
function toggleAll() {
  selected.value = allChecked.value ? [] : items.value.map(i => i.id)
}
function toggleOne(id) {
  const i = selected.value.indexOf(id)
  i > -1 ? selected.value.splice(i, 1) : selected.value.push(id)
}
// 购物车项变化时清理失效选中
const selItems = computed(() => items.value.filter(i => selected.value.includes(i.id)))
const selTotal = computed(() => selItems.value.reduce((a, b) => a + b.qty * b.price, 0))

const count = computed(() => items.value.reduce((a, b) => a + b.qty, 0))
const total = computed(() => items.value.reduce((a, b) => a + b.qty * b.price, 0))

function remove(it) {
  removeFromCart(it.id)
  const i = selected.value.indexOf(it.id)
  if (i > -1) selected.value.splice(i, 1)
}

function goCheckout() {
  if (selItems.value.length === 0) return
  router.push({ path: '/checkout', query: { ids: selected.value.join(',') } })
}
</script>

<template>
 <div>
  <div class="section-head">
    <div>
      <div class="kicker">SHOPPING CART</div>
      <h2>我的购物车</h2>
    </div>
    <div class="sub" v-if="count">共 {{ count }} 件</div>
  </div>

  <div v-if="items.length === 0" class="cart-empty" style="padding: 80px 0;">
    <div class="e-ic">🛒</div>
    <p>购物车还是空的</p>
    <button class="btn btn-primary" style="margin-top: 16px;" @click="router.push('/books')">去选购图书</button>
  </div>

  <div v-else class="cart-page">
    <div class="cart-items">
      <div class="cart-check-all">
        <label class="check-row" style="margin:0;">
          <input type="checkbox" :checked="allChecked" @change="toggleAll" />
          <span>全选</span>
        </label>
      </div>
      <div v-for="it in items" :key="it.id" class="cart-row">
        <input class="cr-check" type="checkbox" :checked="selected.includes(it.id)" @change="toggleOne(it.id)" />
        <div class="cr-thumb" @click="router.push(`/books/${it.id}`)"><BookCover :book="it" size="sm" /></div>
        <div class="cr-info">
          <div class="cr-title" @click="router.push(`/books/${it.id}`)">{{ it.title }}</div>
          <div class="cr-author">{{ it.author }}</div>
          <div class="cr-price">¥{{ it.price }}</div>
        </div>
        <div class="cr-qty">
          <div class="qty">
            <button @click="changeQty(it.id, -1)">−</button>
            <span>{{ it.qty }}</span>
            <button @click="changeQty(it.id, 1)" :disabled="it.qty >= it.stock">+</button>
          </div>
        </div>
        <div class="cr-subtotal">¥{{ it.qty * it.price }}</div>
        <button class="cr-remove" @click="remove(it)">删除</button>
      </div>
    </div>

    <div class="cart-summary">
      <div class="sum-row"><span>商品小计</span><span>¥{{ total }}</span></div>
      <div class="sum-row"><span>运费</span><span>免运费</span></div>
      <div class="sum-row" v-if="selItems.length"><span>已选 {{ selItems.length }} 种</span><span>¥{{ selTotal }}</span></div>
      <div class="sum-row total"><span>合计</span><b>¥{{ selItems.length ? selTotal : total }}</b></div>
      <button class="checkout-btn" :disabled="selItems.length === 0" @click="goCheckout">
        {{ selItems.length ? `去结算（${selItems.length}）` : '请选择要结算的商品' }}
      </button>
      <button class="btn btn-ghost-dark" style="width:100%;margin-top:10px;justify-content:center;" @click="router.push('/books')">继续选购</button>
    </div>
  </div>
 </div>
</template>
