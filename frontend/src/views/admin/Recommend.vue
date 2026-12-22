<template>
  <div class="rec">
    <div class="rec-head">
      <div>
        <h2>推荐效果评估</h2>
        <p>基于推荐曝光日志（recommend_log）与反馈埋点，统计各策略命中率、点击率与转化趋势</p>
      </div>
      <div class="rec-head__right">
        <el-select v-model="days" style="width: 120px" @change="load">
          <el-option label="近 7 天" :value="7" />
          <el-option label="近 14 天" :value="14" />
          <el-option label="近 30 天" :value="30" />
        </el-select>
        <button class="btn btn--sm" :disabled="loading" @click="load">{{ loading ? '加载中…' : '刷新数据' }}</button>
      </div>
    </div>

    <div class="rec-kpis">
      <div class="kpi">
        <span class="kpi__label">推荐曝光次数</span>
        <b class="kpi__value num">{{ data.impressionCount }}</b>
        <i class="kpi__hint">近 {{ days }} 天写入推荐日志的曝光量</i>
      </div>
      <div class="kpi kpi--brand">
        <span class="kpi__label">推荐点击次数</span>
        <b class="kpi__value num">{{ data.clickCount }}</b>
        <i class="kpi__hint">首页推荐卡片点击埋点</i>
      </div>
      <div class="kpi kpi--sage">
        <span class="kpi__label">整体点击率 CTR</span>
        <b class="kpi__value num">{{ data.ctr }}%</b>
        <i class="kpi__hint">点击次数 / 曝光次数</i>
      </div>
      <div class="kpi">
        <span class="kpi__label">明确反馈次数</span>
        <b class="kpi__value num">{{ data.feedbackCount }}</b>
        <i class="kpi__hint">其中「不喜欢」{{ data.dislikeCount }} 次</i>
      </div>
      <div class="kpi">
        <span class="kpi__label">覆盖用户数</span>
        <b class="kpi__value num">{{ data.userCount }}</b>
        <i class="kpi__hint">产生推荐曝光的登录用户</i>
      </div>
    </div>

    <div class="rec-grid">
      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>曝光与点击趋势</h3>
            <p>按天聚合，观察推荐策略上线后的点击变化</p>
          </div>
          <span class="chip">近 {{ days }} 天</span>
        </div>
        <Chart :option="trendOption" height="280px" />
      </div>

      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>各策略命中率（CTR）</h3>
            <p>内容画像 / 协同过滤 / 热门兜底 / 规则推荐</p>
          </div>
        </div>
        <Chart :option="strategyOption" height="280px" />
      </div>
    </div>

    <div class="rec-grid">
      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>策略明细</h3>
            <p>哪种推荐理由真正被同学点击</p>
          </div>
        </div>
        <el-table :data="data.strategies" style="width: 100%">
          <el-table-column label="推荐策略" min-width="130">
            <template #default="{ row }">
              <b>{{ STRATEGY_LABEL[row.strategy] || row.strategy }}</b>
            </template>
          </el-table-column>
          <el-table-column prop="impressions" label="曝光" width="80" align="right" />
          <el-table-column prop="clicks" label="点击" width="80" align="right" />
          <el-table-column label="CTR" width="150">
            <template #default="{ row }">
              <div class="ctr-cell">
                <div class="ctr-bar"><span :style="{ width: `${Math.min(100, Number(row.ctr) || 0)}%` }"></span></div>
                <b class="num">{{ row.ctr }}%</b>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="panel">
        <div class="panel__head">
          <div>
            <h3>推荐菜品 TOP 8</h3>
            <p>被推荐曝光最多且被点击的菜品</p>
          </div>
        </div>
        <el-table :data="data.topDishes" style="width: 100%">
          <el-table-column type="index" label="#" width="46" />
          <el-table-column prop="dishName" label="菜品" min-width="110" />
          <el-table-column prop="impressions" label="曝光" width="70" align="right" />
          <el-table-column prop="clicks" label="点击" width="70" align="right" />
          <el-table-column label="CTR" width="86" align="right">
            <template #default="{ row }">
              <b class="num">{{ row.ctr }}%</b>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <p class="rec-note">
      说明：CTR 为 0–100 的百分数；点击埋点来自登录用户在首页推荐卡片上的点击（POST /api/recommend/feedback，action=CLICK）。
      未登录用户的曝光计入热门兜底策略，不产生点击标记。
    </p>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import Chart from '@/components/Chart.vue'
import { getRecommendAnalytics } from '@/api'

const STRATEGY_LABEL = {
  CONTENT: '内容画像',
  CF: '协同过滤',
  HOT: '热门兜底',
  RULE: '规则推荐'
}

const days = ref(7)
const loading = ref(false)
const data = ref({
  impressionCount: 0,
  clickCount: 0,
  ctr: 0,
  feedbackCount: 0,
  dislikeCount: 0,
  userCount: 0,
  strategies: [],
  trend: [],
  topDishes: []
})

const AXIS_LABEL = { color: '#B9B0A3', fontSize: 11 }

async function load() {
  loading.value = true
  try {
    const res = await getRecommendAnalytics(days.value)
    data.value = {
      impressionCount: 0,
      clickCount: 0,
      ctr: 0,
      feedbackCount: 0,
      dislikeCount: 0,
      userCount: 0,
      strategies: [],
      trend: [],
      topDishes: [],
      ...(res || {})
    }
  } catch (e) {
    /* 请求层已提示 */
  } finally {
    loading.value = false
  }
}

const trendOption = computed(() => ({
  grid: { left: 42, right: 24, top: 42, bottom: 32 },
  tooltip: { trigger: 'axis' },
  legend: { top: 6, right: 10, itemWidth: 10, itemHeight: 10, textStyle: { color: '#5C5347', fontSize: 11.5 } },
  xAxis: {
    type: 'category',
    data: data.value.trend.map((t) => String(t.date || '').slice(5)),
    axisLine: { lineStyle: { color: 'rgba(31,26,20,.1)' } },
    axisTick: { show: false },
    axisLabel: AXIS_LABEL
  },
  yAxis: {
    type: 'value',
    minInterval: 1,
    splitLine: { lineStyle: { color: 'rgba(31,26,20,.06)' } },
    axisLabel: AXIS_LABEL
  },
  series: [
    {
      name: '曝光',
      type: 'line',
      smooth: true,
      symbolSize: 6,
      data: data.value.trend.map((t) => Number(t.impressions) || 0),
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
            { offset: 0, color: 'rgba(240,84,35,.22)' },
            { offset: 1, color: 'rgba(240,84,35,0)' }
          ]
        }
      }
    },
    {
      name: '点击',
      type: 'line',
      smooth: true,
      symbolSize: 6,
      data: data.value.trend.map((t) => Number(t.clicks) || 0),
      lineStyle: { width: 3, color: '#4F7A5B' },
      itemStyle: { color: '#fff', borderColor: '#4F7A5B', borderWidth: 2 }
    }
  ]
}))

const strategyOption = computed(() => ({
  grid: { left: 42, right: 24, top: 24, bottom: 32 },
  tooltip: { trigger: 'axis', formatter: (params) => `${params[0].name}<br/>点击率：${params[0].value}%` },
  xAxis: {
    type: 'category',
    data: data.value.strategies.map((s) => STRATEGY_LABEL[s.strategy] || s.strategy),
    axisLine: { lineStyle: { color: 'rgba(31,26,20,.1)' } },
    axisTick: { show: false },
    axisLabel: { ...AXIS_LABEL, interval: 0 }
  },
  yAxis: {
    type: 'value',
    max: 100,
    axisLabel: { ...AXIS_LABEL, formatter: '{value}%' },
    splitLine: { lineStyle: { color: 'rgba(31,26,20,.06)' } }
  },
  series: [
    {
      type: 'bar',
      barWidth: 34,
      data: data.value.strategies.map((s) => Number(s.ctr) || 0),
      label: { show: true, position: 'top', formatter: '{c}%', color: '#5C5347', fontSize: 11 },
      itemStyle: {
        borderRadius: [8, 8, 0, 0],
        color: {
          type: 'linear',
          x: 0,
          y: 0,
          x2: 0,
          y2: 1,
          colorStops: [
            { offset: 0, color: '#FF8A3D' },
            { offset: 1, color: '#F05423' }
          ]
        }
      }
    }
  ]
}))

onMounted(load)
</script>

<style scoped>
.rec {
  display: grid;
  gap: 16px;
}

.rec-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.rec-head h2 {
  font-size: 18px;
  font-weight: 800;
}

.rec-head p {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink-3);
}

.rec-head__right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rec-kpis {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 12px;
}

.kpi {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 14px 16px;
  display: grid;
  gap: 5px;
}

.kpi--brand {
  background: linear-gradient(140deg, #fff6ee, #fff);
  border-color: rgba(240, 84, 35, 0.22);
}

.kpi--sage {
  background: linear-gradient(140deg, #f2f8f2, #fff);
  border-color: rgba(79, 122, 91, 0.25);
}

.kpi__label {
  font-size: 11.5px;
  color: var(--ink-3);
}

.kpi__value {
  font-size: 25px;
  font-weight: 800;
  line-height: 1.2;
}

.kpi--brand .kpi__value {
  color: var(--brand-deep);
}

.kpi--sage .kpi__value {
  color: var(--sage);
}

.kpi__hint {
  font-style: normal;
  font-size: 10.5px;
  color: var(--ink-4);
}

.rec-grid {
  display: grid;
  grid-template-columns: 1.15fr 1fr;
  gap: 16px;
}

.panel {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: 18px 18px 12px;
}

.panel__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 8px;
}

.panel__head h3 {
  font-size: 14px;
  font-weight: 700;
}

.panel__head p {
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--ink-3);
}

.chip {
  font-size: 11px;
  padding: 4px 10px;
  border-radius: 99px;
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-weight: 600;
  white-space: nowrap;
}

.ctr-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ctr-bar {
  flex: 1;
  height: 6px;
  border-radius: 99px;
  background: #f2ebe0;
  overflow: hidden;
}

.ctr-bar span {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, #ff9a52, #f05423);
}

.rec-note {
  font-size: 11.5px;
  line-height: 1.75;
  color: var(--ink-3);
  padding: 12px 16px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.65);
  border: 1px dashed var(--line-strong);
}

@media (max-width: 1100px) {
  .rec-kpis {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .rec-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .rec-kpis {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>