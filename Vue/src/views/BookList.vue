<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { addToCart, loadBooks, loadCategories, categories } from '../store.js'
import BookCover from '../components/BookCover.vue'

const router = useRouter()
const route = useRoute()

const activeCat = ref(route.query.cat || '全部')
const searchQuery = ref(route.query.q || '')
const sortBy = ref(route.query.sort || 'default')
const page = ref(1)
const pageSize = 8

const total = ref(0)
const records = ref([])
const loading = ref(false)

// 分类筛选项来自 /api/categories
const catChips = computed(() => ['全部', ...categories.map(c => c.name)])
const activeCategoryId = computed(() => {
  const c = categories.find(x => x.name === activeCat.value)
  return c ? c.id : undefined
})
const totalPages = computed(() => Math.ceil(total.value / pageSize))

// 分页、搜索、分类、排序全部交给后端
async function fetchPage() {
  loading.value = true
  try {
    const res = await loadBooks({
      page: page.value,
      size: pageSize,
      title: searchQuery.value.trim() || undefined,
      categoryId: activeCategoryId.value,
      sort: sortBy.value !== 'default' ? sortBy.value : undefined,
    })
    records.value = res?.records || []
    total.value = Number(res?.total || 0)
  } catch {
    records.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

watch(() => route.query, (q) => {
  activeCat.value = q.cat || '全部'
  searchQuery.value = q.q || ''
  sortBy.value = q.sort || 'default'
})

watch([activeCat, searchQuery, sortBy], () => {
  if (page.value !== 1) page.value = 1
  else fetchPage()
})

watch(page, fetchPage)

function setCat(c) {
  activeCat.value = c
  router.push({
    path: '/books',
    query: {
      cat: c === '全部' ? undefined : c,
      q: searchQuery.value || undefined,
      sort: sortBy.value !== 'default' ? sortBy.value : undefined,
    },
  })
}

function goPage(p) {
  if (p >= 1 && p <= totalPages.value) page.value = p
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function goDetail(id) {
  router.push(`/books/${id}`)
}

onMounted(async () => {
  try { await loadCategories() } catch { /* 分类失败不阻塞列表 */ }
  fetchPage()
})
</script>

<template>
 <div>
  <div class="section-head">
    <div>
      <div class="kicker">ALL BOOKS</div>
      <h2>全部图书</h2>
    </div>
    <div class="sub">共 {{ total }} 本</div>
  </div>

  <!-- 分类筛选 -->
  <div class="chips">
    <button v-for="c in catChips" :key="c" class="chip" :class="{ active: activeCat === c }" @click="setCat(c)">{{ c }}</button>
  </div>

  <!-- 排序 -->
  <div class="sort-bar">
    <select v-model="sortBy">
      <option value="default">默认排序</option>
      <option value="price-asc">价格从低到高</option>
      <option value="price-desc">价格从高到低</option>
      <option value="sales">销量优先</option>
      <option value="rating">评分优先</option>
    </select>
  </div>

  <!-- 图书列表 -->
  <div v-if="records.length" class="grid">
    <div
      v-for="(b, i) in records"
      :key="b.id"
      class="card"
      :style="{ animationDelay: (i % 4) * 0.06 + 's' }"
      @click="goDetail(b.id)"
    >
      <div class="thumb">
        <span v-if="b.hot" class="badge hot">人气热卖</span>
        <span v-if="b.limit" class="badge limit" :class="{ offset: b.hot }">限量</span>
        <span class="swatch"><BookCover :book="b" /></span>
        <button class="quick-add" @click.stop="addToCart(b.id, $event)">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
        </button>
      </div>
      <div class="body">
        <div class="cat">{{ b.cat }}</div>
        <div class="name">{{ b.title }}</div>
        <div class="card-author">{{ b.author }}</div>
        <div class="meta">
          <span class="stock-pill" :class="b.stock <= 5 ? 'low' : 'ok'">
            <span class="i"></span>{{ b.stock <= 5 ? `仅剩 ${b.stock} 本` : `库存 ${b.stock}` }}
          </span>
        </div>
        <div class="foot">
          <div class="price"><small>¥</small>{{ b.price }}</div>
          <div class="rating">★ {{ b.rating }}</div>
        </div>
      </div>
    </div>
  </div>

  <div v-else class="cart-empty">
    <div class="e-ic">📚</div>
    <p>没有找到相关图书，换个关键词试试</p>
  </div>

  <!-- 分页 -->
  <div v-if="totalPages > 1" class="pagination">
    <button :disabled="page === 1" @click="goPage(page - 1)">上一页</button>
    <template v-for="p in totalPages" :key="p">
      <button v-if="p === 1 || p === totalPages || Math.abs(p - page) <= 2" :class="{ active: p === page }" @click="goPage(p)">{{ p }}</button>
      <span v-else-if="Math.abs(p - page) === 3" class="ellipsis">…</span>
    </template>
    <button :disabled="page === totalPages" @click="goPage(page + 1)">下一页</button>
  </div>
 </div>
</template>