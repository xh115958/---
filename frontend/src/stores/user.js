import { defineStore } from 'pinia'
import { login as loginApi, getMerchantStalls } from '@/api'

const TOKEN_KEY = 'campus_food_token'
const USER_KEY = 'campus_food_user'

function readUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch (e) {
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    info: readUser(),
    loading: false
  }),

  getters: {
    isLogin: (s) => Boolean(s.token),
    role: (s) => s.info?.role || 'guest',
    displayName: (s) => s.info?.nickname || '',
    isStudent: (s) => s.info?.role === 'student',
    isMerchant: (s) => s.info?.role === 'merchant',
    isAdmin: (s) => s.info?.role === 'admin',
    isManager: (s) => s.info?.role === 'manager',
    initials: (s) => (s.info?.nickname || '客').slice(0, 1),
    homePath: (s) => {
      if (s.info?.role === 'merchant') return '/merchant/dashboard'
      if (s.info?.role === 'admin') return '/admin/dashboard'
      if (s.info?.role === 'manager') return '/manager/workorders'
      return '/'
    }
  },

  actions: {
    async login(payload) {
      this.loading = true
      try {
        const res = await loginApi(payload)
        this.token = res.token
        localStorage.setItem(TOKEN_KEY, res.token)
        let info = res.user
        // 商家账号补充所属窗口信息（用于后台顶栏副标题）
        if (info.role === 'merchant') {
          try {
            const stalls = await getMerchantStalls()
            if (stalls.length) {
              info = {
                ...info,
                college: `${stalls[0].canteenName ? stalls[0].canteenName + ' · ' : ''}${stalls[0].name}`,
                stallId: stalls[0].id
              }
            }
          } catch (e) {
            /* 忽略窗口信息补充失败 */
          }
        }
        this.info = info
        localStorage.setItem(USER_KEY, JSON.stringify(info))
        return info
      } finally {
        this.loading = false
      }
    },

    logout() {
      this.token = ''
      this.info = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    }
  }
})