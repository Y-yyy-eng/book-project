<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { books, state, addToCart, toggleFav, hydrateBooks } from '../store.js'
import BookCover from '../components/BookCover.vue'

const router = useRouter()

// 书架里的图书可能还没进入本地缓存
onMounted(() => { hydrateBooks(state.favorites).catch(() => {}) })

const favBooks = computed(() =>
  state.favorites.map(id => books.find(b => b.id === id)).filter(Boolean)
)
</script>

<template>
 <div>
  <div class="section-head">
    <div>
      <div class="kicker">MY BOOKSHELF</div>
      <h2>我的书架</h2>
    </div>
    <div class="sub" v-if="favBooks.length">共 {{ favBooks.length }} 本收藏</div>
  </div>

  <div v-if="favBooks.length === 0" class="cart-empty" style="padding: 80px 0;">
    <div class="e-ic">🔖</div>
    <p>书架还是空的，去收藏喜欢的图书吧</p>
    <button class="btn btn-primary" style="margin-top: 16px;" @click="router.push('/books')">去逛逛图书</button>
  </div>

  <div v-else class="grid">
    <div
      v-for="(b, i) in favBooks"
      :key="b.id"
      class="card"
      :style="{ animationDelay: (i % 4) * 0.06 + 's' }"
      @click="router.push(`/books/${b.id}`)"
    >
      <div class="thumb">
        <span v-if="b.hot" class="badge hot">人气热卖</span>
        <span class="swatch"><BookCover :book="b" /></span>
        <button class="quick-add" title="加入购物车" @click.stop="addToCart(b.id, $event)">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/></svg>
        </button>
      </div>
      <div class="body">
        <div class="cat">{{ b.cat }}</div>
        <div class="name">{{ b.title }}</div>
        <div class="card-author">{{ b.author }}</div>
        <div class="foot">
          <div class="price"><small>¥</small>{{ b.price }}</div>
          <button class="fav-remove" @click.stop="toggleFav(b.id)">移出书架</button>
        </div>
      </div>
    </div>
  </div>
 </div>
</template>
