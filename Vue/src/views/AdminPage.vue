<script setup>
import { ref, computed, onMounted } from 'vue'
import { state, books, orders, categories, addBook, updateBook, deleteBook, payOrder, shipOrder, completeOrder, cancelOrder, resetDemo, loadAdminBooks, loadAdminCategories, loadCategories, toast } from '../store.js'
import { STATUS_META } from '../data.js'
import BookCover from '../components/BookCover.vue'

const adminView = ref('orders')

// 统计数据
const stats = computed(() => ({
  totalBooks: books.length,
  totalOrders: orders.length,
  totalSales: orders.filter(o => o.status !== 'cancel').reduce((s, o) => s + (o.payAmount ?? o.total), 0),
  pendingOrders: orders.filter(o => o.status === 'pending').length,
}))

// 销量图表（取销量前 8 的图书）
const chartData = computed(() => {
  const top = [...books].sort((a, b) => b.sales - a.sales).slice(0, 8)
  const max = Math.max(...top.map(b => b.sales), 1)
  return top.map(b => ({ ...b, pct: Math.round((b.sales / max) * 100) }))
})

// 分类下拉来自后端
const catNames = computed(() => categories.map(c => c.name))

function defaultCat() {
  return categories[0]?.name || ''
}

onMounted(async () => {
  try { await loadAdminCategories() } catch { try { await loadCategories() } catch { /* 忽略 */ } }
  try { await loadAdminBooks() } catch (e) { toast(e.message) }
})

// 图书管理
const showForm = ref(false)
const editingBook = ref(null)
const form = ref({ title: '', author: '', cat: '', price: 0, stock: 0, cover: '📖', isbn: '', publisher: '', pages: 0, desc: '', rating: 4.0 })

function openForm(book = null) {
  if (book) {
    editingBook.value = book.id
    form.value = { ...book }
  } else {
    editingBook.value = null
    form.value = { title: '', author: '', cat: defaultCat(), price: 0, stock: 0, cover: '📖', isbn: '', publisher: '', pages: 0, desc: '', rating: 4.0 }
  }
  showForm.value = true
}

async function saveBook() {
  if (!form.value.title) return
  try {
    if (editingBook.value) {
      await updateBook(editingBook.value, { ...form.value })
    } else {
      await addBook({ ...form.value })
    }
    showForm.value = false
  } catch (e) {
    toast(e.message)
  }
}

const confirmDelete = ref(null)
function doDelete(id) {
  confirmDelete.value = id
}
async function confirmDeleteBook(id) {
  try { await deleteBook(id) } catch (e) { toast(e.message) }
  confirmDelete.value = null
}

const orderFilter = ref('all')
const filteredOrders = computed(() =>
  orderFilter.value === 'all' ? orders : orders.filter(o => o.status === orderFilter.value)
)

const confirmReset = ref(false)
</script>

<template>
 <div>
  <div class="section-head">
    <div>
      <div class="kicker">ADMIN PANEL</div>
      <h2>管理员后台</h2>
    </div>
    <button
      v-if="!confirmReset"
      class="btn btn-ghost-dark btn-sm"
      @click="confirmReset = true"
    >重置演示数据</button>
    <button v-else class="btn btn-primary btn-sm" @click="resetDemo()">确认重置（清空本地缓存）</button>
  </div>

  <!-- 统计面板 -->
  <div class="admin-stats">
    <div class="stat-card"><b>{{ stats.totalBooks }}</b><span>图书总数</span></div>
    <div class="stat-card"><b>{{ stats.totalOrders }}</b><span>订单总数</span></div>
    <div class="stat-card"><b>¥{{ stats.totalSales }}</b><span>销售总额</span></div>
    <div class="stat-card accent"><b>{{ stats.pendingOrders }}</b><span>待处理订单</span></div>
  </div>

  <!-- 销量图表 -->
  <div class="chart-card">
    <div class="chart-head">
      <h3>图书销量 TOP {{ chartData.length }}</h3>
      <span class="chart-sub">数据实时来源于订单支付记录</span>
    </div>
    <div class="bar-chart">
      <div v-for="b in chartData" :key="b.id" class="bar-row">
        <span class="bar-label" :title="b.title">{{ b.title }}</span>
        <div class="bar-track">
          <div class="bar-fill" :style="{ width: b.pct + '%' }"></div>
        </div>
        <span class="bar-val">{{ b.sales.toLocaleString() }}</span>
      </div>
    </div>
  </div>

  <!-- 标签切换 -->
  <div class="admin-tabs">
    <button :class="{ active: adminView === 'orders' }" @click="adminView = 'orders'">订单管理</button>
    <button :class="{ active: adminView === 'books' }" @click="adminView = 'books'">图书管理</button>
  </div>

  <!-- 订单管理 -->
  <div v-if="adminView === 'orders'">
    <div class="order-toolbar">
      <button v-for="t in [{k:'all',l:'全部'},{k:'pending',l:'待支付'},{k:'paid',l:'已支付'},{k:'shipped',l:'已发货'},{k:'done',l:'已完成'},{k:'cancel',l:'已取消'}]" :key="t.k" class="chip" :class="{ active: orderFilter === t.k }" @click="orderFilter = t.k">{{ t.l }}</button>
    </div>

    <div v-if="filteredOrders.length === 0" class="cart-empty"><p>暂无订单</p></div>

    <div v-for="o in filteredOrders" :key="o.no" class="order-card">
      <div class="order-top">
        <span class="order-no">{{ o.no }}</span>
        <span class="order-status" :class="STATUS_META[o.status].cls">{{ STATUS_META[o.status].label }}</span>
      </div>
      <div class="order-items">
        <span v-for="(it, i) in o.items" :key="i" class="oi">{{ it.title }} x{{ it.qty }}</span>
      </div>
      <div class="order-addr" v-if="o.address">📍 {{ o.address }} {{ o.phone }}</div>
      <div class="order-foot">
        <span class="price"><small>¥</small>{{ o.payAmount ?? o.total }}</span>
        <div>
          <button v-if="o.status === 'pending'" class="btn btn-primary btn-sm" @click="payOrder(o)">确认支付</button>
          <button v-if="o.status === 'paid'" class="btn btn-primary btn-sm" @click="shipOrder(o)">标记发货</button>
          <button v-if="o.status === 'shipped'" class="btn btn-primary btn-sm" @click="completeOrder(o)">标记完成</button>
          <button v-if="o.status === 'pending'" class="btn btn-ghost-dark btn-sm" style="margin-left:6px" @click="cancelOrder(o)">取消</button>
        </div>
      </div>
    </div>
  </div>

  <!-- 图书管理 -->
  <div v-if="adminView === 'books'">
    <div style="margin-bottom:18px;">
      <button class="btn btn-primary" @click="openForm()">+ 添加新书</button>
    </div>

    <!-- 表单弹窗 -->
    <div v-if="showForm" class="modal show" style="position:fixed;" @click.self="showForm = false">
      <div class="modal-card" style="max-height:90vh;overflow-y:auto;">
        <h3>{{ editingBook ? '编辑图书' : '添加新书' }}</h3>
        <div class="field"><label>书名</label><input v-model="form.title" placeholder="书名" /></div>
        <div class="field"><label>作者</label><input v-model="form.author" placeholder="作者" /></div>
        <div class="field"><label>分类</label>
          <select v-model="form.cat" style="width:100%;padding:14px;border-radius:13px;border:1.5px solid var(--line-strong);font-size:14px;font-family:inherit;">
            <option v-for="c in catNames" :key="c" :value="c">{{ c }}</option>
          </select>
        </div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:14px;">
          <div class="field"><label>价格 (¥)</label><input v-model.number="form.price" type="number" /></div>
          <div class="field"><label>库存</label><input v-model.number="form.stock" type="number" /></div>
        </div>
        <div class="field"><label>出版社</label><input v-model="form.publisher" placeholder="出版社" /></div>
        <div class="field"><label>ISBN</label><input v-model="form.isbn" placeholder="ISBN" /></div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:14px;">
          <div class="field"><label>页数</label><input v-model.number="form.pages" type="number" /></div>
          <div class="field"><label>评分</label><input v-model.number="form.rating" type="number" step="0.1" /></div>
        </div>
        <div class="field"><label>简介</label><textarea v-model="form.desc" rows="3" style="width:100%;padding:14px;border-radius:13px;border:1.5px solid var(--line-strong);font-size:14px;font-family:inherit;"></textarea></div>
        <div style="display:flex;gap:10px;margin-top:12px;">
          <button class="btn btn-primary" @click="saveBook">保存</button>
          <button class="btn btn-ghost-dark" @click="showForm = false">取消</button>
        </div>
      </div>
    </div>

    <div class="admin-book-list">
      <div v-for="b in books" :key="b.id" class="admin-book-row">
        <span class="ab-cover"><BookCover :book="b" size="sm" /></span>
        <div class="ab-info">
          <div class="ab-title">{{ b.title }}</div>
          <div class="ab-meta">{{ b.author }} · {{ b.cat }} · ¥{{ b.price }} · 库存 {{ b.stock }} · 销量 {{ b.sales }}</div>
        </div>
        <div class="ab-actions">
          <button class="btn btn-ghost-dark btn-sm" @click="openForm(b)">编辑</button>
          <button v-if="confirmDelete !== b.id" class="btn btn-sm" style="color:var(--accent)" @click="doDelete(b.id)">下架</button>
          <button v-else class="btn btn-primary btn-sm" @click="confirmDeleteBook(b.id)">确认</button>
        </div>
      </div>
    </div>
  </div>
 </div>
</template>
