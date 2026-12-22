/* ==========================================================================
   Mock 服务层
   - 所有函数返回 Promise，模拟网络延时
   - 收藏 / 点赞 / 新增评价 / 上下架 / 审核结果 均持久化到 localStorage，
     刷新页面后依然保留，演示时更真实
   - 后端就绪后把 .env 中 VITE_USE_MOCK 设为 false 即可整体切换到真实接口
   ========================================================================== */
import {
  canteens,
  categories,
  tags,
  dishes,
  reviews,
  demoAccounts,
  persona,
  userRows,
  platformStats,
  merchantOverview,
  adminOverview
} from './data'

const STORAGE_KEY = 'campus_food_mock_v1'

const defaults = {
  favorites: ['d2', 'd10'],
  liked: [],
  addedReviews: [],
  dishStatus: {},
  reviewStatus: {},
  userStatus: {},
  replyMap: {}
}

function loadState() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (raw) return { ...defaults, ...JSON.parse(raw) }
  } catch (e) {
    /* ignore */
  }
  return { ...defaults }
}

const state = loadState()

function persist() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
  } catch (e) {
    /* ignore */
  }
}

const delay = (ms = 260) => new Promise((resolve) => setTimeout(resolve, ms))

/* ------------------------------- 数据组装 ------------------------------- */

function canteenById(id) {
  return canteens.find((c) => c.id === id)
}

function decorate(dish) {
  const canteen = canteenById(dish.canteenId)
  return {
    ...dish,
    status: state.dishStatus[dish.id] || dish.status,
    favorite: state.favorites.includes(dish.id),
    accent: canteen?.accent || '#F05423',
    canteenAlias: canteen?.alias || ''
  }
}

function allDishes() {
  return dishes.map(decorate)
}

function allReviews() {
  return [
    ...state.addedReviews.map((r) => ({
      ...r,
      status: state.reviewStatus[r.id] || r.status,
      liked: state.liked.includes(r.id),
      likes: r.likes + (state.liked.includes(r.id) ? 1 : 0)
    })),
    ...reviews.map((r) => ({
      ...r,
      status: state.reviewStatus[r.id] || r.status,
      reply: state.replyMap[r.id] ?? r.reply,
      liked: state.liked.includes(r.id),
      likes: r.likes + (state.liked.includes(r.id) ? 1 : 0)
    }))
  ]
}

function scoreOf(dish, sort) {
  if (sort === 'rating') return dish.rating
  if (sort === 'hot') return dish.saleCount
  // 综合：评分 + 热度归一 + 评价量
  return dish.rating * 10 + (dish.saleCount / 2000) * 3 + Math.min(dish.reviewCount / 400, 1)
}

/* ------------------------------- 业务接口 ------------------------------- */

export const mockApi = {
  /* 登录 */
  async login({ account, password, role }) {
    await delay(420)
    const user = demoAccounts.find(
      (u) => u.account === account.trim() && u.password === password
    )
    if (!user) {
      const err = new Error('账号或密码错误，试试页面上的演示账号')
      err.code = 401
      throw err
    }
    if (role && role !== user.role) {
      const err = new Error(`该账号不是${role === 'merchant' ? '商家' : role === 'admin' ? '管理员' : '学生'}身份`)
      err.code = 403
      throw err
    }
    return {
      token: `mock-token-${user.account}-${Date.now()}`,
      user: { ...user }
    }
  },

  /* 目录：食堂 / 分类 / 标签 */
  async getCatalog() {
    await delay(120)
    return { canteens, categories, tags }
  },

  /* 菜品检索（食堂、分类、标签、价格、关键词、排序、分页） */
  async getDishes(query = {}) {
    await delay(300)
    const {
      keyword = '',
      canteenId = '',
      category = '',
      tag = '',
      minPrice = 0,
      maxPrice = 30,
      sort = 'recommend',
      page = 1,
      size = 9,
      onlyAvailable = false
    } = query

    let list = allDishes()

    if (keyword.trim()) {
      const kw = keyword.trim().toLowerCase()
      list = list.filter(
        (d) =>
          d.name.toLowerCase().includes(kw) ||
          d.tags.join('').toLowerCase().includes(kw) ||
          d.window.toLowerCase().includes(kw) ||
          d.canteenName.toLowerCase().includes(kw)
      )
    }
    if (canteenId) list = list.filter((d) => d.canteenId === canteenId)
    if (category && category !== '全部') list = list.filter((d) => d.category === category)
    if (tag) list = list.filter((d) => d.tags.includes(tag))
    list = list.filter((d) => d.price >= minPrice && d.price <= maxPrice)
    if (onlyAvailable) list = list.filter((d) => d.status === 'on')

    list.sort((a, b) => {
      if (sort === 'price-asc') return a.price - b.price
      if (sort === 'price-desc') return b.price - a.price
      return scoreOf(b, sort) - scoreOf(a, sort)
    })

    const total = list.length
    const start = (page - 1) * size
    return { list: list.slice(start, start + size), total, page, size }
  },

  /* 菜品详情 */
  async getDish(id) {
    await delay(200)
    const dish = allDishes().find((d) => d.id === id)
    if (!dish) {
      const err = new Error('菜品不存在或已下架')
      err.code = 404
      throw err
    }
    const related = allDishes()
      .filter((d) => d.id !== id && (d.canteenId === dish.canteenId || d.category === dish.category))
      .slice(0, 4)
    return { ...dish, related }
  },

  /* 某道菜的评价 */
  async getReviews({ dishId, page = 1, size = 6 }) {
    await delay(220)
    const list = allReviews()
      .filter((r) => r.dishId === dishId && r.status === 'approved')
      .sort((a, b) => b.likes - a.likes)
    const start = (page - 1) * size
    return { list: list.slice(start, start + size), total: list.length }
  },

  /* 全站最新评价（首页「大家都在吃」） */
  async getFeed(limit = 6) {
    await delay(200)
    const list = allReviews()
      .filter((r) => r.status === 'approved')
      .slice(0, limit)
      .map((r) => {
        const dish = dishes.find((d) => d.id === r.dishId)
        return { ...r, dishImage: dish?.image, dishPrice: dish?.price }
      })
    return list
  },

  /* 首页聚合：统计、猜你喜欢、热榜、食堂 */
  async getHome() {
    await delay(320)
    const list = allDishes().filter((d) => d.status === 'on')
    const guess = list
      .slice()
      .sort((a, b) => b.rating + b.saleCount / 5000 - (a.rating + a.saleCount / 5000))
      .slice(0, 6)
      .map((d, i) => ({
        ...d,
        reason: d.recommend || `和你口味相近的同学好评率 ${92 + (i % 5)}%`
      }))
    const ranking = list.slice().sort((a, b) => b.saleCount - a.saleCount).slice(0, 5)
    return {
      stats: platformStats,
      canteens,
      guess,
      ranking,
      trendingTags: ['减脂轻食', '川湘重口', '早餐热汤', '10 元吃饱']
    }
  },

  /* 收藏（想吃） */
  async toggleFavorite(dishId) {
    await delay(160)
    const idx = state.favorites.indexOf(dishId)
    if (idx > -1) state.favorites.splice(idx, 1)
    else state.favorites.unshift(dishId)
    persist()
    return { favorite: idx === -1, total: state.favorites.length }
  },

  async getFavorites() {
    await delay(180)
    return allDishes().filter((d) => state.favorites.includes(d.id))
  },

  /* 个人中心 */
  async getPersona() {
    await delay(240)
    return {
      ...persona,
      favorites: state.favorites.length,
      myReviews: allReviews().filter((r) => r.userName === '亢同学')
    }
  },

  /* 新增评价 */
  async addReview(payload) {
    await delay(520)
    const dish = dishes.find((d) => d.id === payload.dishId)
    const item = {
      id: `r_new_${Date.now()}`,
      dishId: payload.dishId,
      dishName: dish?.name || '',
      userName: '亢同学',
      userLevel: '美食家 Lv.4',
      rating: payload.rating,
      dimensions: payload.dimensions,
      content: payload.content,
      images: payload.images || [],
      likes: 0,
      liked: false,
      time: '刚刚',
      status: 'pending',
      reply: ''
    }
    state.addedReviews.unshift(item)
    state.reviewStatus[item.id] = 'pending'
    persist()
    return item
  },

  /* 点赞 / 举报 */
  async likeReview(id) {
    await delay(120)
    const idx = state.liked.indexOf(id)
    if (idx > -1) state.liked.splice(idx, 1)
    else state.liked.push(id)
    persist()
    return { liked: idx === -1 }
  },

  async reportReview() {
    await delay(200)
    return { ok: true }
  },

  /* 商家端 */
  async getMerchantOverview() {
    await delay(280)
    const ownDishes = dishes.filter((d) => d.canteenId === 'c1')
    const ownIds = ownDishes.map((d) => d.id)
    return {
      ...merchantOverview,
      dishes: ownDishes.map((d) => decorate(d)),
      reviews: allReviews()
        .filter((r) => ownIds.includes(r.dishId) && r.status === 'approved')
        .sort((a, b) => (a.reply ? 1 : 0) - (b.reply ? 1 : 0))
    }
  },

  async toggleDishStatus(dishId) {
    await delay(200)
    const current = state.dishStatus[dishId] || dishes.find((d) => d.id === dishId)?.status
    const next = current === 'on' ? 'off' : 'on'
    state.dishStatus[dishId] = next
    persist()
    return { status: next }
  },

  async replyReview({ reviewId, content }) {
    await delay(320)
    state.replyMap[reviewId] = content
    persist()
    return { ok: true, reply: content }
  },

  /* 管理端 */
  async getAdminOverview() {
    await delay(300)
    return adminOverview
  },

  async getAuditList() {
    await delay(220)
    return allReviews().filter((r) => r.status === 'pending')
  },

  async auditReview({ reviewId, action }) {
    await delay(300)
    state.reviewStatus[reviewId] = action === 'approve' ? 'approved' : 'rejected'
    persist()
    return { ok: true, status: state.reviewStatus[reviewId] }
  },

  async getUsers() {
    await delay(220)
    return userRows.map((u) => ({
      ...u,
      status: state.userStatus[u.id] || u.status
    }))
  },

  async toggleUserStatus(userId) {
    await delay(200)
    const target = userRows.find((u) => u.id === userId)
    const current = state.userStatus[userId] || target.status
    const next = current === '正常' ? '限制中' : '正常'
    state.userStatus[userId] = next
    persist()
    return { status: next }
  },

  async getAllDishesForAdmin() {
    await delay(200)
    return allDishes()
  }
}

export default mockApi