<template>
  <div class="home">
    <!-- ============================ HERO ============================ -->
    <section class="hero">
      <div class="page hero__inner">
        <div class="hero__copy">
          <div class="hero__badge">
            <span class="pulse"></span>
            今日营业中 · {{ home.stats?.canteens ?? 0 }} 个食堂 {{ home.stats?.dishes ?? 0 }} 道菜已上架
          </div>

          <h1 class="hero__title">
            今天
            <br />
            <span class="accent">吃点好的</span>
          </h1>

          <p class="hero__desc">
            看看同学们此刻在吃什么。每一道菜的评分、分量和排队情况，<br class="br" />
            都由真实的校园味觉决定。
          </p>

          <form class="hero__search" @submit.prevent="goSearch">
            <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="11" cy="11" r="7" />
              <path d="m20 20-3.2-3.2" stroke-linecap="round" />
            </svg>
            <input v-model="keyword" placeholder="试试搜「香锅」「番茄牛腩面」或「轻食」" />
            <button type="submit" class="btn btn--primary">搜一搜</button>
          </form>

          <div class="hero__quick">
            <span class="hero__quick-label">大家都在搜</span>
            <button v-for="q in quickQueries" :key="q.label" class="chip chip--click" @click="router.push(q.to)">
              {{ q.label }}
            </button>
          </div>
        </div>

        <div class="hero__visual">
          <div class="hero__glow"></div>
          <div class="hero__frame">
            <img src="/img/hero-spread.jpg" alt="校园食堂的一桌菜" />
            <div class="hero__float hero__float--rate">
              <div class="float__label">全站好评率</div>
              <div class="float__value num">{{ home.stats?.goodRateNum || '--' }}<span>%</span></div>
              <div class="float__bars">
                <i v-for="n in 7" :key="n" :style="{ height: [8, 14, 10, 18, 22, 16, 24][n - 1] + 'px' }"></i>
              </div>
            </div>

            <div v-if="heroDish.id" class="hero__float hero__float--dish" @click="router.push(`/dish/${heroDish.id}`)">
              <img :src="heroDish.image" :alt="heroDish.name" />
              <div>
                <b>{{ heroDish.name }}</b>
                <span class="hero__float-meta">
                  <em class="num">{{ Number(heroDish.rating || 0).toFixed(1) }}</em> 分 · {{ heroDish.reviewCount || 0 }} 条评价
                </span>
              </div>
              <span class="hero__float-arrow">→</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ============================ STATS ============================ -->
    <section class="page">
      <div class="stats">
        <div v-for="(s, i) in statList" :key="s.label" class="stats__item" :class="{ 'stats__item--line': i > 0 }">
          <div class="stats__value">
            <span class="num">{{ s.value }}</span>
            <em>{{ s.unit }}</em>
          </div>
          <div class="stats__label">{{ s.label }}</div>
        </div>
        <div class="stats__note">
          <span class="dot"></span>
          数据实时同步中
        </div>
      </div>
    </section>

    <!-- ============================ 猜你喜欢 ============================ -->
    <section class="section page">
      <SectionHead
        eyebrow="For you"
        title="猜你喜欢"
        desc="结合你的历史评价、口味画像与相似同学的偏好生成，每一条推荐都附有理由。"
      >
        <template #extra>
          <router-link to="/dishes" class="link-more">
            看全部菜品
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M5 12h14m-6-6 6 6-6 6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </router-link>
        </template>
      </SectionHead>

      <div v-if="loading" class="grid">
        <div v-for="n in 6" :key="n" class="card-skeleton">
          <div class="skeleton" style="aspect-ratio: 4/3"></div>
          <div class="skeleton" style="height: 16px; width: 60%; margin: 16px 18px 8px"></div>
          <div class="skeleton" style="height: 12px; width: 80%; margin: 0 18px 18px"></div>
        </div>
      </div>

      <div v-else class="grid">
        <DishCard v-for="d in home.guess" :key="d.id" :dish="d" :reason="d.reason" :strategy="d.strategy" />
      </div>
    </section>

    <!-- ============================ 食堂 ============================ -->
    <section class="section page">
      <SectionHead
        eyebrow="Canteens"
        title="按食堂逛"
        desc="按食堂和窗口逛一逛，先选一个今天想去的地方。"
      />

      <div class="canteens">
        <router-link
          v-for="c in home.canteens"
          :key="c.id"
          :to="{ path: '/dishes', query: { canteenId: c.id } }"
          class="canteen"
          :style="{ '--accent': c.accent, '--soft': c.soft }"
        >
          <div class="canteen__top">
            <span class="canteen__alias">{{ c.alias }}</span>
            <span class="canteen__arrow">
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
                <path d="M7 17 17 7M8 7h9v9" stroke-linecap="round" stroke-linejoin="round" />
              </svg>
            </span>
          </div>
          <h3 class="canteen__name">{{ c.name }}</h3>
          <p class="canteen__desc">{{ c.desc }}</p>
          <div class="canteen__tags">
            <span v-for="t in c.tags" :key="t">{{ t }}</span>
          </div>
          <div class="canteen__foot">
            <span><b class="num">{{ c.dishes }}</b> 道菜在售</span>
            <span v-if="c.rating" class="canteen__line"></span>
            <span v-if="c.rating"><b class="num">{{ c.rating }}</b> 分</span>
            <span class="canteen__hours">{{ c.hours }}</span>
          </div>
        </router-link>
      </div>
    </section>

    <!-- ============================ 热榜 + 动态 ============================ -->
    <section class="section page">
      <div class="split">
        <div class="split__main">
          <SectionHead eyebrow="Trending" title="本周热榜" />
          <div class="ranking">
            <div
              v-for="(d, i) in home.ranking"
              :key="d.id"
              class="rank"
              @click="router.push(`/dish/${d.id}`)"
            >
              <span class="rank__index num">{{ String(i + 1).padStart(2, '0') }}</span>
              <img :src="d.image" :alt="d.name" class="rank__img" />
              <div class="rank__info">
                <b>{{ d.name }}</b>
                <span>{{ d.canteenName }} · {{ d.window }}</span>
              </div>
              <div class="rank__bar">
                <i :style="{ width: Math.round((d.saleCount / home.ranking[0].saleCount) * 100) + '%' }"></i>
              </div>
              <div class="rank__num">
                <b class="num">{{ d.saleCount }}</b>
                <span>热度</span>
              </div>
              <div class="rank__score">
                <RatingStars :value="d.rating" :size="11" show-value />
              </div>
            </div>
          </div>
        </div>

        <div class="split__side">
          <SectionHead eyebrow="Live" title="大家都在吃" />
          <div class="feed">
            <div v-for="r in feed" :key="r.id" class="feed__item" @click="router.push(`/dish/${r.dishId}`)">
              <div class="feed__head">
                <span class="feed__avatar">{{ r.userName.slice(0, 1) }}</span>
                <b>{{ r.userName }}</b>
                <RatingStars :value="r.rating" :size="10" />
                <span class="feed__time">{{ r.time }}</span>
              </div>
              <p class="feed__text">{{ r.content }}</p>
              <div class="feed__dish">
                <img :src="r.dishImage" :alt="r.dishName" />
                <span>{{ r.dishName }}</span>
                <em class="num">¥{{ r.dishPrice }}</em>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ============================ 推荐引擎说明 ============================ -->
    <section class="page">
      <div class="engine">
        <div class="engine__copy">
          <span class="eyebrow" style="color: #ffb185">How it works</span>
          <h2>推荐不是玄学<br />每一条理由都能追溯</h2>
          <p>
            系统把「你的口味画像」「相似同学的选择」「实时热度」三种信号融合排序，
            再由规则层过滤掉已下架、刚吃过和被举报过多的菜品，最后把命中的理由一起返回。
          </p>
          <router-link to="/me" class="btn btn--primary btn--sm engine__btn">查看我的口味画像</router-link>
        </div>
        <div class="engine__steps">
          <div v-for="(s, i) in engineSteps" :key="s.title" class="engine__step">
            <span class="engine__no num">0{{ i + 1 }}</span>
            <h4>{{ s.title }}</h4>
            <p>{{ s.desc }}</p>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import SectionHead from '@/components/SectionHead.vue'
import DishCard from '@/components/DishCard.vue'
import RatingStars from '@/components/RatingStars.vue'
import { getHome, getFeed } from '@/api'

const router = useRouter()
const keyword = ref('')
const loading = ref(true)
const feed = ref([])
const home = ref({ stats: {}, canteens: [], guess: [], ranking: [] })

const quickQueries = [
  { label: '减脂轻食', to: '/dishes?tag=减脂' },
  { label: '麻辣重口', to: '/dishes?tag=麻辣' },
  { label: '暖胃汤品', to: '/dishes?category=汤品' },
  { label: '10 元吃饱', to: '/dishes?maxPrice=10' }
]

const engineSteps = [
  { title: '内容画像', desc: '菜品标签 × 你的历史评分，算出菜系与口味的相似度' },
  { title: '协同过滤', desc: '在你与相似同学的用户-菜品评分矩阵中找高置信推荐' },
  { title: '规则 + 热度', desc: '高分、近期好评与销量加权兜底，冷启动也有结果' }
]

const statList = computed(() => [
  { value: home.value.stats?.canteens ?? '—', unit: '个', label: '覆盖食堂' },
  { value: home.value.stats?.dishes ?? '—', unit: '道', label: '在售菜品' },
  { value: home.value.stats?.reviews ?? '—', unit: '条', label: '真实评价' },
  { value: home.value.stats?.goodRate ?? '—', unit: '', label: '整体好评率' }
])

const heroDish = computed(() => home.value.ranking?.[0] || home.value.guess?.[0] || {})

function goSearch() {
  router.push({ path: '/dishes', query: keyword.value ? { keyword: keyword.value } : {} })
}

onMounted(async () => {
  try {
    const [homeData, feedData] = await Promise.all([getHome(), getFeed(4)])
    home.value = homeData
    feed.value = feedData
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
/* ------------------------------- HERO ------------------------------- */
.hero {
  position: relative;
  padding: 56px 0 72px;
  overflow: hidden;
}

.hero::before {
  content: '';
  position: absolute;
  top: -240px;
  right: -120px;
  width: 640px;
  height: 640px;
  border-radius: 50%;
  background: radial-gradient(closest-side, rgba(255, 197, 146, 0.55), transparent);
  filter: blur(10px);
  pointer-events: none;
}

.hero__inner {
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  gap: 56px;
  align-items: center;
  position: relative;
}

.hero__badge {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 7px 16px 7px 12px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid var(--line);
  font-size: 12.5px;
  color: var(--ink-2);
  box-shadow: var(--shadow-xs);
}

.pulse {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #58b36f;
  box-shadow: 0 0 0 0 rgba(88, 179, 111, 0.6);
  animation: pulse 2s infinite;
}

@keyframes pulse {
  0% {
    box-shadow: 0 0 0 0 rgba(88, 179, 111, 0.55);
  }
  70% {
    box-shadow: 0 0 0 8px rgba(88, 179, 111, 0);
  }
  100% {
    box-shadow: 0 0 0 0 rgba(88, 179, 111, 0);
  }
}

.hero__title {
  margin-top: 22px;
  font-size: clamp(46px, 5.6vw, 78px);
  line-height: 1.02;
  font-weight: 800;
  letter-spacing: -0.035em;
}

.hero__title .accent {
  position: relative;
  background: linear-gradient(115deg, #f05423 10%, #ff8a3d 55%, #e8511f 95%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero__title .accent::after {
  content: '';
  position: absolute;
  left: 2px;
  right: 8px;
  bottom: 4px;
  height: 12px;
  border-radius: 99px;
  background: linear-gradient(90deg, rgba(255, 138, 61, 0.28), rgba(240, 84, 35, 0.06));
  z-index: -1;
}

.hero__desc {
  margin-top: 22px;
  font-size: 15px;
  line-height: 1.95;
  color: var(--ink-2);
}

.hero__search {
  margin-top: 30px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 8px 8px 20px;
  border-radius: 99px;
  background: #fff;
  border: 1px solid var(--line);
  box-shadow: 0 24px 50px -32px rgba(31, 26, 20, 0.55);
  max-width: 520px;
  color: var(--ink-3);
  transition: box-shadow 0.25s ease, border-color 0.25s ease;
}

.hero__search:focus-within {
  border-color: var(--brand-soft-2);
  box-shadow: 0 28px 60px -30px rgba(240, 84, 35, 0.5);
  color: var(--brand);
}

.hero__search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14.5px;
  color: var(--ink);
  font-family: inherit;
}

.hero__search input::placeholder {
  color: var(--ink-4);
}

.hero__search .btn {
  height: 44px;
  padding: 0 26px;
}

.hero__quick {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 20px;
  flex-wrap: wrap;
}

.hero__quick-label {
  font-size: 12px;
  color: var(--ink-4);
}

/* HERO 视觉 */
.hero__visual {
  position: relative;
}

.hero__glow {
  position: absolute;
  inset: 12% 6% -6% 10%;
  background: linear-gradient(135deg, rgba(255, 178, 122, 0.5), rgba(240, 84, 35, 0.22));
  filter: blur(48px);
  border-radius: 50%;
}

.hero__frame {
  position: relative;
  border-radius: 34px;
  overflow: hidden;
  box-shadow: 0 50px 90px -50px rgba(52, 26, 8, 0.75);
  border: 6px solid #fff;
  aspect-ratio: 1 / 1.02;
}

.hero__frame > img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hero__float {
  position: absolute;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(12px);
  border-radius: 18px;
  box-shadow: 0 22px 40px -24px rgba(31, 26, 20, 0.6);
  border: 1px solid rgba(255, 255, 255, 0.7);
}

.hero__float--rate {
  top: 18px;
  left: 18px;
  padding: 12px 16px;
}

.float__label {
  font-size: 11px;
  color: var(--ink-3);
}

.float__value {
  font-size: 26px;
  font-weight: 800;
  line-height: 1.2;
  color: var(--ink);
}

.float__value span {
  font-size: 14px;
  margin-left: 1px;
  color: var(--brand);
}

.float__bars {
  display: flex;
  align-items: flex-end;
  gap: 4px;
  height: 24px;
  margin-top: 4px;
}

.float__bars i {
  width: 5px;
  border-radius: 3px;
  background: linear-gradient(to top, #ffd0b3, #f05423);
  opacity: 0.9;
}

.hero__float--dish {
  right: 16px;
  bottom: 18px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px 9px 9px;
  cursor: pointer;
  transition: transform 0.2s ease;
}

.hero__float--dish:hover {
  transform: translateY(-3px);
}

.hero__float--dish img {
  width: 44px;
  height: 44px;
  border-radius: 12px;
  object-fit: cover;
}

.hero__float--dish b {
  display: block;
  font-size: 13px;
}

.hero__float-meta {
  font-size: 11px;
  color: var(--ink-3);
}

.hero__float-meta em {
  font-style: normal;
  color: var(--brand);
  font-weight: 700;
}

.hero__float-arrow {
  color: var(--brand);
  font-size: 15px;
}

/* ------------------------------- STATS ------------------------------- */
.stats {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 22px 30px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  box-shadow: var(--shadow-md);
  flex-wrap: wrap;
}

.stats__item {
  flex: 1;
  min-width: 120px;
  padding-left: 26px;
}

.stats__item--line {
  border-left: 1px solid var(--line);
}

.stats__value {
  display: flex;
  align-items: baseline;
  gap: 3px;
}

.stats__value span {
  font-size: 28px;
  font-weight: 800;
  letter-spacing: -0.02em;
  line-height: 1.1;
}

.stats__value em {
  font-style: normal;
  font-size: 12px;
  color: var(--ink-3);
}

.stats__label {
  font-size: 12px;
  color: var(--ink-3);
  margin-top: 2px;
}

.stats__note {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11.5px;
  color: var(--ink-4);
  padding-left: 26px;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #58b36f;
}

/* ------------------------------- 网格 ------------------------------- */
.grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 24px;
}

.card-skeleton {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  overflow: hidden;
}

.link-more {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-2);
  padding: 9px 16px;
  border-radius: 99px;
  border: 1px solid var(--line-strong);
  background: rgba(255, 255, 255, 0.7);
  transition: all 0.18s ease;
}

.link-more:hover {
  color: var(--brand-deep);
  border-color: var(--brand-soft-2);
  background: var(--brand-soft);
}

/* ------------------------------- 食堂 ------------------------------- */
.canteens {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
}

.canteen {
  position: relative;
  padding: 24px 24px 22px;
  border-radius: var(--r-xl);
  background: linear-gradient(150deg, var(--soft) 0%, #fff 62%);
  border: 1px solid var(--line);
  overflow: hidden;
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.28s ease;
}

.canteen::after {
  content: '';
  position: absolute;
  right: -50px;
  top: -50px;
  width: 160px;
  height: 160px;
  border-radius: 50%;
  background: var(--accent);
  opacity: 0.07;
}

.canteen:hover {
  transform: translateY(-5px);
  box-shadow: 0 30px 50px -34px rgba(31, 26, 20, 0.5);
}

.canteen__top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.canteen__alias {
  font-size: 11.5px;
  letter-spacing: 0.1em;
  color: var(--accent);
  font-weight: 600;
}

.canteen__arrow {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: var(--accent);
  background: #fff;
  box-shadow: var(--shadow-xs);
  transition: transform 0.2s ease;
}

.canteen:hover .canteen__arrow {
  transform: translate(2px, -2px);
}

.canteen__name {
  font-size: 26px;
  font-weight: 800;
  letter-spacing: -0.02em;
  margin-top: 10px;
}

.canteen__desc {
  font-size: 12.5px;
  color: var(--ink-3);
  line-height: 1.75;
  margin-top: 8px;
  min-height: 44px;
}

.canteen__tags {
  display: flex;
  gap: 6px;
  margin-top: 14px;
}

.canteen__tags span {
  font-size: 11px;
  padding: 2px 9px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid var(--line);
  color: var(--ink-2);
}

.canteen__foot {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px dashed var(--line-strong);
  font-size: 11.5px;
  color: var(--ink-3);
}

.canteen__foot b {
  color: var(--ink);
  font-weight: 700;
  font-size: 13px;
}

.canteen__line {
  width: 1px;
  height: 10px;
  background: var(--line-strong);
}

.canteen__hours {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink-4);
}

/* ------------------------------- 热榜 / 动态 ------------------------------- */
.split {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 40px;
  align-items: start;
}

.ranking {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.rank {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 18px;
  border-radius: 18px;
  cursor: pointer;
  transition: all 0.22s ease;
  border: 1px solid transparent;
}

.rank:hover {
  background: #fff;
  border-color: var(--line);
  box-shadow: var(--shadow-sm);
}

.rank__index {
  font-size: 20px;
  font-weight: 800;
  color: var(--ink-4);
  width: 26px;
  flex-shrink: 0;
}

.rank:nth-child(1) .rank__index {
  color: var(--brand);
}
.rank:nth-child(2) .rank__index {
  color: #d8873c;
}
.rank:nth-child(3) .rank__index {
  color: #c19342;
}

.rank__img {
  width: 56px;
  height: 56px;
  border-radius: 14px;
  object-fit: cover;
  flex-shrink: 0;
}

.rank__info {
  min-width: 130px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.rank__info b {
  font-size: 14.5px;
  font-weight: 700;
}

.rank__info span {
  font-size: 11.5px;
  color: var(--ink-3);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 170px;
}

.rank__bar {
  flex: 1;
  height: 6px;
  border-radius: 99px;
  background: #f1eae0;
  overflow: hidden;
  min-width: 40px;
}

.rank__bar i {
  display: block;
  height: 100%;
  border-radius: 99px;
  background: linear-gradient(90deg, #ffb98d, #f05423);
}

.rank__num {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  width: 58px;
}

.rank__num b {
  font-size: 14px;
  font-weight: 800;
}

.rank__num span {
  font-size: 10.5px;
  color: var(--ink-4);
}

.rank__score {
  width: 78px;
  display: flex;
  justify-content: flex-end;
}

.feed {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.feed__item {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: 16px 18px;
  cursor: pointer;
  transition: all 0.22s ease;
}

.feed__item:hover {
  border-color: var(--brand-soft-2);
  box-shadow: var(--shadow-sm);
  transform: translateY(-2px);
}

.feed__head {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
}

.feed__avatar {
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

.feed__head b {
  font-size: 12.5px;
  font-weight: 600;
}

.feed__time {
  margin-left: auto;
  font-size: 11px;
  color: var(--ink-4);
}

.feed__text {
  margin-top: 9px;
  font-size: 13px;
  line-height: 1.75;
  color: var(--ink-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.feed__dish {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 11px;
  padding: 6px 10px 6px 6px;
  border-radius: 99px;
  background: #faf6ef;
  width: fit-content;
  font-size: 12px;
}

.feed__dish img {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
}

.feed__dish em {
  font-style: normal;
  color: var(--brand-deep);
  font-weight: 700;
  margin-left: 2px;
}

/* ------------------------------- 推荐引擎 ------------------------------- */
.engine {
  margin-top: 20px;
  display: grid;
  grid-template-columns: 1fr 1.1fr;
  gap: 48px;
  padding: 48px 46px;
  border-radius: 34px;
  background: radial-gradient(120% 140% at 0% 0%, #33261b 0%, #211b14 55%, #1a1510 100%);
  color: rgba(255, 246, 235, 0.8);
  position: relative;
  overflow: hidden;
}

.engine::after {
  content: '';
  position: absolute;
  right: -80px;
  bottom: -140px;
  width: 380px;
  height: 380px;
  border-radius: 50%;
  background: radial-gradient(closest-side, rgba(240, 84, 35, 0.35), transparent);
}

.engine__copy h2 {
  font-size: clamp(24px, 2.4vw, 32px);
  font-weight: 800;
  line-height: 1.35;
  color: #fff;
  margin-top: 14px;
  letter-spacing: -0.02em;
}

.engine__copy p {
  margin-top: 16px;
  font-size: 13.5px;
  line-height: 1.95;
  color: rgba(255, 246, 235, 0.62);
  max-width: 400px;
}

.engine__btn {
  margin-top: 24px;
}

.engine__steps {
  display: grid;
  gap: 12px;
  position: relative;
  z-index: 1;
}

.engine__step {
  padding: 18px 20px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.05);
  border: 1px solid rgba(255, 246, 235, 0.1);
  display: grid;
  grid-template-columns: 40px 1fr;
  gap: 4px 14px;
  align-items: center;
  transition: background 0.2s ease;
}

.engine__step:hover {
  background: rgba(255, 255, 255, 0.09);
}

.engine__no {
  grid-row: span 2;
  font-size: 22px;
  font-weight: 800;
  color: rgba(255, 138, 61, 0.9);
}

.engine__step h4 {
  font-size: 14.5px;
  color: #fff;
  font-weight: 700;
}

.engine__step p {
  font-size: 12.5px;
  color: rgba(255, 246, 235, 0.55);
  line-height: 1.6;
}

/* ------------------------------- 响应式 ------------------------------- */
@media (max-width: 1080px) {
  .hero__inner {
    grid-template-columns: 1fr;
    gap: 40px;
  }
  .hero__frame {
    aspect-ratio: 16 / 11;
  }
  .split {
    grid-template-columns: 1fr;
    gap: 32px;
  }
  .engine {
    grid-template-columns: 1fr;
    gap: 28px;
  }
}

@media (max-width: 900px) {
  .grid,
  .canteens {
    grid-template-columns: repeat(2, 1fr);
  }
  .hero {
    padding: 32px 0 44px;
  }
  .stats {
    padding: 18px;
    gap: 4px;
  }
  .stats__item {
    padding-left: 0;
    border-left: none !important;
    min-width: 44%;
  }
  .stats__note {
    padding-left: 0;
    margin-top: 8px;
  }
  .engine {
    padding: 32px 24px;
    border-radius: 26px;
  }
  .br {
    display: none;
  }
}

@media (max-width: 640px) {
  .grid,
  .canteens {
    grid-template-columns: 1fr;
  }
  .hero__float--rate {
    top: 12px;
    left: 12px;
    padding: 9px 12px;
  }
  .rank__bar,
  .rank__score {
    display: none;
  }
  .stats__value span {
    font-size: 22px;
  }
}
</style>