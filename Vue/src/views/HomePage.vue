<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { addToCart, loadHotBooks, loadCategories, categories, toast } from '../store.js'
import { HOME_JOURNAL, DEMO_BOOKS } from '../data.js'
import BookCover from '../components/BookCover.vue'
import LineIcon from '../components/LineIcon.vue'

const router = useRouter()

const rail = ref(null)
const railProgress = ref(0)
const featured = ref([])
const email = ref('')
const subscribed = ref(false)

const CAT_META = {
  '文学小说': { en: 'FICTION', icon: 'feather', desc: '在别人的命运里，照见自己的生活。' },
  '人文社科': { en: 'HUMANITIES', icon: 'globe', desc: '从文明的来路，理解此刻的世界。' },
  '科技编程': { en: 'TECHNOLOGY', icon: 'code', desc: '写给创造者的硬核与浪漫。' },
  '少儿教育': { en: 'YOUNG READERS', icon: 'sparkle', desc: '把好奇心，交给更大的世界。' },
  '经济管理': { en: 'BUSINESS', icon: 'compass', desc: '在不确定里，练习判断与远见。' },
  '生活艺术': { en: 'ART OF LIVING', icon: 'palette', desc: '关于美、食物与缓慢的日常。' },
}

const fallbackCats = [
  { id: 1, name: '文学小说' }, { id: 2, name: '人文社科' }, { id: 3, name: '科技编程' },
  { id: 4, name: '少儿教育' }, { id: 5, name: '经济管理' }, { id: 6, name: '生活艺术' },
]

const catCards = computed(() => {
  const source = categories.length ? categories : fallbackCats
  return source.map((c, i) => {
    const meta = CAT_META[c.name] || { en: 'CURATED', icon: 'book', desc: '为每一次翻页，挑一本好书。' }
    return { ...meta, id: c.id, label: c.name, num: String(i + 1).padStart(2, '0') }
  })
})

const displayBooks = computed(() => {
  if (featured.value.length) return featured.value.slice(0, 8)
  return DEMO_BOOKS.filter(b => b.hot).slice(0, 8)
})

const heroTags = [
  { label: '文学小说', cat: '文学小说' },
  { label: '人文社科', cat: '人文社科' },
  { label: '生活艺术', cat: '生活艺术' },
]

function goBooks(cat) {
  router.push({ path: '/books', query: cat ? { cat } : {} })
}

function scrollToId(id) {
  const scroller = document.querySelector('.mst-scroll')
  const target = document.getElementById(id)
  if (!scroller || !target) return
  scroller.scrollTo({ top: target.offsetTop, behavior: 'smooth' })
}

// Minimal pointer drag for the category rail. Native scrolling stays in charge.
const drag = { down: false, moved: false, startX: 0, startLeft: 0 }

function onPointerDown(e) {
  if (!rail.value) return
  if (e.pointerType === 'mouse' && e.button !== 0) return
  drag.down = true
  drag.moved = false
  drag.startX = e.clientX
  drag.startLeft = rail.value.scrollLeft
  rail.value.setPointerCapture?.(e.pointerId)
}

function onPointerMove(e) {
  if (!drag.down || !rail.value) return
  const dx = e.clientX - drag.startX
  if (Math.abs(dx) > 5) drag.moved = true
  rail.value.scrollLeft = drag.startLeft - dx
  updateRailProgress()
}

function onPointerUp(e) {
  drag.down = false
  rail.value?.releasePointerCapture?.(e.pointerId)
  setTimeout(() => { drag.moved = false }, 60)
}

function onCardClick(e) {
  if (!drag.moved) return
  e.preventDefault()
  e.stopPropagation()
}

let railFrame = 0
function updateRailProgress() {
  if (railFrame) return
  railFrame = requestAnimationFrame(() => {
    railFrame = 0
    const el = rail.value
    if (!el) return
    const max = el.scrollWidth - el.clientWidth
    railProgress.value = max > 0 ? Math.min(1, Math.max(0, el.scrollLeft / max)) : 0
  })
}

function nudgeRail(dir) {
  rail.value?.scrollBy({ left: dir * Math.min(380, window.innerWidth * 0.78), behavior: 'smooth' })
}

// Lightweight, one-shot reveal. No scroll listener and no continuous JS animation.
let io = null
function initReveal() {
  const items = document.querySelectorAll('[data-reveal]')
  if (!('IntersectionObserver' in window) || window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) {
    items.forEach(el => el.classList.add('is-in'))
    return
  }
  io = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return
      entry.target.classList.add('is-in')
      io.unobserve(entry.target)
    })
  }, { threshold: 0.08, rootMargin: '0px 0px -6% 0px' })
  items.forEach(el => io.observe(el))
}

function subscribe() {
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.value.trim())) {
    toast('请输入有效的邮箱地址')
    return
  }
  subscribed.value = true
  toast('订阅成功，下一期书讯见')
}

function openJournal() {
  toast('书店手记正在排版中，敬请期待')
}

onMounted(async () => {
  nextTick(() => {
    initReveal()
    updateRailProgress()
  })
  try { await loadCategories() } catch { /* demo categories */ }
  try { featured.value = await loadHotBooks(8) } catch { featured.value = [] }
})

onBeforeUnmount(() => {
  io?.disconnect()
  if (railFrame) cancelAnimationFrame(railFrame)
})
</script>

<template>
  <div class="mst-home">
    <div class="mst-frame">
      <div class="mst-scroll">
      <div class="mst-track">
      <!-- 01 · Cinematic cover -->
      <section class="mst-hero" aria-labelledby="mst-hero-title">
        <div class="mst-hero-media" aria-hidden="true">
          <img src="/images/mostar-bridge-1280.webp" srcset="/images/mostar-bridge-960.webp 960w, /images/mostar-bridge-1280.webp 1280w, /images/mostar-bridge-2560.webp 2560w" sizes="(max-width: 820px) 100vw, calc(100vw - 13vw)" width="2560" height="1440" alt="" fetchpriority="high" decoding="async" />
        </div>
        <div class="mst-hero-wash" aria-hidden="true"></div>

        <div class="mst-hero-copy">
          <p class="mst-eyebrow"><span>BOOKSEA</span><span>ONLINE BOOKSHOP · 2026</span></p>

          <h1 id="mst-hero-title" class="mst-hero-title">BOOKSEA</h1>

          <div class="mst-hero-lower">
            <p class="mst-hero-sub">
              一座漂在纸页上的海。旧书、新作与安静的午后，<br class="mst-br" />
              都在这里靠岸。
            </p>
            <div class="mst-hero-pills">
              <button v-for="t in heroTags" :key="t.cat" class="mst-pill" @click="goBooks(t.cat)">
                {{ t.label }} <LineIcon name="arrow-up-right" :size="14" />
              </button>
            </div>
          </div>
        </div>

        <div class="mst-hero-foot">
          <span>43.3°N · 17.8°E</span>
          <button class="mst-scroll-cue" @click="scrollToId('mst-story')">
            SCROLL TO WANDER <LineIcon name="chevron-down" :size="14" />
          </button>
          <span>VOL. 01 / 03</span>
        </div>
      </section>

      <!-- 02 · Same scene, one continuous camera move -->
      <section id="mst-story" class="mst-cinema" aria-labelledby="mst-story-title">
        <div class="mst-cinema-pin">
          <div class="mst-cinema-media" aria-hidden="true">
            <img src="/images/mostar-bridge-1280.webp" srcset="/images/mostar-bridge-960.webp 960w, /images/mostar-bridge-1280.webp 1280w, /images/mostar-bridge-2560.webp 2560w" sizes="(max-width: 820px) 100vw, calc(100vw - 13vw)" width="2560" height="1440" alt="" loading="lazy" decoding="async" />
          </div>
          <div class="mst-cinema-wash" aria-hidden="true"></div>

          <div class="mst-cinema-copy">
            <span class="mst-kicker">THE BRIDGE OF PAGES</span>
            <h2 id="mst-story-title">每一本书，<br /><em>都是抵达另一座城的桥。</em></h2>
            <p>书页把陌生的街道、遥远的海岸和他人的一生折进掌心。翻开一本书，就是从这里出发。</p>
            <div class="mst-numbers">
              <div><b>16</b><span>本期精选</span></div>
              <div><b>06</b><span>馆藏分类</span></div>
              <div><b>∞</b><span>通往的世界</span></div>
            </div>
          </div>
        </div>
      </section>

      <!-- 03 · Dark chapter -->
      <section class="mst-city" aria-labelledby="mst-city-title">
        <div class="mst-city-media" aria-hidden="true">
          <img src="/images/mostar-dusk-1600.webp" srcset="/images/mostar-dusk-960.webp 960w, /images/mostar-dusk-1600.webp 1600w" sizes="(max-width: 820px) 100vw, calc(100vw - 13vw)" width="1600" height="900" alt="" loading="lazy" decoding="async" />
        </div>
        <div class="mst-city-wash" aria-hidden="true"></div>
        <div class="mst-city-copy" data-reveal>
          <span class="mst-kicker">THE QUIET DISTRICT</span>
          <h2 id="mst-city-title">在书页之间，<br />走进另一座城。</h2>
          <p>从文学到艺术，从代码到远方。我们把值得反复翻阅的书，按情绪、季节与好奇心重新排列。</p>
          <button class="mst-pill mst-pill--ink" @click="scrollToId('shelf')">
            打开本周书单 <LineIcon name="arrow-up-right" :size="15" />
          </button>
        </div>
      </section>

      <!-- 04 · Category bazaar laid over photography -->
      <section class="mst-bazaar" aria-labelledby="mst-bazaar-title">
        <div class="mst-bazaar-media" aria-hidden="true">
          <img src="/images/mostar-old-town-1600.webp" srcset="/images/mostar-old-town-960.webp 960w, /images/mostar-old-town-1600.webp 1600w" sizes="(max-width: 820px) 100vw, calc(100vw - 13vw)" width="1600" height="900" alt="" loading="lazy" decoding="async" />
        </div>
        <div class="mst-bazaar-wash" aria-hidden="true"></div>

        <div class="mst-bazaar-head">
          <div>
            <span class="mst-kicker">THE BOOK BAZAAR</span>
            <h2 id="mst-bazaar-title">挑一条街，<br />慢慢逛。</h2>
          </div>
          <div class="mst-rail-tools">
            <span>{{ String(Math.round(railProgress * 100)).padStart(2, '0') }}%</span>
            <button aria-label="上一组分类" @click="nudgeRail(-1)"><LineIcon name="chevron-left" :size="18" /></button>
            <button aria-label="下一组分类" @click="nudgeRail(1)"><LineIcon name="chevron-right" :size="18" /></button>
          </div>
        </div>

        <div
          ref="rail"
          class="mst-rail"
          @scroll.passive="updateRailProgress"
          @pointerdown="onPointerDown"
          @pointermove="onPointerMove"
          @pointerup="onPointerUp"
          @pointercancel="onPointerUp"
          @pointerleave="onPointerUp"
        >
          <button
            v-for="c in catCards"
            :key="c.label"
            class="mst-cat-card"
            @click="onCardClick($event); goBooks(c.label)"
          >
            <span class="mst-cat-top">
              <span>{{ c.en }}</span>
              <LineIcon :name="c.icon" :size="34" />
            </span>
            <strong>{{ c.label }}</strong>
            <span class="mst-cat-desc">{{ c.desc }}</span>
            <span class="mst-cat-bottom">
              <i>{{ c.num }}</i>
              <LineIcon name="arrow-up-right" :size="16" />
            </span>
          </button>

          <button class="mst-cat-card mst-cat-card--all" @click="goBooks()">
            <span class="mst-cat-top">
              <span>THE WHOLE SHELF</span>
              <LineIcon name="book" :size="34" />
            </span>
            <strong>全部图书</strong>
            <span class="mst-cat-desc">如果你不知道从哪一本开始，就让我们替你挑。</span>
            <span class="mst-cat-bottom">
              <i>07</i>
              <LineIcon name="arrow-up-right" :size="16" />
            </span>
          </button>
        </div>

        <div class="mst-rail-track" aria-hidden="true">
          <span :style="{ transform: `scaleX(${Math.max(0.08, railProgress)})` }"></span>
        </div>
      </section>

      <!-- 05 · The shelf -->
      <section id="shelf" class="mst-shelf">
        <div class="mst-shelf-head" data-reveal>
          <div>
            <span class="mst-kicker dark">CURATED THIS WEEK</span>
            <h2>本周书单</h2>
          </div>
          <button class="mst-line-link" @click="goBooks()">
            查看全部 <LineIcon name="arrow" :size="17" />
          </button>
        </div>

        <div class="mst-book-grid">
          <article
            v-for="(b, i) in displayBooks"
            :key="b.id"
            class="mst-book"
            :style="{ '--d': `${(i % 4) * 65}ms` }"
            data-reveal
            @click="router.push(`/books/${b.id}`)"
          >
            <div class="mst-book-cover">
              <BookCover :book="b" />
              <span v-if="b.hot" class="mst-book-badge">编辑推荐</span>
              <button class="mst-book-add" aria-label="加入购物车" @click.stop="addToCart(b.id, $event)">
                <LineIcon name="plus" :size="17" />
              </button>
            </div>
            <div class="mst-book-meta"><span>{{ b.cat }}</span><span>¥{{ b.price }}</span></div>
            <h3>{{ b.title }}</h3>
            <p>{{ b.author }}</p>
          </article>
        </div>
      </section>

      <!-- 06 · Journal -->
      <section class="mst-journal">
        <div class="mst-journal-head" data-reveal>
          <span class="mst-kicker dark">NOTES FROM THE SHOP</span>
          <h2>书店手记</h2>
          <p>关于书、空间，以及那些值得被慢慢度过的时刻。</p>
        </div>

        <div class="mst-journal-grid">
          <article
            v-for="j in HOME_JOURNAL.slice(0, 3)"
            :key="j.id"
            class="mst-journal-card"
            data-reveal
            @click="openJournal"
          >
            <img :src="j.image" :alt="j.title" loading="lazy" decoding="async" />
            <div class="mst-journal-shade"></div>
            <div class="mst-journal-info">
              <div><span>{{ j.tag }}</span><span>{{ j.date }}</span></div>
              <h3>{{ j.title }}</h3>
            </div>
            <LineIcon name="arrow-up-right" :size="18" />
          </article>
        </div>
      </section>

      <!-- 07 · Newsletter -->
      <section class="mst-newsletter">
        <div class="mst-newsletter-word" aria-hidden="true">BOOKSEA</div>
        <div class="mst-newsletter-inner" data-reveal>
          <div>
            <span class="mst-kicker">STAY A WHILE</span>
            <h2>把下一本好书，<br />寄到你的收件箱。</h2>
          </div>
          <div class="mst-newsletter-side">
            <p>每月两封，只写新书、旧书，和值得浪费的阅读时间。没有算法，没有催促。</p>
            <form class="mst-subscribe" @submit.prevent="subscribe">
              <input v-model="email" type="email" placeholder="你的邮箱地址" aria-label="邮箱地址" />
              <button type="submit">{{ subscribed ? '已订阅' : '订阅书讯' }}</button>
            </form>
            <span>我们不发送垃圾邮件，随时可以离开。</span>
          </div>
        </div>
      </section>
      </div>

        <div class="mst-credit">
          <span>主视觉 · Stari Most, Mostar</span>
          <a href="https://commons.wikimedia.org/wiki/File:Stari_most_Mostar_01.jpg" target="_blank" rel="noopener">Photo: Gunther Tschuch / CC BY-SA 4.0</a>
        </div>
      </div>
    </div>
  </div>
</template>

