<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch, nextTick } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { state, books, openLogin, toast } from '../store.js'
import LineIcon from './LineIcon.vue'

const router = useRouter()
const route = useRoute()

const homeAtContent = ref(false)
const searchOpen = ref(false)
const menuOpen = ref(false)
const searchText = ref('')
const searchInput = ref(null)

const isHome = computed(() => route.name === 'home')
const solid = computed(() => !isHome.value || searchOpen.value || menuOpen.value || homeAtContent.value)
const cartCount = computed(() => Object.values(state.cart).reduce((a, b) => a + Number(b || 0), 0))
const avatarText = computed(() => state.user?.nickname?.slice(0, 1) || '海')

const navItems = computed(() => {
  const items = [
    { label: '首页', en: 'INTRO', path: '/' },
    { label: '书库', en: 'LIBRARY', path: '/books' },
    { label: '书架', en: 'SHELF', path: '/favorites' },
    { label: '订单', en: 'ORDERS', path: '/orders' },
  ]
  if (state.isAdmin) items.push({ label: '后台', en: 'ADMIN', path: '/admin' })
  return items
})

const suggestions = computed(() => {
  const q = searchText.value.trim()
  if (!q) return []
  return books
    .filter(b => [b.title, b.author, b.publisher, b.cat].some(v => (v || '').includes(q)))
    .slice(0, 5)
})

function isActive(path) {
  if (path === '/') return route.path === '/'
  if (path === '/books') return route.path === '/books' || route.path.startsWith('/books/')
  return route.path === path
}

// Home scrolls inside the fixed cinematic frame, not the window. Cache the
// shelf boundary once, then compare scrollTop in a passive handler. No layout
// reads and no IntersectionObserver sampling on the scroll path.
let homeScroller = null
let homeScrollHandler = null
let homeResizeObserver = null
let homeShelfTop = Infinity

function setHomeSolid(value) {
  if (homeAtContent.value !== value) homeAtContent.value = value
}

function updateHomeSolid() {
  if (!homeScroller) return
  const y = homeScroller === window ? window.scrollY : homeScroller.scrollTop
  setHomeSolid(y >= homeShelfTop)
}

function unbindHomeScroll() {
  if (homeScroller && homeScrollHandler) {
    homeScroller.removeEventListener('scroll', homeScrollHandler)
  }
  homeScroller = null
  homeScrollHandler = null
  homeShelfTop = Infinity
}

function measureHomeShelf() {
  if (!isHome.value) return
  const shelf = document.querySelector('.mst-shelf')
  if (!shelf) return

  const scroller = document.querySelector('.mst-scroll')
  const nextScroller = scroller || window

  if (homeScroller !== nextScroller) {
    unbindHomeScroll()
    homeScroller = nextScroller
    homeScrollHandler = () => {
      const y = nextScroller === window ? window.scrollY : nextScroller.scrollTop
      setHomeSolid(y >= homeShelfTop)
    }
    nextScroller.addEventListener('scroll', homeScrollHandler, { passive: true })
  }

  homeShelfTop = scroller
    ? Math.max(0, shelf.offsetTop - 96)
    : Math.max(0, shelf.getBoundingClientRect().top + window.scrollY - 96)
  updateHomeSolid()
}

function bindHomeScroll() {
  unbindHomeScroll()
  setHomeSolid(false)
  homeResizeObserver?.disconnect()
  homeResizeObserver = null
  if (!isHome.value) return

  nextTick(() => {
    measureHomeShelf()
    const content = document.querySelector('.mst-track')
    if (content && 'ResizeObserver' in window) {
      homeResizeObserver = new ResizeObserver(measureHomeShelf)
      homeResizeObserver.observe(content)
    }
  })
}

function go(path) {
  menuOpen.value = false
  searchOpen.value = false
  router.push(path)
  document.querySelector('.mst-scroll')?.scrollTo({ top: 0, behavior: 'auto' })
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function onAvatar() {
  state.loggedIn ? router.push('/account') : openLogin()
}

function toggleSearch() {
  menuOpen.value = false
  searchOpen.value = !searchOpen.value
  if (searchOpen.value) nextTick(() => searchInput.value?.focus())
}

function closeSearch() {
  searchOpen.value = false
}

function doSearch() {
  const q = searchText.value.trim()
  searchOpen.value = false
  menuOpen.value = false
  router.push({ path: '/books', query: q ? { q } : {} })
}

function pickSuggest(b) {
  searchOpen.value = false
  searchText.value = ''
  router.push(`/books/${b.id}`)
}

function toggleMenu() {
  searchOpen.value = false
  menuOpen.value = !menuOpen.value
}

function englishNotice() {
  toast('English edition is being bound — 英文版正在装订中')
}

watch(() => route.fullPath, () => {
  searchOpen.value = false
  menuOpen.value = false
  nextTick(bindHomeScroll)
})

watch(menuOpen, (open) => {
  document.body.classList.toggle('locked', open)
})

onMounted(async () => {
  // The initial hash route resolves after the shell mounts. Wait for the
  // router and the home frame before measuring its internal scroll boundary.
  await router.isReady()
  await nextTick()
  bindHomeScroll()
  window.addEventListener('resize', measureHomeShelf, { passive: true })
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', measureHomeShelf)
  homeResizeObserver?.disconnect()
  homeResizeObserver = null
  unbindHomeScroll()
  document.body.classList.remove('locked')
})
</script>

<template>
  <header class="site-head" :class="{ 'is-solid': solid, 'on-hero': !solid, 'is-home': isHome }">
    <div class="head-inner">
      <button class="head-brand" aria-label="返回首页" @click="go('/')">
        <span class="hb-cn">书海</span>
        <span class="hb-en">BOOKSEA</span>
      </button>

      <nav class="head-nav" aria-label="主导航">
        <button
          v-for="item in navItems"
          :key="item.path"
          class="head-nav-item"
          :class="{ active: isActive(item.path) }"
          @click="go(item.path)"
        >
          <span>{{ item.label }}</span>
          <i></i>
        </button>
      </nav>

      <div class="head-tools">
        <button class="head-tool" aria-label="搜索" @click="toggleSearch">
          <LineIcon :name="searchOpen ? 'close' : 'search'" :size="19" />
        </button>
        <button class="head-lang" @click="englishNotice">EN<span></span></button>
        <button class="head-tool head-cart" aria-label="购物车" @click="go('/cart')">
          <LineIcon name="cart" :size="19" />
          <span v-if="cartCount" class="head-cart-badge">{{ cartCount }}</span>
        </button>
        <button class="head-account" aria-label="账户" @click="onAvatar">
          <span v-if="state.loggedIn">{{ avatarText }}</span>
          <LineIcon v-else name="user" :size="18" />
        </button>
        <button class="head-burger" aria-label="菜单" @click="toggleMenu">
          <LineIcon :name="menuOpen ? 'close' : 'menu'" :size="21" />
        </button>
      </div>
    </div>

    <transition name="head-search">
      <div v-if="searchOpen" class="head-search-panel">
        <div class="head-search-inner">
          <LineIcon name="search" :size="22" />
          <input
            ref="searchInput"
            v-model="searchText"
            type="text"
            placeholder="搜索书名、作者或出版社"
            @keyup.enter="doSearch"
          />
          <button class="head-search-submit" @click="doSearch">搜索</button>
        </div>
        <div v-if="searchText.trim()" class="head-suggest">
          <button v-for="b in suggestions" :key="b.id" class="head-suggest-item" @click="pickSuggest(b)">
            <span class="hs-cover">{{ b.title?.slice(0, 1) }}</span>
            <span class="hs-info"><b>{{ b.title }}</b><small>{{ b.author }} · ¥{{ b.price }}</small></span>
            <LineIcon name="arrow-up-right" :size="16" />
          </button>
          <div v-if="!suggestions.length" class="head-suggest-empty">没有找到相关图书，换个关键词试试</div>
          <button class="head-suggest-all" @click="doSearch">查看“{{ searchText.trim() }}”的全部结果 <LineIcon name="arrow" :size="15" /></button>
        </div>
      </div>
    </transition>
  </header>

  <transition name="menu-fade">
    <div v-if="menuOpen" class="head-menu">
      <div class="head-menu-inner">
        <span class="head-menu-kicker">书海 · BOOKSEA</span>
        <nav class="head-menu-nav">
          <button v-for="(item, i) in navItems" :key="item.path" @click="go(item.path)">
            <small>0{{ i + 1 }} / {{ item.en }}</small>
            <span>{{ item.label }}</span>
            <LineIcon name="arrow-up-right" :size="22" />
          </button>
        </nav>
        <div class="head-menu-foot">
          <button @click="state.loggedIn ? go('/account') : openLogin()">{{ state.loggedIn ? '我的账户' : '登录 / 注册' }}</button>
          <span>慢一点，读一本好书。</span>
        </div>
      </div>
    </div>
  </transition>
</template>

