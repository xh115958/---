/**
 * 统一接口出口
 * ------------------------------------------------------------------
 * - VITE_USE_MOCK === 'false'（见 .env）：走 src/api/request.js 调真实 Spring Boot 后端，
 *   并把后端 VO 适配成页面使用的数据结构（菜品 / 评价 / 食堂 / 用户 / 看板）；
 * - 否则走 src/mock 本地 Mock 数据（保留开箱即用的演示能力）。
 */
import request from './request'
import mockApi from '@/mock'

const USE_MOCK = import.meta.env.VITE_USE_MOCK !== 'false'

/* ========================================================================== */
/*                              通用请求小工具                                  */
/* ========================================================================== */

const API = {
  get: (url, params, config = {}) => request({ url, method: 'get', params, ...config }),
  post: (url, data, config = {}) => request({ url, method: 'post', data, ...config }),
  put: (url, data, config = {}) => request({ url, method: 'put', data, ...config }),
  del: (url, config = {}) => request({ url, method: 'delete', ...config })
}

export const toNum = (v, fallback = 0) => {
  const n = Number(v)
  return Number.isFinite(n) ? n : fallback
}

/* ========================================================================== */
/*                              字典与图片映射                                  */
/* ========================================================================== */

const CANTEEN_STYLES = [
  { accent: '#F05423', soft: '#FFF0E7' },
  { accent: '#4F7A5B', soft: '#EDF3ED' },
  { accent: '#C19342', soft: '#FDF3DF' },
  { accent: '#6B7FA3', soft: '#EEF1F7' }
]

const AVATAR_COLORS = { student: '#F05423', merchant: '#4F7A5B', admin: '#1F1A14', manager: '#6B7FA3' }
const ROLE_LOWER = { STUDENT: 'student', MERCHANT: 'merchant', ADMIN: 'admin', CANTEEN_MANAGER: 'manager' }
const ROLE_TEXT = { STUDENT: '学生', MERCHANT: '商家', ADMIN: '管理员', CANTEEN_MANAGER: '食堂负责人' }
const ROLE_NAME = { student: '学生', merchant: '商家', admin: '管理员', manager: '食堂负责人' }
const STATUS_MAP = { 0: 'pending', 1: 'approved', 2: 'rejected', 3: 'hidden' }
const SORT_MAP = {
  recommend: 'score',
  rating: 'score',
  score: 'score',
  hot: 'hot',
  new: 'new',
  'price-asc': 'price_asc',
  'price-desc': 'price_desc'
}

// 演示库的 dish.cover_img 为空，按菜名 / 分类映射到 public/img 下的本地图片
const IMG_BY_NAME = {
  宫保鸡丁: '/img/tangculiji.jpg',
  麻婆豆腐: '/img/fanqiechaodan.jpg',
  水煮肉片: '/img/suancaiyu.jpg',
  鱼香肉丝: '/img/tangculiji.jpg',
  番茄牛腩面: '/img/fanqieniunanmian.jpg',
  牛肉拉面: '/img/fanqieniunanmian.jpg',
  酸辣粉: '/img/malaxiangguo.jpg',
  鸡丝凉面: '/img/fanqieniunanmian.jpg',
  鸡胸肉沙拉: '/img/shala.jpg',
  藜麦糙米饭: '/img/shala.jpg',
  麻辣香锅: '/img/malaxiangguo.jpg',
  干锅花菜: '/img/huacai.jpg',
  冒菜: '/img/malaxiangguo.jpg',
  皮蛋瘦肉粥: '/img/xiaohundun.jpg',
  鲜虾云吞面: '/img/xiaohundun.jpg',
  猪脚饭: '/img/luroufan.jpg',
  清蒸鲈鱼: '/img/suancaiyu.jpg',
  蒜蓉西兰花: '/img/huacai.jpg',
  冬瓜排骨汤: '/img/xiaohundun.jpg',
  现磨豆浆: '/img/xiaohundun.jpg'
}
const IMG_BY_CATEGORY = {
  荤菜: '/img/huangmenji.jpg',
  素菜: '/img/fanqiechaodan.jpg',
  主食: '/img/luroufan.jpg',
  汤品: '/img/xiaohundun.jpg',
  饮品: '/img/xiaohundun.jpg',
  小吃: '/img/shuijiao.jpg'
}

function imgOf(name, coverImg, category) {
  if (coverImg) return coverImg
  return IMG_BY_NAME[name] || IMG_BY_CATEGORY[category] || '/img/huangmenji.jpg'
}

/* ========================================================================== */
/*                        基础字典缓存（食堂 / 筛选字典）                       */
/* ========================================================================== */

let lookupPromise = null
const lookup = { canteens: [], canteenMap: {}, filters: {}, tagMap: {} }

async function ensureLookups(force = false) {
  if (!lookupPromise || force) {
    lookupPromise = Promise.all([API.get('/canteens'), API.get('/dishes/filters')])
      .then(([canteens, filters]) => {
        const list = Array.isArray(canteens) ? canteens : []
        lookup.canteens = list.map((c, i) => {
          const style = CANTEEN_STYLES[i % CANTEEN_STYLES.length]
          const hours =
            c.openTime && c.closeTime
              ? `${String(c.openTime).slice(0, 5)} - ${String(c.closeTime).slice(0, 5)}`
              : ''
          return {
            id: String(c.id),
            name: c.name,
            alias: c.address || '',
            desc: c.description || '',
            windows: toNum(c.stallCount),
            dishes: toNum(c.dishCount),
            rating: null,
            accent: style.accent,
            soft: style.soft,
            tags: [],
            hours,
            floor: c.floor
          }
        })
        lookup.canteenMap = Object.fromEntries(lookup.canteens.map((c) => [c.id, c]))
        lookup.filters = filters || {}
        lookup.tagMap = Object.fromEntries((lookup.filters.tags || []).map((t) => [t.name, t.id]))
        return lookup
      })
      .catch((e) => {
        lookupPromise = null
        throw e
      })
  }
  return lookupPromise
}

/* ========================================================================== */
/*                              字段适配（VO → 页面）                          */
/* ========================================================================== */

function spicyTo5(level) {
  const arr = [0, 2, 3, 5]
  return arr[Math.max(0, Math.min(3, toNum(level)))]
}

function mapUser(u) {
  const role = ROLE_LOWER[u.role] || String(u.role || '').toLowerCase()
  return {
    ...u,
    id: String(u.id),
    account: u.username,
    role,
    avatar: u.avatar || AVATAR_COLORS[role] || '#F05423',
    level:
      role === 'student'
        ? '校园食客'
        : role === 'merchant'
          ? '商家账号'
          : role === 'manager'
            ? '食堂负责人'
            : '管理员',
    college:
      role === 'student'
        ? '在校学生'
        : role === 'merchant'
          ? '校园食堂 · 商家后台'
          : role === 'manager'
            ? '校园食堂 · 食堂负责人'
            : '后勤饮食服务中心',
    points: 0
  }
}

function toDish(d) {
  if (!d) return {}
  const canteenId = String(d.canteenId ?? d.canteen?.id ?? '')
  const canteen = lookup.canteenMap[canteenId] || {}
  const canteenName = d.canteenName || d.canteen?.name || canteen.name || ''
  const stallName = d.stallName || d.stall?.name || ''
  const stallId = d.stallId ?? d.stall?.id ?? ''
  const tags = (d.tags || []).map((t) => t.name)
  const rating = toNum(d.avgScore)
  const reviewCount = toNum(d.reviewCount)
  const favoriteCount = toNum(d.favoriteCount)
  const heat = Math.round(rating * 10 + reviewCount * 1.5 + favoriteCount * 2)
  const hasDims = d.scoreTaste != null || d.scorePrice != null || d.scoreHygiene != null
  const price = toNum(d.price)
  return {
    id: String(d.id),
    name: d.name,
    image: imgOf(d.name, d.coverImg, d.category),
    price,
    canteenId,
    canteenName,
    floor: canteen.floor ? `${canteen.floor}F` : '',
    window: stallName,
    stallId: stallId !== '' && stallId != null ? String(stallId) : '',
    stallName,
    category: d.category || '',
    tags,
    tagObjects: d.tags || [],
    spicy: spicyTo5(d.spicyLevel),
    spicyLevel: toNum(d.spicyLevel),
    rating,
    dimensions: hasDims
      ? {
          taste: toNum(d.scoreTaste),
          portion: toNum(d.scorePrice),
          hygiene: toNum(d.scoreHygiene)
        }
      : { taste: rating, portion: rating, hygiene: rating },
    reviewCount,
    favoriteCount,
    saleCount: heat,
    heat,
    desc: d.description || '',
    recommend: '',
    status: toNum(d.status, 1) === 1 ? 'on' : 'off',
    isNew: false,
    favorite: Boolean(d.favorited),
    favorited: Boolean(d.favorited),
    myReviewId: d.myReviewId != null ? String(d.myReviewId) : null,
    accent: canteen.accent || '#F05423',
    canteenAlias: canteen.alias || ''
  }
}

function pad2(n) {
  return String(n).padStart(2, '0')
}

function parseTime(str) {
  if (!str) return null
  const d = new Date(String(str).replace(' ', 'T'))
  return Number.isNaN(d.getTime()) ? null : d
}

function fromNow(str) {
  const d = parseTime(str)
  if (!d) return ''
  const diffMin = Math.floor((Date.now() - d.getTime()) / 60000)
  if (diffMin < 1) return '刚刚'
  if (diffMin < 60) return `${diffMin} 分钟前`
  const hours = Math.floor(diffMin / 60)
  if (hours < 24) return `${hours} 小时前`
  const days = Math.floor(hours / 24)
  if (days === 1) return `昨天 ${pad2(d.getHours())}:${pad2(d.getMinutes())}`
  if (days < 7) return `${days} 天前`
  return `${pad2(d.getMonth() + 1)}-${pad2(d.getDate())} ${pad2(d.getHours())}:${pad2(d.getMinutes())}`
}

function toReview(r) {
  if (!r) return {}
  return {
    id: String(r.id),
    dishId: String(r.dishId),
    dishName: r.dishName || '',
    userId: r.userId != null ? String(r.userId) : null,
    userName: r.nickname || '匿名同学',
    userLevel: '校园食客',
    rating: Math.round(toNum(r.scoreOverall, 5)),
    dimensions: {
      taste: toNum(r.scoreTaste, 5),
      portion: toNum(r.scorePrice, 5),
      hygiene: toNum(r.scoreHygiene, 5)
    },
    content: r.content || '',
    images: r.images || [],
    likes: toNum(r.likeCount),
    liked: Boolean(r.liked),
    time: fromNow(r.createTime),
    createTime: r.createTime || '',
    status: STATUS_MAP[r.status] || 'pending',
    reply: r.reply || '',
    replyTime: r.replyTime || null,
    dishImage: imgOf(r.dishName, r.dishImage),
    dishPrice: r.dishPrice != null ? toNum(r.dishPrice) : null
  }
}

/* ========================================================================== */
/*                              真实后端适配实现                                */
/* ========================================================================== */

const KEYWORD_RULES = [
  ['味道不错', /好吃|够味|很香|入味|不错|一绝|滑嫩|酥脆|清甜|认可|嫩|筋道/],
  ['分量足', /分量(很|挺|非常|给得|足)|分量足|给得很实在|很大份|管够|够吃|给得/],
  ['性价比高', /性价比|很值|划算|便宜|吃到饱|实惠|值|几块/],
  ['出餐快', /现炒|现做|现包|现擀|趁热|出锅/],
  ['排队久', /排队|等了|错峰/],
  ['服务好', /服务|态度|阿姨|老板/],
  ['偏咸', /咸/],
  ['偏辣', /辣度|太辣|很辣|过瘾|重口|辣酱/],
  ['偏油', /太油|油腻|偏油/],
  ['不够新鲜', /不新鲜|软了|凉了|变味/]
]

function countKeywords(reviews) {
  return KEYWORD_RULES.map(([word, re]) => ({
    word,
    count: reviews.filter((r) => re.test(r.content || '')).length
  }))
    .filter((k) => k.count > 0)
    .sort((a, b) => b.count - a.count)
    .slice(0, 7)
}

function riskOf(content) {
  if (/肚子|拉肚子|呕吐|不舒服|食品|异物|变质/.test(content)) {
    return '涉及食品安全描述，建议人工核实后再展示'
  }
  if (/难吃|恶心|垃圾|别去|态度.*差/.test(content)) {
    return '情绪化表达，缺少具体事实描述'
  }
  return '内容正常，可直接通过'
}

const real = {
  /* ------------------------------- 登录 ------------------------------- */
  async login({ account, password, role }) {
    const res = await API.post('/auth/login', {
      username: String(account || '').trim(),
      password
    })
    const user = mapUser(res.user || {})
    if (role && role !== user.role) {
      const err = new Error(`该账号不是${ROLE_NAME[role] || '对应'}身份`)
      err.code = 403
      throw err
    }
    return { token: res.token, user }
  },

  async getPlatformStats() {
    const s = await API.get('/stats/public')
    const goodNum = toNum(s?.goodRate).toFixed(1)
    return {
      users: toNum(s?.userCount),
      canteens: toNum(s?.canteenCount),
      stalls: toNum(s?.stallCount),
      dishes: toNum(s?.dishCount),
      reviews: toNum(s?.reviewCount),
      avgScore: toNum(s?.avgScore),
      goodRate: `${goodNum}%`
    }
  },

  /* ------------------------------- 前台 ------------------------------- */
  async getCatalog() {
    const lk = await ensureLookups(true)
    return {
      canteens: lk.canteens,
      categories: ['全部', ...(lk.filters.categories || [])],
      tags: (lk.filters.tags || []).map((t) => t.name)
    }
  },

  async getHome() {
    const lk = await ensureLookups()
    const [home, stats] = await Promise.all([
      API.get('/recommend/home'),
      API.get('/stats/public')
    ])
    const rawForYou = home?.forYou?.length
      ? home.forYou
      : (home?.highScore || []).map((d) => ({ dish: d, reason: '综合评分与口碑推荐' }))
    const guess = rawForYou.map((it) => ({
      ...toDish(it.dish),
      strategy: it.strategy || '',
      reason: it.reason || '结合评分与热度为你推荐'
    }))
    const hotRaw = home?.hot?.length ? home.hot : home?.highScore || []
    const ranking = hotRaw
      .map(toDish)
      .sort((a, b) => b.heat - a.heat)
      .slice(0, 5)
    const goodNum = toNum(stats?.goodRate).toFixed(1)
    return {
      stats: {
        canteens: toNum(stats?.canteenCount),
        stalls: toNum(stats?.stallCount),
        dishes: toNum(stats?.dishCount),
        users: toNum(stats?.userCount),
        reviews: toNum(stats?.reviewCount),
        avgScore: toNum(stats?.avgScore),
        goodRate: `${goodNum}%`,
        goodRateNum: goodNum
      },
      canteens: lk.canteens,
      guess,
      ranking,
      notices: home?.notices || [],
      trendingTags: ['减脂轻食', '麻辣重口', '暖胃汤品', '10 元吃饱']
    }
  },

  async getDishes(query = {}) {
    const lk = await ensureLookups()
    const {
      keyword = '',
      canteenId = '',
      category = '',
      tag = '',
      minPrice = 0,
      maxPrice = 30,
      sort = 'recommend',
      page = 1,
      size = 9
    } = query
    const params = {
      page,
      size,
      sort: SORT_MAP[sort] || 'score'
    }
    if (keyword.trim()) params.keyword = keyword.trim()
    if (canteenId) params.canteenId = canteenId
    if (category && category !== '全部') params.category = category
    if (tag && lk.tagMap[tag] != null) params.tagIds = lk.tagMap[tag]
    if (toNum(minPrice) > 0) params.minPrice = toNum(minPrice)
    if (maxPrice != null && maxPrice !== '') params.maxPrice = toNum(maxPrice)
    const res = await API.get('/dishes', params)
    return {
      list: (res.records || []).map(toDish),
      total: toNum(res.total),
      page: toNum(res.page, page),
      size: toNum(res.size, size)
    }
  },

  async getDish(id) {
    await ensureLookups()
    const [detail, similar] = await Promise.all([
      API.get(`/dishes/${id}`),
      API.get(`/recommend/similar/${id}`, { limit: 4 }).catch(() => [])
    ])
    const dish = toDish(detail)
    dish.related = (Array.isArray(similar) ? similar : []).map(toDish)
    return dish
  },

  async getReviews({ dishId, page = 1, size = 6 }) {
    await ensureLookups()
    const res = await API.get(`/dishes/${dishId}/reviews`, { page, size, sort: 'latest' })
    return {
      list: (res.records || []).map(toReview),
      total: toNum(res.total)
    }
  },

  async getFeed(limit = 6) {
    await ensureLookups()
    const list = await API.get('/reviews/feed', { limit })
    return (list || []).map(toReview)
  },

  async toggleFavorite(dishId) {
    try {
      await API.post(`/favorites/${dishId}`, null, { silent: true })
      return { favorite: true }
    } catch (e) {
      if (e.code === 409) {
        await API.del(`/favorites/${dishId}`)
        return { favorite: false }
      }
      throw e
    }
  },

  async getFavorites() {
    await ensureLookups()
    const res = await API.get('/favorites', { page: 1, size: 50 })
    return (res.records || []).map((d) => ({ ...toDish(d), favorite: true }))
  },

  async getPersona() {
    const [taste, stats, minePage, favPage, pointsSummary] = await Promise.all([
      API.get('/users/me/taste'),
      API.get('/users/me/stats'),
      API.get('/reviews/mine', { page: 1, size: 50 }),
      API.get('/favorites', { page: 1, size: 50 }),
      API.get('/points/summary', null, { silent: true }).catch(() => null)
    ])
    await ensureLookups()
    const myReviews = (minePage?.records || []).map(toReview)
    const reviewCount = toNum(stats?.reviewCount)
    const favoriteCount = toNum(stats?.favoriteCount, toNum(favPage?.total))
    const avgGiven = toNum(stats?.avgScoreGiven ?? taste?.avgScoreGiven)
    const likeReceived = toNum(stats?.likeReceived)
    const tagNames = (taste?.preferTags || []).map((t) => t.name)
    const spicyPref = taste?.spicyPref != null ? toNum(taste.spicyPref) : null

    const spicy = spicyPref != null ? Math.round((spicyPref / 3) * 100) : 50
    const light = 100 - spicy
    const protein = tagNames.includes('高蛋白') ? 80 : tagNames.includes('素食') ? 30 : 55
    const priceMax = taste?.priceMax != null ? toNum(taste.priceMax) : null
    const valueScore = priceMax != null ? Math.max(20, Math.min(100, Math.round(100 - (priceMax - 8) * 4))) : 50
    const sweet = tagNames.includes('酸甜') ? 82 : 28
    const novelty = Math.min(100, reviewCount * 12)
    const radar = [
      { key: '辣度偏好', value: spicy },
      { key: '清淡倾向', value: light },
      { key: '肉食偏好', value: protein },
      { key: '性价比', value: valueScore },
      { key: '甜口', value: sweet },
      { key: '尝鲜度', value: novelty }
    ]

    const budget =
      taste?.priceMin != null && taste?.priceMax != null
        ? `${toNum(taste.priceMin)} - ${toNum(taste.priceMax)} 元`
        : '未设置'

    // 近 7 天评价活跃度（按周一~周日分桶）
    const monthly = [0, 0, 0, 0, 0, 0, 0]
    const now = new Date()
    const last7Start = new Date(now.getFullYear(), now.getMonth(), now.getDate() - 6).getTime()
    myReviews.forEach((r) => {
      const d = parseTime(r.createTime)
      if (!d) return
      if (d.getTime() >= last7Start) {
        const idx = (d.getDay() + 6) % 7 // 周一 = 0
        monthly[idx] += 1
      }
    })

    const prefix = '你的口味画像：'
    const summary =
      reviewCount === 0
        ? '你还没有足够的评价数据，写下几条真实评价后，系统会自动生成属于你的口味画像。'
        : `${prefix}已累计发表 ${reviewCount} 条评价，平均打分 ${avgGiven > 0 ? avgGiven.toFixed(1) : '—'} 分，收获 ${likeReceived} 个赞${
            tagNames.length ? `，偏好标签：${tagNames.join('、')}` : ''
          }，人均预算 ${budget}。`

    return {
      radar,
      summary,
      tags: tagNames.length ? tagNames.slice(0, 4) : reviewCount ? ['校园食客'] : ['新朋友'],
      budget,
      reviews: reviewCount,
      favorites: favoriteCount,
      monthly,
      points: toNum(pointsSummary?.balance),
      pointsLevel: pointsSummary
        ? {
            level: toNum(pointsSummary.level, 1),
            levelName: pointsSummary.levelName || '新手食客',
            totalEarned: toNum(pointsSummary.totalEarned),
            totalSpent: toNum(pointsSummary.totalSpent),
            nextLevelName: pointsSummary.nextLevelName || null,
            nextLevelAt: pointsSummary.nextLevelAt ?? null,
            levelProgress: toNum(pointsSummary.levelProgress)
          }
        : null,
      likesReceived: likeReceived,
      avgScore: avgGiven > 0 ? avgGiven.toFixed(1) : '—',
      myReviews
    }
  },

  async addReview(payload) {
    const dims = payload.dimensions || {}
    const body = {
      dishId: payload.dishId,
      scoreTaste: dims.taste ?? 5,
      scorePrice: dims.portion ?? 5,
      scoreHygiene: dims.hygiene ?? 5,
      content: payload.content || '',
      isAnonymous: payload.isAnonymous ? 1 : 0,
      images: payload.images || []
    }
    const res = await API.post('/reviews', body)
    return toReview(res)
  },

  async likeReview(id) {
    try {
      const res = await API.post(`/reviews/${id}/like`, null, { silent: true })
      return { liked: true, likes: toNum(res?.likeCount) }
    } catch (e) {
      if (e.code === 409) {
        const res = await API.del(`/reviews/${id}/like`)
        return { liked: false, likes: toNum(res?.likeCount) }
      }
      throw e
    }
  },

  async reportReview(id, reason) {
    await API.post(`/reviews/${id}/report`, { reason: reason || '内容不实' })
    return { ok: true }
  },

  /* ------------------------------- 商家端 ------------------------------- */
  async getMerchantStalls() {
    const list = await API.get('/merchant/stalls')
    return (list || []).map((s) => ({
      id: String(s.id),
      name: s.name,
      canteenId: String(s.canteenId),
      canteenName: s.canteenName || '',
      dishCount: toNum(s.dishCount)
    }))
  },

  async getMerchantOverview() {
    await ensureLookups()
    const [stats, dishPage, trend, stalls] = await Promise.all([
      API.get('/merchant/stats'),
      API.get('/merchant/dishes', { page: 1, size: 50 }),
      API.get('/merchant/trend', { days: 7 }),
      API.get('/merchant/stalls').catch(() => [])
    ])
    const dishes = (dishPage?.records || []).map(toDish)
    const reviewPages = await Promise.all(
      dishes.map((d) =>
        API.get(`/merchant/dishes/${d.id}/reviews`, { page: 1, size: 50 }).catch(() => ({ records: [] }))
      )
    )
    const reviews = reviewPages
      .flatMap((p) => p?.records || [])
      .map(toReview)
      .sort((a, b) => String(b.createTime || '').localeCompare(String(a.createTime || '')))

    const pendingReply = reviews.filter((r) => !r.reply).length
    const kpis = [
      {
        label: '平均评分',
        value: toNum(stats?.avgScore).toFixed(2),
        delta: `共 ${toNum(stats?.reviewCount)} 条评价`,
        tone: 'brand'
      },
      {
        label: '好评率',
        value: `${toNum(stats?.goodRate).toFixed(1)}%`,
        delta: '综合分 ≥ 4 星',
        tone: 'sage'
      },
      {
        label: '在售菜品',
        value: `${toNum(stats?.onSaleCount)}/${toNum(stats?.dishCount)}`,
        delta: `${(stalls || []).length} 个窗口`,
        tone: 'gold'
      },
      {
        label: '待回复评价',
        value: String(pendingReply),
        delta: pendingReply ? '建议 24h 内回复' : '已全部回复',
        tone: 'ink'
      }
    ]
    const trendList = (trend || []).map((t) => ({
      date: String(t.date || '').slice(5),
      rate: toNum(t.rate),
      count: toNum(t.count)
    }))
    const hotDishes = (stats?.topDishes || []).map((d) => ({
      name: d.name,
      count: toNum(d.reviewCount),
      rating: toNum(d.avgScore),
      heat: Math.round(toNum(d.avgScore) * 10 + toNum(d.reviewCount) * 1.5 + toNum(d.favoriteCount) * 2)
    }))
    const stallList = (stalls || []).map((s) => ({
      id: String(s.id),
      name: s.name,
      canteenName: s.canteenName || ''
    }))
    return {
      kpis,
      trend: trendList,
      keywords: countKeywords(reviews),
      hotDishes,
      dishes,
      reviews,
      stalls: stallList
    }
  },

  async setDishStatus(dishId, status) {
    const value = status ? 1 : 0
    await API.put(`/merchant/dishes/${dishId}/status`, { status: value })
    return { status: value === 1 ? 'on' : 'off' }
  },

  async createDish(payload) {
    await ensureLookups()
    const body = {
      stallId: payload.stallId || undefined,
      name: payload.name,
      price: toNum(payload.price),
      category: payload.category || undefined,
      description: payload.desc ?? payload.description ?? '',
      coverImg: payload.coverImg || undefined,
      spicyLevel: payload.spicyLevel != null ? toNum(payload.spicyLevel) : 0,
      tagIds: payload.tagIds
    }
    const res = await API.post('/merchant/dishes', body)
    return toDish(res)
  },

  async updateDish(id, payload) {
    await ensureLookups()
    const body = {
      stallId: payload.stallId || undefined,
      name: payload.name,
      price: toNum(payload.price),
      category: payload.category || undefined,
      description: payload.desc ?? payload.description ?? undefined,
      coverImg: payload.coverImg || undefined,
      spicyLevel: payload.spicyLevel != null ? toNum(payload.spicyLevel) : undefined,
      tagIds: payload.tagIds
    }
    const res = await API.put(`/merchant/dishes/${id}`, body)
    return toDish(res)
  },

  async deleteDish(id) {
    const res = await API.del(`/merchant/dishes/${id}`)
    return { removed: Boolean(res?.removed), id: String(res?.id ?? id) }
  },

  async replyReview({ reviewId, content }) {
    const res = await API.put(`/merchant/reviews/${reviewId}/reply`, { content })
    return { ok: true, reply: res?.reply || content, review: toReview(res) }
  },

  /* ------------------------------- 管理端 ------------------------------- */
  async getAdminOverview() {
    const [overview, trend, dist, ranking, canteens] = await Promise.all([
      API.get('/admin/stats/overview'),
      API.get('/admin/stats/trend', { days: 14 }),
      API.get('/admin/stats/score-distribution'),
      API.get('/admin/stats/ranking', { topN: 6 }),
      API.get('/admin/stats/canteens')
    ])
    const fmt = (n) => toNum(n).toLocaleString('zh-CN')
    const pending = toNum(overview?.pendingReviewCount)
    const kpis = [
      {
        label: '注册用户',
        value: fmt(overview?.userCount),
        delta: `今日新增 ${toNum(overview?.todayNewUserCount)}`,
        tone: 'brand'
      },
      {
        label: '在售菜品',
        value: fmt(overview?.dishCount),
        delta: `${(canteens || []).length} 个食堂`,
        tone: 'sage'
      },
      {
        label: '累计评价',
        value: fmt(overview?.reviewCount),
        delta: `今日新增 ${toNum(overview?.todayReviewCount)} 条`,
        tone: 'gold'
      },
      {
        label: '待审核',
        value: String(pending),
        delta: pending > 0 ? '需 24h 内处理' : '已全部处理',
        tone: 'ink'
      }
    ]
    const totalDist = (dist || []).reduce((s, d) => s + toNum(d.count), 0)
    const ratingDist = [5, 4, 3, 2, 1].map((star) => {
      const row = (dist || []).find((d) => toNum(d.score) === star)
      const count = toNum(row?.count)
      return {
        name: `${star} 星`,
        value: totalDist ? Math.round((count / totalDist) * 1000) / 10 : 0,
        count
      }
    })
    const hotDishes = (ranking || []).map((r) => ({
      name: r.name,
      value: Math.round(toNum(r.heat)),
      score: toNum(r.avgScore),
      reviewCount: toNum(r.reviewCount)
    }))
    const indicators = ['口味', '卫生', '性价比', '热度', '好评率']
    const series = (canteens || []).map((c) => ({
      name: c.name,
      values: [
        Math.round(toNum(c.avgTaste) * 20),
        Math.round(toNum(c.avgHygiene) * 20),
        Math.round(toNum(c.avgPrice) * 20),
        Math.min(100, Math.round(toNum(c.reviewCount) * 20)),
        Math.round(toNum(c.goodRate))
      ]
    }))
    const trendList = (trend || []).map((t) => ({
      date: String(t.date || '').slice(5),
      value: toNum(t.count)
    }))
    const avgDaily = trendList.length
      ? Math.round(trendList.reduce((s, t) => s + t.value, 0) / trendList.length)
      : 0
    return {
      kpis,
      hotDishes,
      ratingDist,
      canteenSatisfaction: { indicators, series },
      trend: trendList,
      pending,
      pendingReports: toNum(overview?.pendingReportCount),
      avgDaily
    }
  },

  async getAuditList() {
    await ensureLookups()
    const res = await API.get('/admin/reviews', { status: 0, page: 1, size: 50 })
    return (res?.records || []).map((r) => ({ ...toReview(r), risk: riskOf(r.content || '') }))
  },

  async auditReview({ reviewId, action }) {
    const approve = action === 'approve'
    await API.put(`/admin/reviews/${reviewId}/audit`, {
      status: approve ? 1 : 2,
      auditRemark: approve ? '审核通过' : '不符合社区规范'
    })
    return { ok: true, status: approve ? 'approved' : 'rejected' }
  },

  async getUsers() {
    const res = await API.get('/admin/users', { page: 1, size: 100 })
    return (res?.records || []).map((u) => ({
      id: String(u.id),
      name: u.nickname || u.username,
      account: u.username,
      role: ROLE_TEXT[u.role] || u.role,
      college: u.phone ? String(u.phone).replace(/^(\d{3})\d{4}(\d{4})$/, '$1****$2') : '未填写',
      reviews: '-',
      status: toNum(u.status, 1) === 1 ? '正常' : '限制中',
      joined: String(u.createTime || '').slice(0, 10)
    }))
  },

  async toggleUserStatus(userId, status) {
    const value = status ? 1 : 0
    await API.put(`/admin/users/${userId}/status`, { status: value })
    return { status: value === 1 ? '正常' : '限制中' }
  },

  async resetUserPassword(userId) {
    const res = await API.put(`/admin/users/${userId}/reset-password`)
    return { password: res?.password || '123456' }
  },

  async getAllDishesForAdmin() {
    await ensureLookups()
    const res = await API.get('/admin/dishes', { page: 1, size: 100 })
    return (res?.records || []).map(toDish)
  },

  /* ----------------------------- 消息通知中心 ----------------------------- */
  async getNotifications(params = {}) {
    return API.get('/notifications', params)
  },
  async getUnreadNotificationCount() {
    const res = await API.get('/notifications/unread-count', undefined, { silent: true })
    return toNum(res?.count)
  },
  async readNotification(id) {
    await API.put(`/notifications/${id}/read`)
    return true
  },
  async readAllNotifications() {
    const res = await API.put('/notifications/read-all')
    return toNum(res?.updated)
  },

  /* ----------------------------- 食安整改工单 ----------------------------- */
  async getWorkOrders(params = {}) {
    return API.get('/workorders', params)
  },
  async getWorkOrderStats() {
    return API.get('/workorders/stats')
  },
  async getWorkOrderDetail(id) {
    return API.get(`/workorders/${id}`)
  },
  async createWorkOrder(data) {
    return API.post('/workorders', data)
  },
  async startWorkOrder(id, remark = '') {
    return API.post(`/workorders/${id}/start`, { remark })
  },
  async rectifyWorkOrder(id, measure) {
    return API.post(`/workorders/${id}/rectify`, { measure })
  },
  async confirmWorkOrder(id, accepted, remark = '') {
    return API.post(`/workorders/${id}/confirm`, { accepted, remark })
  },
  async closeWorkOrder(id, remark = '') {
    return API.post(`/workorders/${id}/close`, { remark })
  },
  async scanOverdueWorkOrders() {
    return API.post('/workorders/scan-timeout')
  },

  /* ----------------------------- RBAC 与审计 ----------------------------- */
  async getRbacRoles() {
    return API.get('/admin/rbac/roles')
  },
  async getRbacPermissions() {
    return API.get('/admin/rbac/permissions')
  },
  async updateRolePermissions(code, permissionCodes) {
    await API.put(`/admin/rbac/roles/${code}/permissions`, { permissionCodes })
    return true
  },
  async updateRole(code, data) {
    await API.put(`/admin/rbac/roles/${code}`, data)
    return true
  },
  async getAuditLogs(params = {}) {
    return API.get('/admin/audit-logs', params)
  },

  /* --------------------------- 推荐评估与系统状态 --------------------------- */
  async getRecommendAnalytics(days = 7) {
    return API.get('/admin/stats/recommend', { days })
  },
  async getSystemStatus() {
    return API.get('/admin/system/status')
  },

  /* ----------------------------- AI 智能助手预留 ----------------------------- */
  async getAiStatus() {
    return API.get('/ai/status', undefined, { silent: true })
  },
  async aiChat(data) {
    return API.post('/ai/chat', data)
  },
  async getAiHistory(sessionId) {
    return API.get('/ai/history', sessionId ? { sessionId } : undefined)
  },

  /* --------------------------- 美食积分 --------------------------- */
  async getPointsSummary() {
    return API.get('/points/summary')
  },
  async getPointsLedger(params = {}) {
    return API.get('/points/ledger', params)
  },
  async getPointsRules() {
    return API.get('/points/rules', undefined, { silent: true })
  },
  async getPointsRewards() {
    return API.get('/points/rewards', undefined, { silent: true })
  },
  async redeemPoints(rewardId) {
    return API.post('/points/redeem', { rewardId })
  },
  async getPointsRedemptions(params = {}) {
    return API.get('/points/redemptions', params)
  },
  async getPointsLeaderboard(limit = 10) {
    return API.get('/points/leaderboard', { limit }, { silent: true })
  }
}

/* ========================================================================== */
/*                                  统一导出                                   */
/* ========================================================================== */

const MOCK_SHIMS = {
  async getPlatformStats() {
    const h = await mockApi.getHome()
    return {
      users: 2846,
      canteens: h.stats.canteens,
      stalls: 126,
      dishes: h.stats.dishes,
      reviews: h.stats.reviews,
      goodRate: h.stats.goodRate
    }
  },
  async getMerchantStalls() {
    return [{ id: 's1', name: '川湘小炒', canteenName: '桂香园', canteenId: 'c1' }]
  },
  async setDishStatus(dishId) {
    return mockApi.toggleDishStatus(dishId)
  },
  async resetUserPassword() {
    return { password: '123456' }
  }
}

function pick(name) {
  return (...args) => {
    if (!USE_MOCK) return real[name](...args)
    if (typeof mockApi[name] === 'function') return mockApi[name](...args)
    if (typeof MOCK_SHIMS[name] === 'function') return MOCK_SHIMS[name](...args)
    return Promise.reject(new Error(`Mock 模式暂未实现 ${name}`))
  }
}

/* 登录 */
export const login = pick('login')
export const getPlatformStats = pick('getPlatformStats')

/* 前台 */
export const getCatalog = pick('getCatalog')
export const getHome = pick('getHome')
export const getDishes = pick('getDishes')
export const getDish = pick('getDish')
export const getReviews = pick('getReviews')
export const getFeed = pick('getFeed')
export const toggleFavorite = pick('toggleFavorite')
export const getFavorites = pick('getFavorites')
export const getPersona = pick('getPersona')
export const addReview = pick('addReview')
export const likeReview = pick('likeReview')
export const reportReview = pick('reportReview')

/* 商家端 */
export const getMerchantOverview = pick('getMerchantOverview')
export const getMerchantStalls = pick('getMerchantStalls')
export const setDishStatus = pick('setDishStatus')
export const createDish = pick('createDish')
export const updateDish = pick('updateDish')
export const deleteDish = pick('deleteDish')
export const replyReview = pick('replyReview')

/* 管理端 */
export const getAdminOverview = pick('getAdminOverview')
export const getAuditList = pick('getAuditList')
export const auditReview = pick('auditReview')
export const getUsers = pick('getUsers')
export const toggleUserStatus = pick('toggleUserStatus')
export const resetUserPassword = pick('resetUserPassword')
export const getAllDishesForAdmin = pick('getAllDishesForAdmin')

/* 消息通知中心 */
export const getNotifications = pick('getNotifications')
export const getUnreadNotificationCount = pick('getUnreadNotificationCount')
export const readNotification = pick('readNotification')
export const readAllNotifications = pick('readAllNotifications')

/* 食安整改工单 */
export const getWorkOrders = pick('getWorkOrders')
export const getWorkOrderStats = pick('getWorkOrderStats')
export const getWorkOrderDetail = pick('getWorkOrderDetail')
export const createWorkOrder = pick('createWorkOrder')
export const startWorkOrder = pick('startWorkOrder')
export const rectifyWorkOrder = pick('rectifyWorkOrder')
export const confirmWorkOrder = pick('confirmWorkOrder')
export const closeWorkOrder = pick('closeWorkOrder')
export const scanOverdueWorkOrders = pick('scanOverdueWorkOrders')

/* RBAC 与审计 */
export const getRbacRoles = pick('getRbacRoles')
export const getRbacPermissions = pick('getRbacPermissions')
export const updateRolePermissions = pick('updateRolePermissions')
export const updateRole = pick('updateRole')
export const getAuditLogs = pick('getAuditLogs')

/* 推荐评估与系统状态 */
export const getRecommendAnalytics = pick('getRecommendAnalytics')
export const getSystemStatus = pick('getSystemStatus')

/* AI 助手预留 */
export const getAiStatus = pick('getAiStatus')
export const aiChat = pick('aiChat')
export const getAiHistory = pick('getAiHistory')

/* 美食积分 */
export const getPointsSummary = pick('getPointsSummary')
export const getPointsLedger = pick('getPointsLedger')
export const getPointsRules = pick('getPointsRules')
export const getPointsRewards = pick('getPointsRewards')
export const redeemPoints = pick('redeemPoints')
export const getPointsRedemptions = pick('getPointsRedemptions')
export const getPointsLeaderboard = pick('getPointsLeaderboard')

/* 推荐点击埋点（失败静默，不阻塞页面跳转，仅登录用户调用） */
export function trackRecommendClick(dishId, strategy) {
  return API.post('/recommend/feedback', { dishId, action: 'CLICK', strategy }, { silent: true }).catch(() => null)
}