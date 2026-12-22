<template>
  <article class="review">
    <div class="review__head">
      <div class="review__avatar" :style="{ background: avatarColor }">{{ review.userName.slice(0, 1) }}</div>
      <div class="review__who">
        <div class="review__name">
          {{ review.userName }}
          <span class="review__level">{{ review.userLevel }}</span>
          <span v-if="review.status === 'pending'" class="review__status pending">待审核</span>
          <span v-else-if="review.status === 'rejected'" class="review__status rejected">已驳回</span>
          <span v-else-if="review.status === 'hidden'" class="review__status rejected">已隐藏</span>
        </div>
        <div class="review__sub">
          <RatingStars :value="review.rating" :size="12" />
          <span class="dot">·</span>
          <span>{{ review.time }}</span>
          <template v-if="dishName && showDish">
            <span class="dot">·</span>
            <router-link :to="`/dish/${review.dishId}`" class="review__dish">{{ dishName }}</router-link>
          </template>
        </div>
      </div>
    </div>

    <p class="review__content">{{ review.content }}</p>

    <div v-if="review.images && review.images.length" class="review__images">
      <el-image
        v-for="(img, i) in review.images"
        :key="i"
        :src="img"
        :preview-src-list="review.images"
        :initial-index="i"
        fit="cover"
        preview-teleported
        hide-on-click-modal
        class="review__img"
      />
    </div>

    <div v-if="showDims" class="review__dims">
      <span>口味 <b class="num">{{ review.dimensions.taste }}</b></span>
      <span>性价比 <b class="num">{{ review.dimensions.portion }}</b></span>
      <span>卫生 <b class="num">{{ review.dimensions.hygiene }}</b></span>
    </div>

    <div v-if="review.reply" class="review__reply">
      <b>商家回复</b>
      <span>{{ review.reply }}</span>
    </div>

    <div v-if="showActions" class="review__actions">
      <button class="review__action" :class="{ 'is-on': review.liked }" @click="like">
        <svg viewBox="0 0 24 24" width="15" height="15" :fill="review.liked ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="1.8">
          <path d="M7 10v10H4V10h3Zm0 0 4-7a2.4 2.4 0 0 1 3.4 2.2L13.6 9H19a2 2 0 0 1 2 2.3l-1 6a2 2 0 0 1-2 1.7H7" stroke-linejoin="round" stroke-linecap="round" />
        </svg>
        <span class="num">{{ review.likes }}</span>
      </button>
      <button class="review__action" @click="report">
        <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8">
          <path d="M4 21V4h13l-2 4 2 4H4" stroke-linejoin="round" stroke-linecap="round" />
        </svg>
        举报
      </button>
      <span class="spacer"></span>
      <slot name="actions" />
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import { ElMessage } from 'element-plus'
import RatingStars from './RatingStars.vue'
import { likeReview, reportReview } from '@/api'
import { useUserStore } from '@/stores/user'

const props = defineProps({
  review: { type: Object, required: true },
  dishName: { type: String, default: '' },
  showDish: { type: Boolean, default: true },
  showActions: { type: Boolean, default: true },
  showDims: { type: Boolean, default: true }
})

const user = useUserStore()

const avatarColor = computed(() => {
  const palette = ['#F05423', '#4F7A5B', '#C19342', '#6B7FA3', '#A7596E', '#5C8374']
  const code = props.review.userName.charCodeAt(0) || 0
  return palette[code % palette.length]
})

async function like() {
  if (!user.isLogin) return ElMessage.warning('登录后才能点赞')
  const res = await likeReview(props.review.id)
  props.review.liked = res.liked
  props.review.likes += res.liked ? 1 : -1
}

function report() {
  if (!user.isLogin) return ElMessage.warning('登录后才能举报')
  reportReview(props.review.id, '内容不实')
  ElMessage.success('已提交举报，管理员会尽快处理')
}
</script>

<style scoped>
.review {
  padding: 22px 0;
  border-bottom: 1px solid var(--line);
}

.review:last-child {
  border-bottom: none;
}

.review__head {
  display: flex;
  gap: 12px;
}

.review__avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  flex-shrink: 0;
}

.review__who {
  min-width: 0;
}

.review__name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 600;
  flex-wrap: wrap;
}

.review__level {
  font-size: 10.5px;
  font-weight: 500;
  color: var(--ink-3);
  background: #f6f1e8;
  padding: 1px 8px;
  border-radius: 99px;
}

.review__status {
  font-size: 10.5px;
  padding: 1px 8px;
  border-radius: 99px;
  font-weight: 600;
}

.review__status.pending {
  background: var(--gold-soft);
  color: #96701f;
}

.review__status.rejected {
  background: #fdecec;
  color: var(--danger);
}

.review__sub {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--ink-4);
  flex-wrap: wrap;
}

.review__dish {
  color: var(--brand-deep);
  font-weight: 600;
}

.dot {
  color: var(--ink-4);
}

.review__content {
  margin: 12px 0 0 52px;
  font-size: 14px;
  line-height: 1.85;
  color: var(--ink-2);
  white-space: pre-wrap;
}

.review__images {
  display: flex;
  gap: 8px;
  margin: 12px 0 0 52px;
  flex-wrap: wrap;
}

.review__img {
  width: 96px;
  height: 96px;
  border-radius: 12px;
  overflow: hidden;
  cursor: zoom-in;
}

.review__dims {
  display: flex;
  gap: 8px;
  margin: 12px 0 0 52px;
  flex-wrap: wrap;
}

.review__dims span {
  font-size: 11.5px;
  color: var(--ink-3);
  background: #faf6ef;
  border: 1px solid var(--line);
  padding: 2px 9px;
  border-radius: 99px;
}

.review__dims b {
  color: var(--ink);
  font-weight: 700;
}

.review__reply {
  margin: 14px 0 0 52px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f9f6f0;
  border-left: 3px solid var(--sage);
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.75;
  display: flex;
  gap: 10px;
}

.review__reply b {
  color: var(--sage);
  flex-shrink: 0;
  font-weight: 600;
}

.review__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 14px 0 0 52px;
}

.review__action {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 28px;
  padding: 0 12px;
  border-radius: 99px;
  border: 1px solid var(--line);
  background: #fff;
  color: var(--ink-3);
  font-size: 12px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.review__action:hover {
  color: var(--ink);
  border-color: var(--line-strong);
}

.review__action.is-on {
  color: var(--brand);
  border-color: var(--brand-soft-2);
  background: var(--brand-soft);
}

@media (max-width: 640px) {
  .review__content,
  .review__images,
  .review__dims,
  .review__reply,
  .review__actions {
    margin-left: 0;
  }
}
</style>