<script setup>
import { useRouter } from 'vue-router'
const router = useRouter()
</script>

<template>
  <div class="cart-empty" style="padding: 110px 0;">
    <div class="e-ic">🧭</div>
    <h2 style="font-family: var(--serif); margin-bottom: 8px;">404 · 页面走丢了</h2>
    <p>你访问的页面不存在或已被移除</p>
    <button class="btn btn-primary" style="margin-top: 20px;" @click="router.push('/')">返回首页</button>
  </div>
</template>
