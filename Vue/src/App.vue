<script setup>
import { watch, onMounted, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { state, loadCart, toast } from './store.js'
import AppHeader from './components/AppHeader.vue'
import LoginModal from './components/LoginModal.vue'
import ToastHost from './components/ToastHost.vue'

const route = useRoute()
const router = useRouter()

watch(() => state.loginOpen, v => {
  document.body.classList.toggle('locked', v)
})

watch(() => route.name, (name) => {
  document.body.classList.toggle('is-home-route', name === 'home')
}, { immediate: true })

// 刷新页面时用服务端购物车覆盖本地副本
onMounted(() => { loadCart() })

onBeforeUnmount(() => {
  document.body.classList.remove('is-home-route')
})

function comingSoon() {
  toast('这个栏目正在编辑中，敬请期待')
}
</script>

<template>
  <div class="noise"></div>
  <div class="mst-atmosphere" aria-hidden="true"></div>
  <AppHeader />
  <main class="site-main" :class="{ 'is-home': route.name === 'home' }">
    <router-view />
  </main>

  <footer class="site-foot">
    <div class="ms-wrap">
      <div class="foot-top">
        <div class="foot-brand">
          <div class="foot-brand-cn">书海</div>
          <div class="foot-brand-en">BOOKSEA · EST. 2026</div>
          <p>一间没有围墙的独立书店。<br />为慢读者，挑值得反复翻阅的书。</p>
        </div>

        <div class="foot-cols">
          <div class="foot-col">
            <span>逛书店</span>
            <button @click="router.push('/books')">全部图书</button>
            <button @click="router.push('/favorites')">我的书架</button>
            <button @click="router.push('/orders')">我的订单</button>
          </div>
          <div class="foot-col">
            <span>关于书海</span>
            <button @click="comingSoon">书店手记</button>
            <button @click="comingSoon">会员计划</button>
            <button @click="comingSoon">联系我们</button>
          </div>
          <div class="foot-col">
            <span>保持联系</span>
            <button @click="comingSoon">微信公众号</button>
            <button @click="comingSoon">小红书</button>
            <button @click="comingSoon">微博</button>
          </div>
        </div>
      </div>

      <div class="foot-word" aria-hidden="true">BOOKSEA</div>

      <div class="foot-bottom">
        <span>© 2026 BookSea. All rights reserved.</span>
        <span class="foot-motto">MADE FOR SLOW READERS</span>
        <span>隐私政策 · 服务条款</span>
      </div>
    </div>
  </footer>

  <LoginModal />
  <ToastHost />
</template>

