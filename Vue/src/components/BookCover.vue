<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  book: { type: Object, required: true },
  size: { type: String, default: 'md' }, // lg 详情大图 | md 卡片 | sm 小缩略图
})

// 图片加载失败时回退到渐变占位
const broken = ref(false)
watch(() => [props.book.id, props.book.cover], () => { broken.value = false })

// 后端 cover 字段存的是真实图片地址时直接使用
const isRemote = computed(() => {
  const c = props.book?.cover
  return typeof c === 'string' && /^https?:\/\//i.test(c.trim())
})

// 后端没有真实封面时，用本地封面素材：按分类取图，再按书名 hash 在同一分类的两个版本间切换
const COVER_DIR = '/covers'
const CAT_SLUG = {
  '文学小说': 'literature',
  '人文社科': 'humanities',
  '科技编程': 'tech',
  '少儿教育': 'kids',
  '经济管理': 'business',
  '生活艺术': 'life',
}

const imageSrc = computed(() => {
  if (isRemote.value) return props.book.cover.trim()
  const slug = CAT_SLUG[props.book?.cat] || 'literature'
  const variant = (hash(props.book?.title || '') % 2) + 1
  return `${COVER_DIR}/${slug}-${variant}.jpg`
})

// 每个分类多组优雅配色，按书名 hash 选色（仅用于图片加载失败时的兜底）
const PALETTES = {
  '文学小说': [
    ['#7d3c3c', '#51231f'],
    ['#35566b', '#22384a'],
    ['#6b5b3e', '#45391f'],
    ['#4f4a6b', '#2f2b45'],
  ],
  '人文社科': [
    ['#5c4a2e', '#3a2d17'],
    ['#703f1f', '#47260f'],
    ['#3e4f33', '#22301c'],
    ['#665037', '#3f301d'],
  ],
  '科技编程': [
    ['#1d4a5c', '#0e2b39'],
    ['#274b3f', '#122b23'],
    ['#3a3f63', '#202344'],
    ['#4a3a5c', '#2a2040'],
  ],
  '少儿教育': [
    ['#3f8a63', '#1f5c3e'],
    ['#4a7ab5', '#24518a'],
    ['#b5653a', '#7c3f1e'],
    ['#7a5ab0', '#4a3580'],
  ],
  '经济管理': [
    ['#8a6d1f', '#5c4510'],
    ['#35566e', '#1d3449'],
    ['#70503a', '#472f1f'],
    ['#3d4f5f', '#202f3d'],
  ],
  '生活艺术': [
    ['#a0503f', '#6b2f22'],
    ['#4f6b5a', '#2b4538'],
    ['#7a6f4f', '#4c4428'],
    ['#8c4a6b', '#5c2a45'],
  ],
}
const FALLBACK = [['#37474f', '#1a2328'], ['#4e342e', '#241915']]

function hash(str) {
  let h = 0
  for (let i = 0; i < str.length; i++) h = (h * 31 + str.charCodeAt(i)) >>> 0
  return h
}

const palette = computed(() => {
  const list = PALETTES[props.book.cat] || FALLBACK
  return list[hash(props.book.title) % list.length]
})

// 书名完整显示，字号按封面尺寸与书名长度自适应
const titleClamp = computed(() => {
  const len = props.book.title.length
  if (props.size === 'lg') {
    if (len <= 4) return 'clamp(20px, 9.5cqw, 40px)'
    if (len <= 8) return 'clamp(16px, 7.5cqw, 30px)'
    return 'clamp(13px, 6cqw, 24px)'
  }
  if (props.size === 'sm') return 'clamp(7px, 10.5cqw, 12px)'
  // md 卡片
  if (len <= 4) return 'clamp(15px, 11cqw, 26px)'
  if (len <= 8) return 'clamp(12px, 9cqw, 20px)'
  return 'clamp(10px, 7.5cqw, 16px)'
})
</script>

<template>
  <div class="book-cover" :style="broken ? { background: `linear-gradient(160deg, ${palette[0]}, ${palette[1]})` } : null">
    <img
      v-if="!broken"
      class="bc-img"
      :src="imageSrc"
      :alt="`《${book.title}》封面`"
      loading="lazy"
      decoding="async"
      @error="broken = true"
    />

    <!-- 书名等信息叠加在真实封面上，保证 AI 生成图不出现乱码文字也能读清 -->
    <div class="bc-overlay">
      <div class="bc-spine"></div>
      <div class="bc-pages"></div>
      <div class="bc-body">
        <div class="bc-band">{{ book.cat }}</div>
        <div class="bc-title" :style="{ fontSize: titleClamp }">{{ book.title }}</div>
        <div v-if="size !== 'sm'" class="bc-author">{{ book.author }} 著</div>
        <div v-if="size !== 'sm'" class="bc-pub">
          <span class="bc-pub-line"></span>{{ book.publisher }}
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.book-cover {
  position: relative;
  width: 100%;
  height: 100%;
  container-type: inline-size;
  border-radius: 2px 6px 6px 2px;
  overflow: hidden;
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.28);
  display: flex;
}
.bc-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}
.bc-overlay {
  position: absolute;
  inset: 0;
  display: flex;
  /* 底部压暗，让叠加的书名在浅色封面上也能读清 */
  background: linear-gradient(to bottom, rgba(0, 0, 0, 0.24) 0%, rgba(0, 0, 0, 0.52) 50%, rgba(0, 0, 0, 0.86) 100%);
}
.bc-spine {
  width: 4px;
  flex: none;
  background: rgba(255, 255, 255, 0.14);
  border-right: 1px solid rgba(0, 0, 0, 0.28);
}
.bc-pages {
  position: absolute;
  right: 0;
  top: 0;
  bottom: 0;
  width: 5px;
  background: linear-gradient(to right, rgba(255, 255, 255, 0.05), rgba(255, 255, 255, 0.14));
}
.bc-body {
  flex: 1;
  position: relative;
  display: flex;
  flex-direction: column;
  min-width: 0;
  padding: 6.5cqw 5cqw 5cqw;
  text-align: center;
}
.bc-body::before {
  content: '';
  position: absolute;
  inset: 2.5cqw;
  border: 1px solid rgba(255, 255, 255, 0.14);
  pointer-events: none;
}
.bc-band {
  font-size: clamp(6px, 3.2cqw, 12px);
  letter-spacing: 0.55em;
  text-indent: 0.55em;
  color: rgba(255, 255, 255, 0.72);
  padding-bottom: 2.6cqw;
  border-bottom: 1px solid rgba(255, 255, 255, 0.22);
  text-shadow: 0 1px 3px rgba(0, 0, 0, 0.6);
}
.bc-title {
  font-family: var(--serif);
  font-weight: 700;
  color: #fdfdf7;
  line-height: 1.35;
  letter-spacing: 0.08em;
  word-break: break-word;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  margin-top: auto;
  text-shadow: 0 1px 4px rgba(0, 0, 0, 0.55);
}
.bc-author {
  font-size: clamp(7px, 4cqw, 15px);
  color: rgba(255, 255, 255, 0.8);
  margin-top: 1.8cqw;
  letter-spacing: 0.06em;
  text-shadow: 0 1px 3px rgba(0, 0, 0, 0.55);
}
.bc-pub {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 1cqw;
  font-size: clamp(6px, 2.8cqw, 11px);
  color: rgba(255, 255, 255, 0.55);
  margin-top: auto;
  padding-top: 2.2cqw;
  letter-spacing: 0.04em;
}
.bc-pub-line {
  width: 2.5cqw;
  height: 1px;
  background: rgba(255, 255, 255, 0.3);
}
</style>
