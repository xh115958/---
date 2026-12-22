<template>
  <div class="profile">
    <div class="page">
      <!-- 个人信息卡 -->
      <div class="hero">
        <div class="hero__bg"></div>
        <div class="hero__content">
          <div class="hero__avatar" :style="{ background: user.info?.avatar || '#F05423' }">
            {{ user.initials }}
          </div>
          <div class="hero__who">
            <h1>{{ user.info?.nickname }}</h1>
            <div class="hero__meta">
              <span>{{ user.info?.college }}</span>
              <span class="dot">·</span>
              <span class="hero__level">{{ user.info?.level }}</span>
            </div>
          </div>
          <div class="hero__stats">
            <div><b class="num">{{ persona.reviews ?? 0 }}</b><span>累计评价</span></div>
            <div><b class="num">{{ favorite.count }}</b><span>想吃清单</span></div>
            <div><b class="num">{{ persona.points ?? 0 }}</b><span>美食积分</span></div>
          </div>
        </div>
      </div>

      <!-- Tab -->
      <div class="tabs">
        <button
          v-for="t in tabs"
          :key="t.key"
          class="tabs__btn"
          :class="{ 'tabs__btn--on': tab === t.key }"
          @click="switchTab(t.key)"
        >
          {{ t.label }}
        </button>
      </div>

      <!-- 口味画像 -->
      <div v-if="tab === 'persona'" class="persona">
        <div class="persona__card">
          <div class="card-head">
            <div>
              <h3>口味画像</h3>
              <p>基于你累计的 {{ persona.reviews ?? 0 }} 条评价与口味偏好计算</p>
            </div>
            <span class="chip chip--brand">根据评价实时更新</span>
          </div>
          <Chart :option="radarOption" height="320px" />
        </div>

        <div class="persona__side">
          <div class="side-card">
            <h4>你的口味关键词</h4>
            <div class="side-card__tags">
              <span v-for="t in persona.tags" :key="t" class="chip chip--brand">{{ t }}</span>
            </div>
            <p class="side-card__summary">{{ persona.summary }}</p>
          </div>

          <div class="side-card">
            <h4>近 7 天评价活跃度</h4>
            <Chart :option="activityOption" height="150px" />
          </div>

          <div class="side-card side-card--plain">
            <div class="kv">
              <span>累计获赞</span>
              <b>{{ persona.likesReceived ?? 0 }} 个</b>
            </div>
            <div class="kv">
              <span>人均预算</span>
              <b>{{ persona.budget }}</b>
            </div>
            <div class="kv">
              <span>平均打分</span>
              <b>{{ persona.avgScore || '—' }} 分</b>
            </div>
          </div>
        </div>
      </div>

      <!-- 想吃清单 -->
      <div v-else-if="tab === 'fav'">
        <div v-if="favorite.items.length" class="fav-grid">
          <DishCard v-for="d in favorite.items" :key="d.id" :dish="d" />
        </div>
        <EmptyState
          v-else
          title="清单还是空的"
          desc="在菜品卡片上点一下爱心，想吃的菜就会出现在这里。"
        >
          <router-link to="/dishes" class="btn btn--primary btn--sm" style="margin-top: 14px">去逛逛</router-link>
        </EmptyState>
      </div>

      <!-- 我的评价 -->
      <div v-else>
        <div v-if="myReviews.length" class="my-reviews">
          <ReviewItem
            v-for="r in myReviews"
            :key="r.id"
            :review="r"
            :show-dish="true"
            :show-actions="false"
            :dish-name="r.dishName"
          />
        </div>
        <EmptyState v-else title="还没有写过评价" desc="吃完顺手评一句，就能帮到后面排队的同学。" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Chart from '@/components/Chart.vue'
import DishCard from '@/components/DishCard.vue'
import ReviewItem from '@/components/ReviewItem.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getPersona } from '@/api'
import { useUserStore } from '@/stores/user'
import { useFavoriteStore } from '@/stores/favorite'

const route = useRoute()
const router = useRouter()
const user = useUserStore()
const favorite = useFavoriteStore()

const tab = ref(route.query.tab === 'fav' ? 'fav' : 'persona')
const persona = ref({ radar: [], tags: [], summary: '', monthly: [] })
const myReviews = ref([])

const tabs = [
  { key: 'persona', label: '口味画像' },
  { key: 'fav', label: '想吃清单' },
  { key: 'reviews', label: '我的评价' }
]

const radarPoints = computed(() => {
  if (persona.value.radar?.length) return persona.value.radar
  return ['辣度偏好', '清淡倾向', '肉食偏好', '性价比', '甜口', '尝鲜度'].map((key) => ({ key, value: 0 }))
})

const radarOption = computed(() => ({
  tooltip: { trigger: 'item' },
  radar: {
    indicator: radarPoints.value.map((i) => ({ name: i.key, max: 100 })),
    radius: '66%',
    splitNumber: 4,
    axisName: { color: '#8F8578', fontSize: 11 },
    splitLine: { lineStyle: { color: 'rgba(31,26,20,.08)' } },
    splitArea: { areaStyle: { color: ['rgba(250,246,239,.5)', 'rgba(255,255,255,0)'] } },
    axisLine: { lineStyle: { color: 'rgba(31,26,20,.08)' } }
  },
  series: [
    {
      type: 'radar',
      symbolSize: 5,
      data: [
        {
          value: radarPoints.value.map((i) => i.value),
          name: '口味画像',
          lineStyle: { color: '#F05423', width: 2 },
          itemStyle: { color: '#F05423' },
          areaStyle: {
            color: {
              type: 'radial',
              x: 0.5,
              y: 0.5,
              r: 0.8,
              colorStops: [
                { offset: 0, color: 'rgba(255,138,61,.35)' },
                { offset: 1, color: 'rgba(240,84,35,.08)' }
              ]
            }
          }
        }
      ]
    }
  ]
}))

const activityOption = computed(() => ({
  grid: { left: 0, right: 0, top: 12, bottom: 18 },
  xAxis: {
    type: 'category',
    data: ['周一', '周二', '周三', '周四', '周五', '周六', '周日'],
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: '#B9B0A3', fontSize: 10 }
  },
  yAxis: { type: 'value', show: false },
  series: [
    {
      type: 'bar',
      data: persona.value.monthly,
      barWidth: 12,
      itemStyle: {
        borderRadius: [6, 6, 0, 0],
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: '#FF8A3D' },
            { offset: 1, color: '#FFD9C0' }
          ]
        }
      }
    }
  ]
}))

function switchTab(key) {
  tab.value = key
  router.replace({ query: key === 'persona' ? {} : { tab: key } })
}

onMounted(async () => {
  await favorite.load()
  const data = await getPersona()
  persona.value = data
  myReviews.value = data.myReviews || []
  if (!favorite.items.length && favorite.ids.length) favorite.load(true)
})
</script>

<style scoped>
.profile {
  padding: 32px 0 40px;
}

.hero {
  position: relative;
  border-radius: 30px;
  overflow: hidden;
  background: linear-gradient(120deg, #2a2118 0%, #3a2a1c 55%, #241c14 100%);
  color: #fff;
}

.hero__bg {
  position: absolute;
  inset: 0;
  background: radial-gradient(600px 240px at 12% 0%, rgba(240, 84, 35, 0.4), transparent),
    radial-gradient(500px 200px at 88% 100%, rgba(193, 147, 66, 0.28), transparent);
}

.hero__content {
  position: relative;
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 34px 38px;
  flex-wrap: wrap;
}

.hero__avatar {
  width: 72px;
  height: 72px;
  border-radius: 24px;
  display: grid;
  place-items: center;
  font-size: 28px;
  font-weight: 800;
  color: #fff;
  box-shadow: 0 20px 34px -20px rgba(0, 0, 0, 0.9);
}

.hero__who h1 {
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.hero__meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 6px;
  font-size: 12.5px;
  color: rgba(255, 246, 235, 0.6);
}

.hero__level {
  color: #ffc09c;
  background: rgba(255, 138, 61, 0.16);
  padding: 2px 10px;
  border-radius: 99px;
}

.hero__stats {
  margin-left: auto;
  display: flex;
  gap: 40px;
}

.hero__stats b {
  display: block;
  font-size: 24px;
  font-weight: 800;
}

.hero__stats span {
  font-size: 11.5px;
  color: rgba(255, 246, 235, 0.55);
}

.tabs {
  display: flex;
  gap: 6px;
  margin: 26px 0 24px;
  padding: 5px;
  background: rgba(255, 255, 255, 0.6);
  border: 1px solid var(--line);
  border-radius: 99px;
  width: fit-content;
}

.tabs__btn {
  border: none;
  background: transparent;
  padding: 9px 20px;
  border-radius: 99px;
  font-size: 13.5px;
  color: var(--ink-3);
  cursor: pointer;
  font-family: inherit;
  transition: all 0.2s ease;
}

.tabs__btn--on {
  background: var(--ink);
  color: #fff;
  font-weight: 600;
}

.persona {
  display: grid;
  grid-template-columns: 1.25fr 1fr;
  gap: 22px;
  align-items: start;
}

.persona__card,
.side-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  padding: 24px 26px;
  box-shadow: var(--shadow-sm);
}

.card-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.card-head h3 {
  font-size: 18px;
  font-weight: 800;
}

.card-head p {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 4px;
}

.persona__side {
  display: grid;
  gap: 18px;
}

.side-card h4 {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-2);
  margin-bottom: 14px;
}

.side-card__tags {
  display: flex;
  gap: 7px;
  flex-wrap: wrap;
}

.side-card__summary {
  margin-top: 14px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--ink-2);
}

.side-card--plain {
  display: grid;
  gap: 12px;
}

.kv {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--line);
}

.kv:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.kv span {
  color: var(--ink-3);
}

.kv b {
  font-weight: 700;
}

.fav-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 22px;
}

.my-reviews {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  padding: 10px 28px;
  box-shadow: var(--shadow-sm);
}

@media (max-width: 1000px) {
  .persona {
    grid-template-columns: 1fr;
  }
  .fav-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .hero__content {
    padding: 24px 22px;
  }
  .hero__stats {
    margin-left: 0;
    width: 100%;
    gap: 24px;
    padding-top: 16px;
    border-top: 1px solid rgba(255, 255, 255, 0.12);
  }
  .fav-grid {
    grid-template-columns: 1fr;
  }
  .my-reviews {
    padding: 6px 16px;
  }
}
</style>