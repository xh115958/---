<template>
  <div class="section-head">
    <div class="section-head__left">
      <span v-if="eyebrow" class="eyebrow">{{ eyebrow }}</span>
      <h2 class="section-head__title">{{ title }}</h2>
      <p v-if="desc" class="section-head__desc">{{ desc }}</p>
    </div>
    <div class="section-head__right">
      <slot name="extra" />
    </div>
  </div>
</template>

<script setup>
defineProps({
  eyebrow: { type: String, default: '' },
  title: { type: String, required: true },
  desc: { type: String, default: '' }
})
</script>

<style scoped>
.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 28px;
}

.section-head__title {
  font-size: clamp(24px, 2.4vw, 32px);
  font-weight: 800;
  letter-spacing: -0.02em;
  line-height: 1.2;
  margin-top: 10px;
}

.section-head__desc {
  margin-top: 8px;
  font-size: 13.5px;
  color: var(--ink-3);
  max-width: 620px;
  line-height: 1.7;
}

.section-head__left {
  min-width: 0;
}

@media (max-width: 760px) {
  .section-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 14px;
  }
}
</style>