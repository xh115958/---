<template>
  <article class="dish" @click="open">
    <div class="dish__media">
      <img :src="dish.image" :alt="dish.name" loading="lazy" />

      <div class="dish__score">
        <svg viewBox="0 0 24 24" width="12" height="12" fill="#F2A33C">
          <path d="m12 17.3-5.2 3 1.4-5.9-4.5-4 6-.5L12 4.4l2.3 5.5 6 .5-4.5 4 1.4 5.9z" />
        </svg>
        <span class="num">{{ dish.rating.toFixed(1) }}</span>
      </div>

      <button class="dish__fav" :class="{ 'is-on': isFav }" :title="isFav ? '取消收藏' : '加入想吃清单'" @click.stop="toggleFav">
        <svg viewBox="0 0 24 24" width="16" height="16" :fill="isFav ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="1.9">
          <path d="M12 20s-7.2-4.4-9-9a4.8 4.8 0 0 1 9-2.6A4.8 4.8 0 0 1 21 11c-1.8 4.6-9 9-9 9Z" stroke-linejoin="round" />
        </svg>
      </button>

      <span v-if="dish.isNew" class="dish__new">NEW</span>

      <div class="dish__price">
        <i>¥</i><b class="num">{{ dish.price }}</b>
      </div>
    </div>

    <div class="dish__body">
      <div class="dish__title">
        <h3>{{ dish.name }}</h3>
        <span v-if="dish.spicy >= 3" class="dish__spicy" title="偏辣">🌶️</span>
      </div>

      <p class="dish__meta">{{ dish.canteenName }} · {{ dish.floor }} · {{ shortWindow }}</p>

      <div class="dish__tags">
        <span v-for="t in dish.tags.slice(0, 3)" :key="t" class="dish__tag" :class="tagClass(t)">{{ t }}</span>
      </div>

      <div class="dish__foot">
        <span>{{ dish.reviewCount }} 条评价</span>
        <span class="dot">·</span>
        <span>热度 {{ dish.saleCount }}</span>
      </div>

      <div v-if="reason" class="dish__reason">
        <svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="1.8">
          <path d="M12 3v3m0 12v3M3 12h3m12 0h3M5.6 5.6l2.1 2.1m8.6 8.6 2.1 2.1m0-12.8-2.1 2.1m-8.6 8.6-2.1 2.1" stroke-linecap="round" />
        </svg>
        <span>{{ reason }}</span>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useFavoriteStore } from '@/stores/favorite'
import { useUserStore } from '@/stores/user'
import { trackRecommendClick } from '@/api'

const props = defineProps({
  dish: { type: Object, required: true },
  reason: { type: String, default: '' },
  strategy: { type: String, default: '' }
})

const router = useRouter()
const favorite = useFavoriteStore()
const user = useUserStore()

// 收藏状态以 store 为准（加载完成后），避免取消收藏后接口里的旧字段把状态顶回去
const isFav = computed(() =>
  favorite.loaded ? favorite.has(props.dish.id) : Boolean(props.dish.favorite)
)
const shortWindow = computed(() => (props.dish.window || '').replace(/\s*·\s*/, ' '))

const TAG_MAP = {
  重口: 'chip--brand',
  减脂: 'chip--sage',
  清淡: 'chip--sage',
  素食: 'chip--sage',
  高人气: 'chip--gold',
  新品: 'chip--gold'
}

function tagClass(tag) {
  return TAG_MAP[tag] || ''
}

function open() {
  // 推荐卡片点击埋点：仅登录用户、且带有推荐策略时上报，失败静默不阻塞跳转
  if (props.strategy && user.isLogin) {
    trackRecommendClick(props.dish.id, props.strategy)
  }
  router.push(`/dish/${props.dish.id}`)
}

async function toggleFav() {
  await favorite.toggle(props.dish)
}
</script>

<style scoped>
.dish {
  position: relative;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.28s ease, border-color 0.28s ease;
}

.dish:hover {
  transform: translateY(-6px);
  border-color: rgba(240, 84, 35, 0.22);
  box-shadow: 0 28px 50px -30px rgba(31, 26, 20, 0.45);
}

.dish__media {
  position: relative;
  aspect-ratio: 4 / 3;
  overflow: hidden;
  background: var(--bg-deep);
}

.dish__media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.7s cubic-bezier(0.22, 1, 0.36, 1);
}

.dish:hover .dish__media img {
  transform: scale(1.06);
}

.dish__media::after {
  content: '';
  position: absolute;
  inset: auto 0 0 0;
  height: 40%;
  background: linear-gradient(to top, rgba(20, 14, 8, 0.32), transparent);
  pointer-events: none;
}

.dish__score {
  position: absolute;
  top: 12px;
  left: 12px;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  height: 26px;
  padding: 0 10px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(8px);
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink);
  box-shadow: 0 6px 14px -8px rgba(0, 0, 0, 0.5);
}

.dish__fav {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  border: none;
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(8px);
  color: var(--ink-2);
  cursor: pointer;
  opacity: 0;
  transform: translateY(-4px);
  transition: all 0.2s ease;
}

.dish:hover .dish__fav,
.dish__fav.is-on {
  opacity: 1;
  transform: none;
}

.dish__fav:hover {
  background: #fff;
  color: var(--brand);
}

.dish__fav.is-on {
  color: var(--brand);
}

.dish__new {
  position: absolute;
  bottom: 12px;
  right: 12px;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 0.12em;
  color: #fff;
  background: rgba(79, 122, 91, 0.92);
  padding: 3px 8px;
  border-radius: 99px;
}

.dish__price {
  position: absolute;
  left: 12px;
  bottom: 12px;
  display: inline-flex;
  align-items: baseline;
  gap: 1px;
  padding: 4px 12px 5px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.95);
  color: var(--brand-deep);
  box-shadow: 0 10px 20px -12px rgba(0, 0, 0, 0.6);
}

.dish__price i {
  font-style: normal;
  font-size: 11px;
  font-weight: 600;
}

.dish__price b {
  font-size: 18px;
  font-weight: 800;
  line-height: 1;
}

.dish__body {
  padding: 16px 18px 18px;
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.dish__title {
  display: flex;
  align-items: center;
  gap: 6px;
}

.dish__title h3 {
  font-size: 16.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dish__spicy {
  font-size: 12px;
  line-height: 1;
}

.dish__meta {
  font-size: 12px;
  color: var(--ink-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.dish__tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.dish__tag {
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 99px;
  background: #f7f2ea;
  color: var(--ink-2);
  line-height: 1.6;
}

.dish__tag.chip--brand {
  background: var(--brand-soft);
  color: var(--brand-deep);
}
.dish__tag.chip--sage {
  background: var(--sage-soft);
  color: var(--sage);
}
.dish__tag.chip--gold {
  background: var(--gold-soft);
  color: #9a7128;
}

.dish__foot {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  color: var(--ink-4);
  margin-top: 2px;
}

.dish__reason {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  margin-top: 4px;
  padding: 8px 10px;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff6ef, #fff0e7);
  color: #9a4a24;
  font-size: 11.5px;
  line-height: 1.55;
}

.dish__reason svg {
  flex-shrink: 0;
  margin-top: 2px;
  color: var(--brand);
}
</style>