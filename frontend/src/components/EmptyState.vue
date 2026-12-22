<template>
  <div class="empty">
    <div class="empty__icon">
      <svg viewBox="0 0 64 64" width="34" height="34" fill="none" stroke="currentColor" stroke-width="2.4">
        <circle cx="28" cy="28" r="16" stroke-linecap="round" />
        <path d="m41 41 10 10" stroke-linecap="round" />
        <path d="M22 26h12M22 32h8" stroke-linecap="round" />
      </svg>
    </div>
    <h4>{{ title }}</h4>
    <p v-if="desc">{{ desc }}</p>
    <slot />
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, default: '什么都没有找到' },
  desc: { type: String, default: '' }
})
</script>

<style scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 64px 24px;
  gap: 6px;
}

.empty__icon {
  width: 72px;
  height: 72px;
  border-radius: 24px;
  display: grid;
  place-items: center;
  color: var(--ink-4);
  background: #fff;
  border: 1px solid var(--line);
  box-shadow: var(--shadow-sm);
  margin-bottom: 10px;
}

.empty h4 {
  font-size: 16px;
  font-weight: 700;
}

.empty p {
  font-size: 13px;
  color: var(--ink-3);
  max-width: 340px;
  line-height: 1.7;
}
</style>