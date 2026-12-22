<template>
  <router-view />
</template>

<script setup>
import { watch } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()

watch(
  () => route.fullPath,
  () => window.scrollTo({ top: 0, behavior: 'instant' in window ? 'instant' : 'auto' })
)
</script>