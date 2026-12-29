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

      <!-- 美食积分 -->
      <div v-else-if="tab === 'points'" class="points">
        <div class="points__grid">
          <section class="points-card points-card--hero">
            <div class="points-hero__top">
              <div>
                <p class="points-hero__label">我的美食积分</p>
                <div class="points-hero__num">{{ points.balance ?? 0 }}<span>分</span></div>
              </div>
              <span class="chip chip--brand">Lv{{ points.level ?? 1 }} · {{ points.levelName || '新手食客' }}</span>
            </div>
            <div class="points-progress">
              <div class="points-progress__bar">
                <i :style="{ width: (points.levelProgress ?? 0) + '%' }"></i>
              </div>
              <p v-if="points.nextLevelName">
                当前进度 {{ points.levelProgress ?? 0 }}%，再获得
                {{ Math.max(0, (points.nextLevelAt ?? 0) - (points.totalEarned ?? 0)) }} 分升级为「{{ points.nextLevelName }}」
              </p>
              <p v-else>已达到最高等级「{{ points.levelName }}」，感谢你为校园美食做出的贡献。</p>
            </div>
            <div class="points-hero__stats">
              <div><b>{{ points.totalEarned ?? 0 }}</b><span>累计获得</span></div>
              <div><b>{{ points.totalSpent ?? 0 }}</b><span>累计消耗</span></div>
              <div><b>{{ redemptions.total }}</b><span>兑换次数</span></div>
            </div>
          </section>

          <section class="points-card">
            <div class="card-head">
              <div>
                <h3>积分规则</h3>
                <p>写评价、获点赞、参与治理都能赚积分</p>
              </div>
            </div>
            <ul class="rules">
              <li v-for="r in rules" :key="r.code">
                <div>
                  <b>{{ r.title }}</b>
                  <span>{{ r.description }}</span>
                </div>
                <em>{{ r.reward }}</em>
              </li>
            </ul>
          </section>
        </div>

        <section class="points-card">
          <div class="card-head">
            <div>
              <h3>积分商城</h3>
              <p>用积分兑换食堂权益，兑换成功后生成核销码</p>
            </div>
            <span class="chip chip--ghost">当前可用 {{ points.balance ?? 0 }} 分</span>
          </div>
          <div v-if="rewards.length" class="rewards">
            <div v-for="r in rewards" :key="r.id" class="reward" :class="{ 'reward--off': !r.affordable }">
              <div class="reward__type">{{ rewardTypeText[r.rewardType] || '权益' }}</div>
              <h4>{{ r.name }}</h4>
              <p>{{ r.description }}</p>
              <div class="reward__foot">
                <b>{{ r.costPoints }}<span> 分</span></b>
                <button
                  class="btn btn--primary btn--sm"
                  :disabled="!r.affordable || redeemingId === r.id"
                  @click="handleRedeem(r)"
                >
                  {{ redeemingId === r.id ? '兑换中…' : r.affordable ? '立即兑换' : '积分不足' }}
                </button>
              </div>
              <span v-if="r.stock >= 0" class="reward__stock">剩余 {{ r.stock }} 份</span>
            </div>
          </div>
          <p v-else class="muted">积分商城暂未上架权益。</p>
        </section>

        <div class="points__grid points__grid--bottom">
          <section class="points-card">
            <div class="card-head">
              <div>
                <h3>积分明细</h3>
                <p>每一笔获得与消耗都可追溯</p>
              </div>
            </div>
            <ul v-if="ledger.length" class="ledger">
              <li v-for="l in ledger" :key="l.id">
                <div class="ledger__main">
                  <b>{{ l.description || l.bizTypeName }}</b>
                  <span>{{ l.bizTypeName }} · {{ formatTime(l.createTime) }}</span>
                </div>
                <div class="ledger__side">
                  <b :class="l.changeAmount > 0 ? 'plus' : l.changeAmount < 0 ? 'minus' : 'zero'">
                    {{ l.changeAmount > 0 ? '+' : '' }}{{ l.changeAmount }}
                  </b>
                  <span>余额 {{ l.balanceAfter }}</span>
                </div>
              </li>
            </ul>
            <EmptyState v-else title="还没有积分记录" desc="发表评价并通过审核，就能拿到第一笔积分。" />
            <div v-if="ledgerTotal > ledger.length" class="ledger__more">
              <button class="btn btn--ghost btn--sm" @click="loadMoreLedger">
                加载更多（{{ ledger.length }}/{{ ledgerTotal }}）
              </button>
            </div>
          </section>

          <div class="points__side">
            <section class="points-card">
              <div class="card-head">
                <div><h3>我的兑换</h3><p>凭兑换码到食堂服务台核销</p></div>
              </div>
              <ul v-if="redemptions.records.length" class="exchange">
                <li v-for="r in redemptions.records" :key="r.id">
                  <div>
                    <b>{{ r.rewardName }}</b>
                    <span>-{{ r.costPoints }} 分 · {{ formatTime(r.createTime) }}</span>
                  </div>
                  <code>{{ r.redeemCode }}</code>
                </li>
              </ul>
              <EmptyState v-else title="还没有兑换记录" desc="积分攒够后，可以在上方积分商城兑换权益。" />
            </section>

            <section class="points-card">
              <div class="card-head">
                <div><h3>美食达人榜</h3><p>按累计获得积分排名</p></div>
              </div>
              <ul v-if="leaderboard.length" class="rank">
                <li v-for="u in leaderboard" :key="u.rank" :class="{ 'rank--me': u.me }">
                  <span class="rank__no">{{ u.rank }}</span>
                  <b>{{ u.nickname }}<i v-if="u.me">我</i></b>
                  <span class="rank__lv">Lv{{ u.level }} {{ u.levelName }}</span>
                  <em>{{ u.totalEarned }} 分</em>
                </li>
              </ul>
              <p v-else class="muted">暂无上榜同学，快来抢第一。</p>
            </section>
          </div>
        </div>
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
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import Chart from '@/components/Chart.vue'
import DishCard from '@/components/DishCard.vue'
import ReviewItem from '@/components/ReviewItem.vue'
import EmptyState from '@/components/EmptyState.vue'
import {
  getPersona,
  getPointsSummary,
  getPointsLedger,
  getPointsRules,
  getPointsRewards,
  redeemPoints,
  getPointsRedemptions,
  getPointsLeaderboard
} from '@/api'
import { useUserStore } from '@/stores/user'
import { useFavoriteStore } from '@/stores/favorite'

const route = useRoute()
const router = useRouter()
const user = useUserStore()
const favorite = useFavoriteStore()

const tabs = [
  { key: 'persona', label: '口味画像' },
  { key: 'fav', label: '想吃清单' },
  { key: 'reviews', label: '我的评价' },
  { key: 'points', label: '美食积分' }
]
const validTabs = tabs.map((t) => t.key)

const tab = ref(validTabs.includes(route.query.tab) ? route.query.tab : 'persona')
const persona = ref({ radar: [], tags: [], summary: '', monthly: [] })
const myReviews = ref([])

/* ------------------------------ 美食积分 ------------------------------ */
const LEDGER_SIZE = 20
const rewardTypeText = { COUPON: '代金券', GIFT: '加菜券', BADGE: '徽章' }
const points = ref({
  balance: 0,
  totalEarned: 0,
  totalSpent: 0,
  level: 1,
  levelName: '新手食客',
  nextLevelName: null,
  nextLevelAt: null,
  levelProgress: 0
})
const rules = ref([])
const rewards = ref([])
const ledger = ref([])
const ledgerTotal = ref(0)
const ledgerPage = ref(1)
const redemptions = ref({ records: [], total: 0 })
const leaderboard = ref([])
const redeemingId = ref(null)

function formatTime(str) {
  if (!str) return ''
  const d = new Date(String(str).replace(' ', 'T'))
  if (Number.isNaN(d.getTime())) return String(str)
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getMonth() + 1}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

async function loadPoints() {
  const [summary, ruleList, rewardList, ledgerData, redemptionData, rankList] = await Promise.all([
    getPointsSummary().catch(() => null),
    getPointsRules().catch(() => []),
    getPointsRewards().catch(() => []),
    getPointsLedger({ page: 1, size: LEDGER_SIZE }).catch(() => ({ records: [], total: 0 })),
    getPointsRedemptions({ page: 1, size: 10 }).catch(() => ({ records: [], total: 0 })),
    getPointsLeaderboard(10).catch(() => [])
  ])
  if (summary) {
    points.value = { ...points.value, ...summary }
    persona.value.points = summary.balance ?? 0
  }
  rules.value = ruleList || []
  rewards.value = rewardList || []
  ledger.value = ledgerData?.records || []
  ledgerTotal.value = ledgerData?.total || 0
  ledgerPage.value = 1
  redemptions.value = { records: redemptionData?.records || [], total: redemptionData?.total || 0 }
  leaderboard.value = Array.isArray(rankList) ? rankList : []
}

async function loadMoreLedger() {
  const next = ledgerPage.value + 1
  try {
    const data = await getPointsLedger({ page: next, size: LEDGER_SIZE })
    ledger.value.push(...(data?.records || []))
    ledgerTotal.value = data?.total ?? ledgerTotal.value
    ledgerPage.value = next
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  }
}

async function handleRedeem(reward) {
  if (!reward.affordable || redeemingId.value) return
  try {
    await ElMessageBox.confirm(
      `确认使用 ${reward.costPoints} 积分兑换「${reward.name}」吗？兑换成功后积分不予退还。`,
      '确认兑换',
      { confirmButtonText: '确认兑换', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch (e) {
    return
  }
  redeemingId.value = reward.id
  try {
    const data = await redeemPoints(reward.id)
    ElMessage.success(`兑换成功，已消耗 ${data.costPoints} 积分，兑换码 ${data.redeemCode}`)
    await ElMessageBox.alert(
      `兑换码：${data.redeemCode}，请凭兑换码到食堂服务台核销，使用规则见权益说明。`,
      '兑换成功',
      { confirmButtonText: '我知道了', type: 'success' }
    ).catch(() => {})
    await loadPoints()
  } catch (e) {
    /* 错误提示由请求拦截器统一处理 */
  } finally {
    redeemingId.value = null
  }
}

/* ------------------------------ 口味画像 ------------------------------ */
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
  if (key === 'points') loadPoints()
}

watch(
  () => route.query.tab,
  (q) => {
    const next = validTabs.includes(q) ? q : 'persona'
    if (next !== tab.value) {
      tab.value = next
      if (next === 'points') loadPoints()
    }
  }
)

onMounted(async () => {
  await favorite.load()
  const data = await getPersona()
  persona.value = data
  myReviews.value = data.myReviews || []
  if (tab.value === 'points') await loadPoints()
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

/* ------------------------------ 美食积分 ------------------------------ */
.points {
  display: grid;
  gap: 22px;
}

.points__grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 22px;
  align-items: start;
}

.points__grid--bottom {
  grid-template-columns: 1.25fr 1fr;
}

.points__side {
  display: grid;
  gap: 22px;
}

.points-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  padding: 24px 26px;
  box-shadow: var(--shadow-sm);
}

.points-card--hero {
  position: relative;
  overflow: hidden;
  background: linear-gradient(125deg, #2a2118 0%, #3a2a1c 60%, #241c14 100%);
  color: #fff;
  border: none;
}

.points-card--hero::after {
  content: '';
  position: absolute;
  inset: 0;
  background: radial-gradient(420px 200px at 90% 0%, rgba(240, 84, 35, 0.4), transparent),
    radial-gradient(360px 180px at 8% 100%, rgba(193, 147, 66, 0.26), transparent);
  pointer-events: none;
}

.points-hero__top {
  position: relative;
  z-index: 1;
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}

.points-hero__label {
  font-size: 12.5px;
  color: rgba(255, 246, 235, 0.62);
}

.points-hero__num {
  margin-top: 6px;
  font-family: var(--font-num), sans-serif;
  font-size: 46px;
  font-weight: 800;
  line-height: 1.05;
}

.points-hero__num span {
  margin-left: 6px;
  font-size: 14px;
  font-weight: 500;
  color: rgba(255, 246, 235, 0.6);
}

.points-progress {
  position: relative;
  z-index: 1;
  margin-top: 22px;
}

.points-progress__bar {
  height: 8px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.14);
  overflow: hidden;
}

.points-progress__bar i {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, #ffb070, #f05423);
  transition: width 0.4s ease;
}

.points-progress p {
  margin-top: 10px;
  font-size: 12px;
  color: rgba(255, 246, 235, 0.68);
}

.points-hero__stats {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
}

.points-hero__stats b {
  display: block;
  font-family: var(--font-num), sans-serif;
  font-size: 20px;
  font-weight: 800;
}

.points-hero__stats span {
  font-size: 11.5px;
  color: rgba(255, 246, 235, 0.55);
}

.rules {
  list-style: none;
  margin: 16px 0 0;
  padding: 0;
  display: grid;
  gap: 12px;
}

.rules li {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 14px;
  padding-bottom: 12px;
  border-bottom: 1px dashed var(--line);
}

.rules li:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.rules b {
  display: block;
  font-size: 13.5px;
  font-weight: 700;
}

.rules span {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink-3);
}

.rules em {
  flex-shrink: 0;
  font-style: normal;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--brand);
  background: var(--brand-soft);
  padding: 4px 10px;
  border-radius: 99px;
  white-space: nowrap;
}

.rewards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-top: 18px;
}

.reward {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 18px;
  border: 1px solid var(--line);
  border-radius: var(--r-lg);
  background: linear-gradient(180deg, #fffaf5 0%, #fff 100%);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.reward:hover {
  transform: translateY(-2px);
  box-shadow: var(--shadow-md);
}

.reward--off {
  background: #fbfbfa;
}

.reward--off:hover {
  transform: none;
  box-shadow: none;
}

.reward__type {
  align-self: flex-start;
  font-size: 11px;
  font-weight: 700;
  color: var(--gold);
  background: var(--gold-soft);
  padding: 3px 9px;
  border-radius: 99px;
}

.reward h4 {
  margin-top: 12px;
  font-size: 16px;
  font-weight: 800;
}

.reward p {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--ink-3);
  min-height: 40px;
}

.reward__foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  margin-top: 14px;
}

.reward__foot b {
  font-family: var(--font-num), sans-serif;
  font-size: 20px;
  font-weight: 800;
  color: var(--brand);
}

.reward__foot b span {
  font-size: 11px;
  font-weight: 500;
  color: var(--ink-3);
}

.reward__foot .btn[disabled] {
  opacity: 0.55;
  cursor: not-allowed;
  filter: grayscale(0.4);
}

.reward__stock {
  position: absolute;
  top: 18px;
  right: 16px;
  font-size: 11px;
  color: var(--ink-3);
}

.ledger,
.exchange,
.rank {
  list-style: none;
  margin: 14px 0 0;
  padding: 0;
}

.ledger li {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--line);
}

.ledger li:last-child {
  border-bottom: none;
}

.ledger__main b {
  display: block;
  font-size: 13.5px;
  font-weight: 700;
}

.ledger__main span,
.ledger__side span {
  display: block;
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--ink-3);
}

.ledger__side {
  text-align: right;
  flex-shrink: 0;
}

.ledger__side b {
  font-family: var(--font-num), sans-serif;
  font-size: 17px;
  font-weight: 800;
}

.ledger__side .plus {
  color: var(--sage);
}

.ledger__side .minus {
  color: var(--danger);
}

.ledger__side .zero {
  color: var(--ink-3);
}

.ledger__more {
  display: flex;
  justify-content: center;
  padding-top: 12px;
}

.exchange li {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  padding: 12px 0;
  border-bottom: 1px dashed var(--line);
}

.exchange li:last-child {
  border-bottom: none;
}

.exchange b {
  display: block;
  font-size: 13.5px;
  font-weight: 700;
}

.exchange span {
  display: block;
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--ink-3);
}

.exchange code {
  flex-shrink: 0;
  font-family: var(--font-num), monospace;
  font-size: 12.5px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--brand-deep);
  background: var(--brand-soft);
  padding: 6px 10px;
  border-radius: 10px;
}

.rank li {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px dashed var(--line);
  font-size: 13px;
}

.rank li:last-child {
  border-bottom: none;
}

.rank__no {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 11.5px;
  font-weight: 800;
  background: var(--bg-deep);
  color: var(--ink-2);
  flex-shrink: 0;
}

.rank li:nth-child(1) .rank__no {
  background: var(--gold);
  color: #fff;
}

.rank li:nth-child(2) .rank__no {
  background: #b9b0a3;
  color: #fff;
}

.rank li:nth-child(3) .rank__no {
  background: #d8a37a;
  color: #fff;
}

.rank b {
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 5px;
  min-width: 64px;
}

.rank b i {
  font-style: normal;
  font-size: 10px;
  font-weight: 700;
  color: #fff;
  background: var(--brand);
  padding: 1px 6px;
  border-radius: 99px;
}

.rank__lv {
  font-size: 11.5px;
  color: var(--ink-3);
}

.rank em {
  margin-left: auto;
  font-style: normal;
  font-family: var(--font-num), sans-serif;
  font-weight: 800;
  color: var(--brand);
}

.rank--me {
  background: var(--brand-soft);
  border-radius: 12px;
  padding-left: 8px;
  padding-right: 8px;
}

.muted {
  margin-top: 14px;
  font-size: 12.5px;
  color: var(--ink-3);
}

@media (max-width: 1000px) {
  .persona,
  .points__grid,
  .points__grid--bottom {
    grid-template-columns: 1fr;
  }
  .fav-grid {
    grid-template-columns: repeat(2, 1fr);
  }
  .rewards {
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
  .rewards {
    grid-template-columns: 1fr;
  }
  .points-card {
    padding: 20px 18px;
  }
}
</style>