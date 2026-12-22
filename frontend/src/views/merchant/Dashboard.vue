<template>
  <div class="dash">
    <div class="kpis">
      <div v-for="k in data.kpis" :key="k.label" class="kpi" :class="`kpi--${k.tone}`">
        <span class="kpi__label">{{ k.label }}</span>
        <div class="kpi__value num">{{ k.value }}</div>
        <span class="kpi__delta">{{ k.delta }}</span>
      </div>
    </div>

    <div class="grid">
      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>好评率趋势</h3>
            <p>近 7 天 · 按当日已通过审核的评价计算</p>
          </div>
          <span class="chip chip--sage">实时统计</span>
        </div>
        <Chart :option="trendOption" height="280px" />
      </div>

      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>评价关键词</h3>
            <p>根据本店评价文本自动统计出现次数</p>
          </div>
        </div>
        <div v-if="data.keywords.length" class="words">
          <div v-for="w in data.keywords" :key="w.word" class="word">
            <div class="word__row">
              <span>{{ w.word }}</span>
              <b class="num">{{ w.count }}</b>
            </div>
            <div class="word__bar">
              <i :style="{ width: Math.round((w.count / maxWord) * 100) + '%' }"></i>
            </div>
          </div>
        </div>
        <p v-else class="panel__link" style="padding: 12px 0">暂时还没有评价文本数据</p>
      </div>
    </div>

    <div class="grid grid--2">
      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>本店热销菜品</h3>
            <p>按评价数与口碑排序</p>
          </div>
          <router-link to="/merchant/dishes" class="panel__link">管理菜品 →</router-link>
        </div>
        <div class="hot">
          <div v-for="(d, i) in hotDishes" :key="d.name" class="hot__item">
            <span class="hot__index num">0{{ i + 1 }}</span>
            <b>{{ d.name }}</b>
            <RatingStars :value="d.rating" :size="11" show-value />
            <span class="hot__count num">{{ d.count }} 条评价</span>
          </div>
        </div>
      </div>

      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>待处理评价</h3>
            <p>建议 24 小时内回复</p>
          </div>
          <router-link to="/merchant/reviews" class="panel__link">全部评价 →</router-link>
        </div>
        <div class="pending">
          <div v-for="r in pendingReviews" :key="r.id" class="pending__item">
            <div class="pending__head">
              <span class="pending__avatar">{{ r.userName.slice(0, 1) }}</span>
              <b>{{ r.userName }}</b>
              <RatingStars :value="r.rating" :size="10" />
              <span class="pending__dish">{{ r.dishName }}</span>
              <span class="pending__time">{{ r.time }}</span>
            </div>
            <p>{{ r.content }}</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import Chart from '@/components/Chart.vue'
import RatingStars from '@/components/RatingStars.vue'
import { getMerchantOverview } from '@/api'

const data = ref({ kpis: [], trend: [], keywords: [], hotDishes: [], reviews: [] })

const maxWord = computed(() => Math.max(...data.value.keywords.map((w) => w.count), 1))

const pendingReviews = computed(() =>
  (data.value.reviews || []).filter((r) => !r.reply).slice(0, 3)
)

const hotDishes = computed(() =>
  [...(data.value.hotDishes || [])].sort((a, b) => b.count - a.count)
)

const trendOption = computed(() => ({
  grid: { left: 38, right: 16, top: 20, bottom: 30 },
  tooltip: { trigger: 'axis', valueFormatter: (v) => v + '%' },
  xAxis: {
    type: 'category',
    data: data.value.trend.map((t) => t.date),
    axisLine: { lineStyle: { color: 'rgba(31,26,20,.1)' } },
    axisTick: { show: false },
    axisLabel: { color: '#B9B0A3', fontSize: 11 }
  },
  yAxis: {
    type: 'value',
    min: 0,
    max: 100,
    splitLine: { lineStyle: { color: 'rgba(31,26,20,.06)' } },
    axisLabel: { color: '#B9B0A3', fontSize: 11, formatter: '{value}%' }
  },
  series: [
    {
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 7,
      data: data.value.trend.map((t) => t.rate),
      lineStyle: { width: 3, color: '#F05423' },
      itemStyle: { color: '#fff', borderColor: '#F05423', borderWidth: 2 },
      areaStyle: {
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(240,84,35,.26)' },
            { offset: 1, color: 'rgba(240,84,35,0)' }
          ]
        }
      }
    }
  ]
}))

onMounted(async () => {
  data.value = await getMerchantOverview()
})
</script>

<style scoped>
.dash {
  display: grid;
  gap: 18px;
}

.kpis {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.kpi {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 20px;
  padding: 20px 22px;
  position: relative;
  overflow: hidden;
}

.kpi::after {
  content: '';
  position: absolute;
  right: -30px;
  top: -30px;
  width: 90px;
  height: 90px;
  border-radius: 50%;
  opacity: 0.12;
  background: var(--brand);
}

.kpi--sage::after {
  background: var(--sage);
}
.kpi--gold::after {
  background: var(--gold);
}
.kpi--ink::after {
  background: var(--ink);
}

.kpi__label {
  font-size: 12px;
  color: var(--ink-3);
}

.kpi__value {
  font-size: 30px;
  font-weight: 800;
  letter-spacing: -0.02em;
  margin: 6px 0 4px;
}

.kpi--brand .kpi__value {
  color: var(--brand-deep);
}
.kpi--sage .kpi__value {
  color: var(--sage);
}
.kpi--gold .kpi__value {
  color: #9a7128;
}

.kpi__delta {
  font-size: 11.5px;
  color: var(--ink-4);
}

.grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 18px;
  align-items: start;
}

.grid--2 {
  grid-template-columns: 1fr 1fr;
}

.panel {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 22px;
  padding: 22px 24px;
}

.panel__head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 14px;
  margin-bottom: 14px;
}

.panel__head h3 {
  font-size: 15.5px;
  font-weight: 700;
}

.panel__head p {
  font-size: 11.5px;
  color: var(--ink-4);
  margin-top: 3px;
}

.panel__link {
  font-size: 12px;
  color: var(--brand-deep);
  white-space: nowrap;
}

.words {
  display: grid;
  gap: 14px;
}

.word__row {
  display: flex;
  justify-content: space-between;
  font-size: 12.5px;
  color: var(--ink-2);
  margin-bottom: 6px;
}

.word__row b {
  color: var(--ink-3);
  font-weight: 600;
}

.word__bar {
  height: 6px;
  border-radius: 99px;
  background: #f4ede3;
  overflow: hidden;
}

.word__bar i {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, #ffc39c, #f05423);
}

.hot {
  display: grid;
  gap: 10px;
}

.hot__item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #faf7f1;
}

.hot__index {
  font-size: 12px;
  font-weight: 800;
  color: var(--ink-4);
}

.hot__item b {
  font-size: 13.5px;
  font-weight: 600;
  min-width: 90px;
}

.hot__count {
  margin-left: auto;
  font-size: 12.5px;
  color: var(--brand-deep);
  font-weight: 700;
}

.pending {
  display: grid;
  gap: 12px;
}

.pending__item {
  padding: 12px 14px;
  border-radius: 14px;
  border: 1px solid var(--line);
}

.pending__head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  flex-wrap: wrap;
}

.pending__avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-size: 11px;
  font-weight: 700;
}

.pending__dish {
  font-size: 11px;
  color: var(--brand-deep);
  background: var(--brand-soft);
  padding: 1px 8px;
  border-radius: 99px;
}

.pending__time {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink-4);
}

.pending__item p {
  margin-top: 8px;
  font-size: 12.5px;
  color: var(--ink-2);
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

@media (max-width: 1100px) {
  .kpis {
    grid-template-columns: repeat(2, 1fr);
  }
  .grid,
  .grid--2 {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .kpis {
    grid-template-columns: 1fr;
  }
}
</style>