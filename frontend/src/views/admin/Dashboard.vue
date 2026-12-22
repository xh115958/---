<template>
  <div class="admin-dash">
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
            <h3>评价量趋势</h3>
            <p>近 14 天全校新增评价数</p>
          </div>
          <span class="chip chip--brand">日均 {{ data.avgDaily ?? 0 }} 条</span>
        </div>
        <Chart :option="trendOption" height="272px" />
      </div>

      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>评分分布</h3>
            <p>全部 {{ data.kpis?.[2]?.value || '0' }} 条评价</p>
          </div>
        </div>
        <Chart :option="pieOption" height="272px" />
      </div>
    </div>

    <div class="grid grid--even">
      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>菜品热度排行</h3>
            <p>按热度指数（评分、评价数、收藏加权）</p>
          </div>
        </div>
        <Chart :option="hotOption" height="300px" />
      </div>

      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>各食堂满意度</h3>
            <p>口味 / 卫生 / 性价比 / 热度 / 好评率</p>
          </div>
        </div>
        <Chart :option="radarOption" height="300px" />
      </div>
    </div>

    <div class="notice">
      <div class="notice__icon">
        <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8">
          <path d="M12 8v5m0 3.5v.5" stroke-linecap="round" />
          <path d="M10.3 4.2 2.9 17a2 2 0 0 0 1.7 3h14.8a2 2 0 0 0 1.7-3L13.7 4.2a2 2 0 0 0-3.4 0Z" stroke-linejoin="round" />
        </svg>
      </div>
      <div class="notice__text">
        <b>有 {{ data.pending ?? 0 }} 条评价等待审核</b>
        <span>请及时处理待审核评价，涉及食品安全描述的建议优先人工核实后再决定是否展示。</span>
      </div>
      <router-link to="/admin/audit" class="btn btn--primary btn--sm">去处理</router-link>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import Chart from '@/components/Chart.vue'
import { getAdminOverview } from '@/api'

const data = ref({ kpis: [], pending: 0, avgDaily: 0, hotDishes: [], ratingDist: [], canteenSatisfaction: { indicators: [], series: [] }, trend: [] })

const AXIS_LABEL = { color: '#B9B0A3', fontSize: 11 }

const trendOption = computed(() => ({
  grid: { left: 40, right: 18, top: 22, bottom: 30 },
  tooltip: { trigger: 'axis' },
  xAxis: {
    type: 'category',
    data: data.value.trend.map((t) => t.date),
    axisLine: { lineStyle: { color: 'rgba(31,26,20,.1)' } },
    axisTick: { show: false },
    axisLabel: { ...AXIS_LABEL, interval: 1 }
  },
  yAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: 'rgba(31,26,20,.06)' } },
    axisLabel: AXIS_LABEL
  },
  series: [
    {
      type: 'line',
      smooth: true,
      symbolSize: 6,
      data: data.value.trend.map((t) => t.value),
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
            { offset: 0, color: 'rgba(240,84,35,.24)' },
            { offset: 1, color: 'rgba(240,84,35,0)' }
          ]
        }
      }
    }
  ]
}))

const pieOption = computed(() => ({
  tooltip: { trigger: 'item', formatter: '{b}：{c}%' },
  legend: {
    orient: 'vertical',
    right: 8,
    top: 'center',
    itemWidth: 8,
    itemHeight: 8,
    icon: 'circle',
    textStyle: { color: '#5C5347', fontSize: 11.5 }
  },
  series: [
    {
      type: 'pie',
      radius: ['52%', '76%'],
      center: ['36%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 4 },
      label: { show: false },
      data: data.value.ratingDist.map((d, i) => ({
        ...d,
        itemStyle: { color: ['#F05423', '#FF8A3D', '#FFC39C', '#C19342', '#E7DED1'][i] }
      }))
    }
  ]
}))

const hotOption = computed(() => {
  const list = [...data.value.hotDishes].reverse()
  return {
    grid: { left: 84, right: 40, top: 12, bottom: 8 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', show: false },
    yAxis: {
      type: 'category',
      data: list.map((d) => d.name),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: '#5C5347', fontSize: 12 }
    },
    series: [
      {
        type: 'bar',
        data: list.map((d) => d.value),
        barWidth: 14,
        itemStyle: {
          borderRadius: [0, 8, 8, 0],
          color: {
            type: 'linear',
            x: 0,
            y: 0,
            x2: 1,
            y2: 0,
            colorStops: [
              { offset: 0, color: '#FFC39C' },
              { offset: 1, color: '#F05423' }
            ]
          }
        },
        label: { show: true, position: 'right', color: '#8F8578', fontSize: 11 }
      }
    ]
  }
})

const radarOption = computed(() => {
  const sat = data.value.canteenSatisfaction || {}
  const indicators = sat.indicators?.length
    ? sat.indicators
    : ['口味', '卫生', '性价比', '热度', '好评率']
  const series = sat.series?.length ? sat.series : []
  return {
    tooltip: {},
    legend: {
      bottom: 0,
      itemWidth: 8,
      itemHeight: 8,
      icon: 'circle',
      textStyle: { color: '#5C5347', fontSize: 11 }
    },
    radar: {
      indicator: indicators.map((name) => ({ name, max: 100 })),
      radius: '62%',
      center: ['50%', '46%'],
      splitNumber: 4,
      axisName: { color: '#8F8578', fontSize: 11 },
      splitLine: { lineStyle: { color: 'rgba(31,26,20,.08)' } },
      splitArea: { areaStyle: { color: ['rgba(250,246,239,.5)', 'rgba(255,255,255,0)'] } },
      axisLine: { lineStyle: { color: 'rgba(31,26,20,.08)' } }
    },
    series: [
      {
        type: 'radar',
        symbolSize: 4,
        data: series.map((s, i) => ({
          name: s.name,
          value: s.values,
          lineStyle: { width: 2, color: ['#F05423', '#4F7A5B', '#C19342'][i % 3] },
          itemStyle: { color: ['#F05423', '#4F7A5B', '#C19342'][i % 3] },
          areaStyle: { opacity: 0.08, color: ['#F05423', '#4F7A5B', '#C19342'][i % 3] }
        }))
      }
    ]
  }
})

onMounted(async () => {
  data.value = await getAdminOverview()
})
</script>

<style scoped>
.admin-dash {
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
  right: -26px;
  top: -26px;
  width: 86px;
  height: 86px;
  border-radius: 50%;
  opacity: 0.1;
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
  grid-template-columns: 1.55fr 1fr;
  gap: 18px;
}

.grid--even {
  grid-template-columns: 1fr 1fr;
}

.panel {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 22px;
  padding: 22px 24px 12px;
}

.panel__head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 14px;
  margin-bottom: 10px;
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

.notice {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 18px 22px;
  border-radius: 20px;
  background: linear-gradient(120deg, #fff4ec, #fffaf5);
  border: 1px solid #ffe2d0;
  flex-wrap: wrap;
}

.notice__icon {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  background: #fff;
  color: var(--brand);
  box-shadow: var(--shadow-xs);
}

.notice__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.notice__text b {
  font-size: 13.5px;
}

.notice__text span {
  font-size: 12px;
  color: var(--ink-3);
}

.notice .btn {
  margin-left: auto;
}

@media (max-width: 1100px) {
  .kpis {
    grid-template-columns: repeat(2, 1fr);
  }
  .grid,
  .grid--even {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 560px) {
  .kpis {
    grid-template-columns: 1fr;
  }
  .notice .btn {
    margin-left: 0;
  }
}
</style>