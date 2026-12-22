<template>
  <div class="list-page">
    <div class="page">
      <!-- 页头 -->
      <div class="head">
        <div>
          <span class="eyebrow">Explore</span>
          <h1 class="head__title">找一道今天想吃的</h1>
          <p class="head__desc">
            按食堂、菜系、口味标签和预算筛选，共
            <b class="num">{{ total }}</b>
            道菜符合条件。
          </p>
        </div>
        <div class="head__search">
          <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="7" />
            <path d="m20 20-3.2-3.2" stroke-linecap="round" />
          </svg>
          <input v-model="filters.keyword" placeholder="搜索菜品 / 窗口" @keyup.enter="applyFilters" />
          <button class="btn btn--primary btn--sm" @click="applyFilters">搜索</button>
        </div>
      </div>

      <div class="layout">
        <!-- 侧边筛选 -->
        <aside class="side">
          <div class="side__block">
            <h4>食堂</h4>
            <button
              class="opt"
              :class="{ 'opt--on': !filters.canteenId }"
              @click="setCanteen('')"
            >
              <span>全部食堂</span>
              <em class="num">{{ catalog.canteens.length }}</em>
            </button>
            <button
              v-for="c in catalog.canteens"
              :key="c.id"
              class="opt"
              :class="{ 'opt--on': filters.canteenId === c.id }"
              @click="setCanteen(c.id)"
            >
              <span class="opt__dot" :style="{ background: c.accent }"></span>
              <span>{{ c.name }}</span>
              <em class="num">{{ c.dishes }}</em>
            </button>
          </div>

          <div class="side__block">
            <h4>分类</h4>
            <div class="chips">
              <button
                v-for="c in catalog.categories"
                :key="c"
                class="chip chip--click"
                :class="{ 'chip--on': filters.category === c }"
                @click="filters.category = c; applyFilters()"
              >
                {{ c }}
              </button>
            </div>
          </div>

          <div class="side__block">
            <h4>口味标签</h4>
            <div class="chips">
              <button
                v-for="t in catalog.tags"
                :key="t"
                class="chip chip--click"
                :class="{ 'chip--on': filters.tag === t }"
                @click="filters.tag = filters.tag === t ? '' : t; applyFilters()"
              >
                {{ t }}
              </button>
            </div>
          </div>

          <div class="side__block">
            <div class="side__row">
              <h4>价格区间</h4>
              <span class="side__value num">¥{{ filters.minPrice }} - ¥{{ filters.maxPrice }}</span>
            </div>
            <el-slider
              v-model="priceRange"
              range
              :min="0"
              :max="30"
              :step="1"
              :show-tooltip="false"
              @change="onPriceChange"
            />
            <div class="side__scale">
              <span>¥0</span>
              <span>¥15</span>
              <span>¥30</span>
            </div>
          </div>

          <button class="side__reset" @click="reset">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M3 12a9 9 0 1 0 3-6.7M3 4v5h5" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            重置全部筛选
          </button>
        </aside>

        <!-- 结果区 -->
        <section class="main">
          <div class="toolbar">
            <div class="toolbar__info">
              <b class="num">{{ total }}</b> 道菜
              <span v-if="filters.tag" class="chip chip--brand">{{ filters.tag }}</span>
              <span v-if="filters.category !== '全部'" class="chip">{{ filters.category }}</span>
              <span v-if="filters.keyword" class="chip chip--ghost">“{{ filters.keyword }}”</span>
            </div>
            <div class="toolbar__sort">
              <button
                v-for="s in sorts"
                :key="s.key"
                class="sort"
                :class="{ 'sort--on': filters.sort === s.key }"
                @click="filters.sort = s.key; applyFilters()"
              >
                {{ s.label }}
              </button>
            </div>
          </div>

          <div v-if="loading" class="grid">
            <div v-for="n in 6" :key="n" class="card-skeleton">
              <div class="skeleton" style="aspect-ratio: 4/3"></div>
              <div class="skeleton" style="height: 16px; width: 55%; margin: 16px 18px 8px"></div>
              <div class="skeleton" style="height: 12px; width: 75%; margin: 0 18px 18px"></div>
            </div>
          </div>

          <template v-else-if="list.length">
            <div class="grid">
              <DishCard v-for="d in list" :key="d.id" :dish="d" />
            </div>

            <div class="pager">
              <el-pagination
                layout="prev, pager, next"
                :total="total"
                :page-size="filters.size"
                :current-page="filters.page"
                background
                @current-change="onPageChange"
              />
            </div>
          </template>

          <EmptyState
            v-else
            title="没有符合条件的菜品"
            desc="试试放宽价格区间、换一个食堂，或者清空关键词重新搜索。"
          >
            <button class="btn btn--ghost btn--sm" style="margin-top: 14px" @click="reset">重置筛选</button>
          </EmptyState>
        </section>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DishCard from '@/components/DishCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getCatalog, getDishes } from '@/api'

const route = useRoute()
const router = useRouter()

const catalog = ref({ canteens: [], categories: ['全部'], tags: [] })
const list = ref([])
const total = ref(0)
const loading = ref(true)
const priceRange = ref([0, 30])

const filters = reactive({
  keyword: '',
  canteenId: '',
  category: '全部',
  tag: '',
  minPrice: 0,
  maxPrice: 30,
  sort: 'recommend',
  page: 1,
  size: 9
})

const sorts = [
  { key: 'recommend', label: '综合推荐' },
  { key: 'hot', label: '热度最高' },
  { key: 'price-asc', label: '价格从低到高' },
  { key: 'price-desc', label: '价格从高到低' }
]

async function fetchList() {
  loading.value = true
  try {
    const res = await getDishes({ ...filters })
    list.value = res.list
    total.value = res.total
  } finally {
    loading.value = false
  }
}

function applyFilters() {
  filters.page = 1
  fetchList()
}

function setCanteen(id) {
  filters.canteenId = filters.canteenId === id ? '' : id
  applyFilters()
}

function onPriceChange(val) {
  filters.minPrice = val[0]
  filters.maxPrice = val[1]
  applyFilters()
}

function onPageChange(page) {
  filters.page = page
  fetchList()
  window.scrollTo({ top: 240, behavior: 'smooth' })
}

function reset() {
  Object.assign(filters, {
    keyword: '',
    canteenId: '',
    category: '全部',
    tag: '',
    minPrice: 0,
    maxPrice: 30,
    sort: 'recommend',
    page: 1
  })
  priceRange.value = [0, 30]
  router.replace({ path: '/dishes' })
  fetchList()
}

function applyQuery() {
  const q = route.query
  filters.keyword = q.keyword || ''
  filters.canteenId = q.canteenId || ''
  filters.category = q.category || '全部'
  filters.tag = q.tag || ''
  filters.sort = q.sort || 'recommend'
  if (q.maxPrice) {
    filters.maxPrice = Number(q.maxPrice)
    priceRange.value = [0, Number(q.maxPrice)]
  }
  filters.page = 1
  fetchList()
}

watch(() => route.query, applyQuery)

onMounted(async () => {
  catalog.value = await getCatalog()
  applyQuery()
})
</script>

<style scoped>
.list-page {
  padding: 44px 0 40px;
}

.head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 28px;
  margin-bottom: 34px;
  flex-wrap: wrap;
}

.head__title {
  font-size: clamp(30px, 3.4vw, 44px);
  font-weight: 800;
  letter-spacing: -0.03em;
  margin-top: 10px;
}

.head__desc {
  margin-top: 10px;
  font-size: 13.5px;
  color: var(--ink-3);
}

.head__desc b {
  color: var(--brand-deep);
  font-weight: 800;
  font-size: 15px;
}

.head__search {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 6px 6px 6px 16px;
  border-radius: 99px;
  background: #fff;
  border: 1px solid var(--line);
  box-shadow: var(--shadow-sm);
  color: var(--ink-3);
  width: 340px;
  max-width: 100%;
}

.head__search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: 13.5px;
  font-family: inherit;
  color: var(--ink);
}

.head__search .btn {
  height: 34px;
  padding: 0 16px;
}

.layout {
  display: grid;
  grid-template-columns: 232px 1fr;
  gap: 36px;
  align-items: start;
}

/* 侧栏 */
.side {
  position: sticky;
  top: 96px;
  display: flex;
  flex-direction: column;
  gap: 26px;
  padding: 22px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  box-shadow: var(--shadow-sm);
}

.side__block h4 {
  font-size: 11.5px;
  letter-spacing: 0.12em;
  color: var(--ink-4);
  font-weight: 700;
  margin-bottom: 12px;
  text-transform: uppercase;
}

.side__row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.side__row h4 {
  margin-bottom: 6px;
}

.side__value {
  font-size: 11.5px;
  color: var(--brand-deep);
  font-weight: 700;
}

.opt {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 7px 10px;
  border-radius: 10px;
  border: none;
  background: transparent;
  cursor: pointer;
  font-size: 13px;
  color: var(--ink-2);
  font-family: inherit;
  text-align: left;
  transition: all 0.16s ease;
}

.opt:hover {
  background: #faf6ef;
}

.opt em {
  margin-left: auto;
  font-style: normal;
  font-size: 11px;
  color: var(--ink-4);
}

.opt--on {
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-weight: 600;
}

.opt--on em {
  color: var(--brand);
}

.opt__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.chips .chip {
  height: 27px;
  padding: 0 11px;
  font-size: 12px;
  border: 1px solid transparent;
  background: #f7f2ea;
}

.chips .chip--on {
  background: var(--ink);
  color: #fff;
  border-color: var(--ink);
}

.side__scale {
  display: flex;
  justify-content: space-between;
  font-size: 10.5px;
  color: var(--ink-4);
  margin-top: -2px;
}

.side__reset {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  height: 36px;
  border-radius: 99px;
  border: 1px dashed var(--line-strong);
  background: transparent;
  color: var(--ink-2);
  font-size: 12.5px;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.side__reset:hover {
  color: var(--brand-deep);
  border-color: var(--brand-soft-2);
  background: var(--brand-soft);
}

/* 结果区 */
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.toolbar__info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--ink-3);
}

.toolbar__info b {
  font-size: 18px;
  font-weight: 800;
  color: var(--ink);
}

.toolbar__sort {
  display: flex;
  gap: 2px;
  padding: 4px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid var(--line);
  border-radius: 99px;
}

.sort {
  border: none;
  background: transparent;
  padding: 6px 14px;
  border-radius: 99px;
  font-size: 12.5px;
  color: var(--ink-3);
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
  white-space: nowrap;
}

.sort:hover {
  color: var(--ink);
}

.sort--on {
  background: var(--ink);
  color: #fff;
  font-weight: 600;
}

.grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 22px;
}

.card-skeleton {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: var(--r-xl);
  overflow: hidden;
}

.pager {
  margin-top: 36px;
}

@media (max-width: 1100px) {
  .grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 900px) {
  .layout {
    grid-template-columns: 1fr;
  }
  .side {
    position: static;
  }
  .list-page {
    padding-top: 28px;
  }
}

@media (max-width: 620px) {
  .grid {
    grid-template-columns: 1fr;
  }
}
</style>