<template>
  <div class="detail">
    <div class="page">
      <button class="back" @click="router.back()">
        <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
          <path d="M19 12H5m6 6-6-6 6-6" stroke-linecap="round" stroke-linejoin="round" />
        </svg>
        返回
      </button>

      <div v-if="loading" class="detail__skeleton">
        <div class="skeleton" style="aspect-ratio: 4/3; border-radius: 28px"></div>
        <div class="stack" style="gap: 14px">
          <div class="skeleton" style="height: 40px; width: 60%"></div>
          <div class="skeleton" style="height: 20px; width: 40%"></div>
          <div class="skeleton" style="height: 90px"></div>
          <div class="skeleton" style="height: 44px; width: 70%"></div>
        </div>
      </div>

      <template v-else-if="dish.id">
        <div class="detail__top">
          <div class="detail__media">
            <img :src="dish.image" :alt="dish.name" />
            <button class="media__fav" :class="{ 'is-on': isFav }" @click="toggleFav">
              <svg viewBox="0 0 24 24" width="17" height="17" :fill="isFav ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="1.9">
                <path d="M12 20s-7.2-4.4-9-9a4.8 4.8 0 0 1 9-2.6A4.8 4.8 0 0 1 21 11c-1.8 4.6-9 9-9 9Z" stroke-linejoin="round" />
              </svg>
              {{ isFav ? '已加入想吃' : '加入想吃' }}
            </button>
            <div class="media__badge">
              <b class="num">{{ dish.saleCount }}</b>
              <span>热度</span>
            </div>
          </div>

          <div class="detail__info">
            <div class="info__crumb">{{ crumb }}</div>
            <h1 class="info__name">
              {{ dish.name }}
              <span v-if="dish.isNew" class="chip chip--sage">新品</span>
            </h1>

            <div class="info__rating">
              <b class="num">{{ dish.rating.toFixed(1) }}</b>
              <div>
                <RatingStars :value="dish.rating" :size="15" />
                <span class="info__rating-count">{{ dish.reviewCount }} 条真实评价</span>
              </div>
            </div>

            <div class="info__price">
              <span class="cur">¥</span>
              <b class="num">{{ dish.price }}</b>
              <span class="tip">食堂价 · 支持校园卡</span>
            </div>

            <p class="info__desc">{{ dish.desc }}</p>

            <div class="info__tags">
              <span v-for="t in dish.tags" :key="t" class="chip">{{ t }}</span>
              <span v-if="dish.spicy" class="chip chip--brand">辣度 {{ dish.spicy }}/5</span>
            </div>

            <div class="dims">
              <div v-for="d in dimensionList" :key="d.label" class="dim">
                <span class="dim__label">{{ d.label }}</span>
                <span class="dim__track"><i :style="{ width: d.value * 20 + '%', background: d.color }"></i></span>
                <b class="num">{{ d.value.toFixed(1) }}</b>
              </div>
            </div>

            <div class="info__actions">
              <button class="btn btn--primary" @click="openReview">写一条评价</button>
              <button class="btn btn--ghost" @click="toggleFav">
                <svg viewBox="0 0 24 24" width="15" height="15" :fill="isFav ? 'currentColor' : 'none'" stroke="currentColor" stroke-width="1.9">
                  <path d="M12 20s-7.2-4.4-9-9a4.8 4.8 0 0 1 9-2.6A4.8 4.8 0 0 1 21 11c-1.8 4.6-9 9-9 9Z" stroke-linejoin="round" />
                </svg>
                {{ isFav ? '已在清单' : '想吃' }}
              </button>
              <div class="info__metas">
                <span><b class="num">{{ dish.favoriteCount ?? 0 }}</b> 人想吃</span>
                <span>·</span>
                <span><b class="num">{{ dish.reviewCount ?? 0 }}</b> 条评价</span>
              </div>
            </div>
          </div>
        </div>

        <div v-if="dish.recommend" class="reason">
          <div class="reason__icon">
            <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.7">
              <path d="M12 3v3m0 12v3M3 12h3m12 0h3M5.6 5.6l2.1 2.1m8.6 8.6 2.1 2.1m0-12.8-2.1 2.1m-8.6 8.6-2.1 2.1" stroke-linecap="round" />
            </svg>
          </div>
          <div>
            <b>为什么推荐给你</b>
            <span>{{ dish.recommend }}</span>
          </div>
          <span class="reason__tag">可解释推荐</span>
        </div>

        <!-- 评价区 -->
        <div class="reviews">
          <div class="reviews__head">
            <div>
              <h2 class="reviews__title">同学评价</h2>
              <p class="reviews__sub">只有完成就餐的同学才能评价，内容经管理员审核后展示。</p>
            </div>
            <div class="reviews__summary">
              <div class="summary__score">
                <b class="num">{{ dish.rating.toFixed(1) }}</b>
                <RatingStars :value="dish.rating" :size="12" />
              </div>
              <div class="summary__bars">
                <div v-for="row in ratingRows" :key="row.star" class="summary__row">
                  <span>{{ row.star }} 星</span>
                  <i><em :style="{ width: row.pct + '%' }"></em></i>
                  <b class="num">{{ row.pct }}%</b>
                </div>
              </div>
            </div>
          </div>

          <div class="reviews__tabs">
            <button
              v-for="t in tabs"
              :key="t.key"
              class="tab"
              :class="{ 'tab--on': activeTab === t.key }"
              @click="activeTab = t.key"
            >
              {{ t.label }}
            </button>
            <span class="spacer"></span>
            <button class="btn btn--ghost btn--sm" @click="openReview">写评价</button>
          </div>

          <div v-if="filteredReviews.length" class="reviews__list">
            <ReviewItem
              v-for="r in filteredReviews"
              :key="r.id"
              :review="r"
              :show-dish="false"
            />
          </div>
          <EmptyState
            v-else
            title="还没有这类评价"
            desc="成为第一个分享这道菜的人，你的评价会帮到很多同学。"
          />
        </div>

        <!-- 相关推荐 -->
        <div class="related">
          <SectionHead eyebrow="You may also like" title="相似菜品推荐" />
          <div class="related__grid">
            <DishCard v-for="d in dish.related" :key="d.id" :dish="d" />
          </div>
        </div>
      </template>
    </div>

    <!-- 写评价 -->
    <el-dialog v-model="reviewVisible" title="写一条真实评价" width="520px" align-center>
      <div class="form">
        <div class="form__row">
          <span class="form__label">总体评分</span>
          <el-rate v-model="form.rating" size="large" />
        </div>
        <div class="form__grid">
          <div v-for="d in formDims" :key="d.key" class="form__cell">
            <span>{{ d.label }}</span>
            <el-rate v-model="form.dimensions[d.key]" :max="5" />
          </div>
        </div>
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="5"
          maxlength="200"
          show-word-limit
          placeholder="说说口味、性价比和卫生，给后面的同学一些参考……"
        />
        <p class="form__tip">提交后需管理员审核，通常 24 小时内展示。</p>
      </div>
      <template #footer>
        <button class="btn btn--ghost" @click="reviewVisible = false">取消</button>
        <button class="btn btn--primary" :disabled="submitting" @click="submitReview">
          {{ submitting ? '提交中…' : '提交评价' }}
        </button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import RatingStars from '@/components/RatingStars.vue'
import ReviewItem from '@/components/ReviewItem.vue'
import DishCard from '@/components/DishCard.vue'
import SectionHead from '@/components/SectionHead.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getDish, getReviews, addReview } from '@/api'
import { useFavoriteStore } from '@/stores/favorite'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const favorite = useFavoriteStore()
const user = useUserStore()

const dish = ref({})
const reviews = ref([])
const loading = ref(true)
const activeTab = ref('all')
const reviewVisible = ref(false)
const submitting = ref(false)

const tabs = [
  { key: 'all', label: '全部' },
  { key: 'image', label: '有图' },
  { key: 'good', label: '好评' },
  { key: 'bad', label: '待改进' }
]

const form = reactive({
  rating: 5,
  dimensions: { taste: 5, portion: 5, hygiene: 5 },
  content: ''
})

const formDims = [
  { key: 'taste', label: '口味' },
  { key: 'portion', label: '性价比' },
  { key: 'hygiene', label: '卫生' }
]

const crumb = computed(() =>
  [dish.value.canteenName, dish.value.floor, dish.value.window].filter(Boolean).join(' · ') || '校园食堂'
)

const isFav = computed(() => favorite.has(dish.value.id))

const dimensionList = computed(() => {
  const d = dish.value.dimensions || {}
  return [
    { label: '口味', value: d.taste || 0, color: 'linear-gradient(90deg,#ffb98d,#f05423)' },
    { label: '性价比', value: d.portion || 0, color: 'linear-gradient(90deg,#ffd89b,#c19342)' },
    { label: '卫生', value: d.hygiene || 0, color: 'linear-gradient(90deg,#a8d6b6,#4f7a5b)' }
  ]
})

const ratingRows = computed(() => {
  // 依据平均分反推一个各星级占比都比较合理、且总和为 100% 的分布
  const r = Math.min(5, Math.max(3.2, dish.value.rating || 4.5))
  const low = Math.max(4, Math.round((5 - r) * 20))
  const p1 = Math.round(low * 0.2)
  const p2 = Math.round(low * 0.3)
  const p3 = low - p1 - p2
  const lowSum = p1 + 2 * p2 + 3 * p3
  const high = 100 - low
  const avgHigh = (100 * r - lowSum) / high
  const p5 = Math.min(high, Math.max(0, Math.round((avgHigh - 4) * high)))
  const p4 = Math.max(3, high - p5)
  return [
    { star: 5, pct: 100 - p4 - p3 - p2 - p1 },
    { star: 4, pct: p4 },
    { star: 3, pct: p3 },
    { star: 2, pct: p2 },
    { star: 1, pct: p1 }
  ]
})

const filteredReviews = computed(() => {
  if (activeTab.value === 'image') return reviews.value.filter((r) => r.images?.length)
  if (activeTab.value === 'good') return reviews.value.filter((r) => r.rating >= 4)
  if (activeTab.value === 'bad') return reviews.value.filter((r) => r.rating <= 3)
  return reviews.value
})

async function load() {
  loading.value = true
  try {
    const [detail, reviewRes] = await Promise.all([
      getDish(route.params.id),
      getReviews({ dishId: route.params.id, page: 1, size: 20 })
    ])
    dish.value = detail
    reviews.value = reviewRes.list
    favorite.load()
  } finally {
    loading.value = false
  }
}

async function toggleFav() {
  if (!dish.value.id) return
  await favorite.toggle(dish.value)
}

function openReview() {
  if (!user.isLogin) {
    ElMessage.warning('登录后才能发表评价')
    return router.push({ name: 'login', query: { redirect: route.fullPath } })
  }
  reviewVisible.value = true
}

async function submitReview() {
  if (!form.content.trim()) return ElMessage.warning('写几句真实感受吧')
  if (!form.rating) return ElMessage.warning('请先给出总体评分')
  submitting.value = true
  try {
    await addReview({
      dishId: dish.value.id,
      rating: form.rating,
      dimensions: { ...form.dimensions },
      content: form.content.trim()
    })
    reviewVisible.value = false
    form.content = ''
    ElMessage.success('评价已提交，审核通过后展示')
  } finally {
    submitting.value = false
  }
}

watch(() => route.params.id, load)

onMounted(load)
</script>

<style scoped>
.detail {
  padding: 28px 0 40px;
}

.back {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 34px;
  padding: 0 14px;
  border-radius: 99px;
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.7);
  color: var(--ink-2);
  font-size: 12.5px;
  cursor: pointer;
  font-family: inherit;
  margin-bottom: 20px;
  transition: all 0.18s ease;
}

.back:hover {
  color: var(--ink);
  background: #fff;
}

.detail__skeleton {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 44px;
}

.detail__top {
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  gap: 44px;
  align-items: start;
}

.detail__media {
  position: relative;
  border-radius: 28px;
  overflow: hidden;
  border: 5px solid #fff;
  box-shadow: 0 40px 70px -46px rgba(31, 26, 20, 0.8);
  aspect-ratio: 4 / 3.2;
}

.detail__media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.media__fav {
  position: absolute;
  left: 16px;
  top: 16px;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  height: 36px;
  padding: 0 14px;
  border-radius: 99px;
  border: none;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  color: var(--ink-2);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.media__fav:hover,
.media__fav.is-on {
  color: var(--brand);
}

.media__badge {
  position: absolute;
  right: 16px;
  bottom: 16px;
  padding: 8px 14px;
  border-radius: 14px;
  background: rgba(31, 26, 20, 0.72);
  backdrop-filter: blur(8px);
  color: #fff;
  text-align: center;
  line-height: 1.2;
}

.media__badge b {
  font-size: 18px;
  font-weight: 800;
}

.media__badge span {
  display: block;
  font-size: 10px;
  opacity: 0.7;
  margin-top: 2px;
}

.detail__info {
  padding-top: 8px;
}

.info__crumb {
  font-size: 12px;
  color: var(--ink-3);
  letter-spacing: 0.02em;
}

.info__name {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: clamp(30px, 3.4vw, 42px);
  font-weight: 800;
  letter-spacing: -0.03em;
  margin-top: 8px;
  flex-wrap: wrap;
}

.info__rating {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 14px;
}

.info__rating > b {
  font-size: 34px;
  font-weight: 800;
  line-height: 1;
  color: var(--brand-deep);
}

.info__rating-count {
  display: block;
  font-size: 11.5px;
  color: var(--ink-3);
  margin-top: 4px;
}

.info__price {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-top: 16px;
}

.info__price .cur {
  font-size: 16px;
  color: var(--brand-deep);
  font-weight: 600;
}

.info__price b {
  font-size: 32px;
  font-weight: 800;
  color: var(--brand-deep);
  line-height: 1;
}

.info__price .tip {
  font-size: 11.5px;
  color: var(--ink-3);
  margin-left: 8px;
}

.info__desc {
  margin-top: 16px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--ink-2);
}

.info__tags {
  display: flex;
  gap: 7px;
  margin-top: 16px;
  flex-wrap: wrap;
}

.dims {
  display: grid;
  gap: 9px;
  margin-top: 20px;
  padding: 16px 18px;
  border-radius: 18px;
  background: #fff;
  border: 1px solid var(--line);
}

.dim {
  display: grid;
  grid-template-columns: 34px 1fr 30px;
  align-items: center;
  gap: 10px;
}

.dim__label {
  font-size: 12px;
  color: var(--ink-3);
}

.dim__track {
  height: 6px;
  border-radius: 99px;
  background: #f1eae0;
  overflow: hidden;
}

.dim__track i {
  display: block;
  height: 100%;
  border-radius: 99px;
}

.dim b {
  font-size: 12.5px;
  text-align: right;
}

.info__actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 22px;
  flex-wrap: wrap;
}

.info__metas {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  color: var(--ink-3);
  margin-left: auto;
}

.info__metas b {
  color: var(--ink);
  font-weight: 700;
}

/* 推荐理由 */
.reason {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 34px;
  padding: 18px 22px;
  border-radius: 20px;
  background: linear-gradient(120deg, #fff4ec, #fff9f4);
  border: 1px solid #ffe2d0;
}

.reason__icon {
  width: 40px;
  height: 40px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  background: #fff;
  color: var(--brand);
  box-shadow: var(--shadow-xs);
  flex-shrink: 0;
}

.reason b {
  display: block;
  font-size: 13px;
  color: #9a4a24;
}

.reason span {
  font-size: 13px;
  color: var(--ink-2);
}

.reason__tag {
  margin-left: auto;
  font-size: 11px;
  color: var(--brand-deep);
  border: 1px solid #ffd6bf;
  padding: 3px 10px;
  border-radius: 99px;
  white-space: nowrap;
}

/* 评价 */
.reviews {
  margin-top: 52px;
  padding: 30px 32px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
}

.reviews__head {
  display: flex;
  justify-content: space-between;
  gap: 40px;
  flex-wrap: wrap;
}

.reviews__title {
  font-size: 22px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.reviews__sub {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--ink-3);
}

.reviews__summary {
  display: flex;
  gap: 22px;
  align-items: center;
  padding: 14px 20px;
  border-radius: 16px;
  background: #faf6ef;
}

.summary__score {
  text-align: center;
}

.summary__score b {
  display: block;
  font-size: 30px;
  font-weight: 800;
  line-height: 1.1;
}

.summary__bars {
  display: grid;
  gap: 5px;
  min-width: 168px;
}

.summary__row {
  display: grid;
  grid-template-columns: 28px 1fr 34px;
  align-items: center;
  gap: 8px;
  font-size: 10.5px;
  color: var(--ink-3);
}

.summary__row i {
  height: 5px;
  border-radius: 99px;
  background: #ece3d7;
  overflow: hidden;
}

.summary__row em {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, #ffc39c, #f05423);
}

.summary__row b {
  text-align: right;
  color: var(--ink-2);
}

.reviews__tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  margin-top: 22px;
  padding-bottom: 6px;
  border-bottom: 1px solid var(--line);
}

.tab {
  border: none;
  background: transparent;
  padding: 8px 14px;
  border-radius: 99px;
  font-size: 13px;
  color: var(--ink-3);
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.tab:hover {
  color: var(--ink);
}

.tab--on {
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-weight: 600;
}

.reviews__list {
  margin-top: 4px;
}

/* 相关 */
.related {
  margin-top: 56px;
}

.related__grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 20px;
}

/* 表单 */
.form {
  display: grid;
  gap: 18px;
}

.form__row {
  display: flex;
  align-items: center;
  gap: 16px;
}

.form__label {
  font-size: 13.5px;
  font-weight: 600;
}

.form__grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  padding: 14px 16px;
  border-radius: 14px;
  background: #faf6ef;
}

.form__cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.form__cell span {
  font-size: 12px;
  color: var(--ink-3);
}

.form__tip {
  font-size: 11.5px;
  color: var(--ink-4);
}

.el-dialog .btn {
  height: 40px;
}

@media (max-width: 1000px) {
  .detail__top,
  .detail__skeleton {
    grid-template-columns: 1fr;
    gap: 26px;
  }
  .related__grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .reviews {
    padding: 22px 18px;
  }
}

@media (max-width: 640px) {
  .reviews__summary {
    width: 100%;
  }
  .info__metas {
    margin-left: 0;
  }
  .form__grid {
    grid-template-columns: 1fr 1fr;
  }
}
</style>