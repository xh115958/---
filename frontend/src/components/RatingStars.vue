<template>
  <span class="rating" :style="{ '--size': size + 'px', '--color': color }">
    <span class="rating__stars">
      <span class="rating__bg">★★★★★</span>
      <span class="rating__fg" :style="{ width: percent + '%' }">★★★★★</span>
    </span>
    <b v-if="showValue" class="rating__value num">{{ Number(value).toFixed(1) }}</b>
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  value: { type: Number, default: 0 },
  size: { type: Number, default: 14 },
  color: { type: String, default: '#F2A33C' },
  showValue: { type: Boolean, default: false }
})

const percent = computed(() => Math.max(0, Math.min(100, (props.value / 5) * 100)))
</script>

<style scoped>
.rating {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  line-height: 1;
}

.rating__stars {
  position: relative;
  display: inline-block;
  font-size: var(--size);
  letter-spacing: 1px;
  line-height: 1;
}

.rating__bg {
  color: rgba(31, 26, 20, 0.12);
}

.rating__fg {
  position: absolute;
  inset: 0;
  overflow: hidden;
  white-space: nowrap;
  color: var(--color);
}

.rating__value {
  font-size: calc(var(--size) * 0.92);
  color: var(--ink);
  font-weight: 700;
}
</style>