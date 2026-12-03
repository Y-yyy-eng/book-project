<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { books, state, addToCart, buyNow, toggleFav, isFav, reviewsOf, addReview, pushRecent, loadBookDetail, loadRelatedBooks, hydrateBooks } from '../store.js'
import BookCover from '../components/BookCover.vue'

const route = useRoute()
const router = useRouter()
const id = computed(() => Number(route.params.id))
const book = ref(null)
const related = ref([])

async function fetchBook() {
  try {
    book.value = await loadBookDetail(id.value)
    related.value = book.value ? await loadRelatedBooks(book.value, 4) : []
  } catch {
    book.value = null
    related.value = []
  }
}

// 记录最近浏览并加载详情 / 同类推荐
watch(id, async (v) => {
  if (!v) return
  pushRecent(v)
  await fetchBook()
}, { immediate: true })

// 最近浏览里可能还没进入本地缓存，按 id 补齐
watch(() => state.recent.slice(), (ids) => {
  hydrateBooks(ids).catch(() => {})
}, { immediate: true })

// 购买数量
const qty = ref(1)
watch(id, () => { qty.value = 1 })
function changeQtyLocal(d) {
  const next = qty.value + d
  if (next < 1) return
  if (book.value && next > book.value.stock) return
  qty.value = next
}

function handleBuyNow() {
  const no = buyNow(id.value, qty.value)
  if (no) router.push('/orders')
}

// ===== 评论 =====
const reviews = computed(() => reviewsOf(id.value))
const showReviewForm = ref(false)
const myRating = ref(5)
const myText = ref('')
const reviewErr = ref('')

function submitReview() {
  if (myText.value.trim().length < 5) {
    reviewErr.value = '评价内容不少于 5 个字'
    return
  }
  reviewErr.value = ''
  addReview(id.value, myRating.value, myText.value.trim())
  myText.value = ''
  myRating.value = 5
  showReviewForm.value = false
}

// ===== 相关推荐（同类目，来自后端） =====

// ===== 最近浏览（排除当前） =====
const recentBooks = computed(() =>
  state.recent.filter(rid => rid !== id.value)
    .map(rid => books.find(b => b.id === rid))
    .filter(Boolean)
    .slice(0, 4)
)

function goBack() { router.push('/books') }
</script>

<template>
 <div>
  <div v-if="book" class="detail-page">
    <button class="back-btn" @click="goBack">← 返回列表</button>

    <div class="detail-grid">
      <div class="detail-cover">
        <div class="cover-big"><BookCover :book="book" size="lg" /></div>
        <div class="cover-meta">
          <span v-if="book.hot" class="badge hot" style="position:static;">人气热卖</span>
          <span v-if="book.limit" class="badge limit" style="position:static;">限量</span>
        </div>
      </div>

      <div class="detail-info">
        <div class="cat">{{ book.cat }}</div>
        <h1>{{ book.title }}</h1>
        <div class="detail-author">{{ book.author }} 著</div>

        <div class="detail-rating">
          <span class="stars">★ {{ book.rating }}</span>
          <span class="sold">销量 {{ book.sales.toLocaleString() }}</span>
          <span class="sold">{{ reviews.length }} 条评价</span>
        </div>

        <div class="detail-price">
          <span class="cur">¥{{ book.price }}</span>
          <span class="orig">定价 ¥{{ Math.round(book.price * 1.3) }}</span>
        </div>

        <div class="detail-meta-list">
          <div class="dm-item"><span>出版社</span><span>{{ book.publisher }}</span></div>
          <div class="dm-item"><span>ISBN</span><span>{{ book.isbn }}</span></div>
          <div class="dm-item"><span>页数</span><span>{{ book.pages }}页</span></div>
          <div class="dm-item"><span>库存</span><span :class="book.stock <= 5 ? 'low-text' : ''">{{ book.stock }}本{{ book.stock <= 5 ? '（紧张）' : '' }}</span></div>
        </div>

        <div class="detail-qty-row">
          <span class="dqr-label">数量</span>
          <div class="qty">
            <button @click="changeQtyLocal(-1)">−</button>
            <span>{{ qty }}</span>
            <button @click="changeQtyLocal(1)" :disabled="qty >= book.stock">+</button>
          </div>
        </div>

        <div class="detail-actions">
          <button class="btn btn-primary btn-lg" @click="addToCart(book.id, $event, qty)" :disabled="book.stock <= 0">
            {{ book.stock <= 0 ? '已售罄' : '加入购物车' }}
          </button>
          <button class="btn btn-ghost-dark btn-lg" :disabled="book.stock <= 0" @click="handleBuyNow">立即购买</button>
          <button class="fav-btn" :class="{ on: isFav(book.id) }" :title="isFav(book.id) ? '移出书架' : '加入书架'" @click="toggleFav(book.id)">
            {{ isFav(book.id) ? '♥ 已收藏' : '♡ 收藏' }}
          </button>
        </div>
      </div>
    </div>

    <div class="detail-desc">
      <h3>图书简介</h3>
      <p>{{ book.desc }}</p>
    </div>

    <!-- 读者评价 -->
    <section class="review-section">
      <div class="review-head">
        <h3>读者评价 <small>({{ reviews.length }})</small></h3>
        <button class="btn btn-ghost-dark btn-sm" @click="showReviewForm = !showReviewForm">
          {{ showReviewForm ? '收起' : '✍ 写评价' }}
        </button>
      </div>

      <div v-if="showReviewForm" class="review-form">
        <div class="rf-stars">
          <span class="rf-label">评分：</span>
          <span
            v-for="s in 5"
            :key="s"
            class="rf-star"
            :class="{ on: s <= myRating }"
            @click="myRating = s"
          >★</span>
        </div>
        <textarea v-model="myText" rows="3" placeholder="分享你的阅读感受（不少于 5 个字）…"></textarea>
        <div v-if="reviewErr" class="field-err">{{ reviewErr }}</div>
        <button class="btn btn-primary btn-sm" style="margin-top:10px;" @click="submitReview">发布评价</button>
      </div>

      <div v-if="reviews.length === 0 && !showReviewForm" class="cart-empty" style="padding:30px 0;">
        <p>还没有评价，来抢沙发～</p>
      </div>

      <div v-for="r in reviews" :key="r.user + r.time" class="review-item">
        <div class="ri-top">
          <span class="ri-avatar">{{ r.user.slice(0, 1) }}</span>
          <span class="ri-user">{{ r.user }}</span>
          <span class="ri-stars">{{ '★'.repeat(r.rating) }}{{ '☆'.repeat(5 - r.rating) }}</span>
          <span class="ri-time">{{ r.time }}</span>
        </div>
        <p class="ri-text">{{ r.text }}</p>
      </div>
    </section>

    <!-- 相关推荐 -->
    <section v-if="related.length">
      <div class="section-head">
        <div>
          <div class="kicker">YOU MAY ALSO LIKE</div>
          <h2 style="font-size:26px;">同类好书推荐</h2>
        </div>
      </div>
      <div class="grid">
        <div v-for="b in related" :key="b.id" class="card" @click="router.push(`/books/${b.id}`)">
          <div class="thumb"><span class="swatch"><BookCover :book="b" /></span></div>
          <div class="body">
            <div class="name">{{ b.title }}</div>
            <div class="card-author">{{ b.author }}</div>
            <div class="foot">
              <div class="price"><small>¥</small>{{ b.price }}</div>
              <div class="rating">★ {{ b.rating }}</div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- 最近浏览 -->
    <section v-if="recentBooks.length">
      <div class="section-head">
        <div>
          <div class="kicker">RECENTLY VIEWED</div>
          <h2 style="font-size:26px;">最近浏览</h2>
        </div>
      </div>
      <div class="recent-strip">
        <div v-for="b in recentBooks" :key="b.id" class="recent-item" @click="router.push(`/books/${b.id}`)">
          <span class="r-cover"><BookCover :book="b" size="sm" /></span>
          <span class="r-name">{{ b.title }}</span>
          <span class="r-price">¥{{ b.price }}</span>
        </div>
      </div>
    </section>
  </div>

  <div v-else class="cart-empty">
    <div class="e-ic">📖</div>
    <p>未找到该图书</p>
    <button class="btn btn-primary" @click="goBack">返回图书列表</button>
  </div>
 </div>
</template>
