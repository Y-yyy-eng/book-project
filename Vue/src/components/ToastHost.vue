<script setup>
import { state } from '../store.js'
</script>

<template>
  <div id="toast-wrap">
    <div v-for="t in state.toasts" :key="t.id" class="toast">
      <span class="t-dot"></span>{{ t.msg }}
    </div>
  </div>
</template>
