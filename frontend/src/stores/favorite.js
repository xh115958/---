import { defineStore } from 'pinia'
import { ElMessage } from 'element-plus'
import { toggleFavorite, getFavorites } from '@/api'
import { useUserStore } from './user'

export const useFavoriteStore = defineStore('favorite', {
  state: () => ({
    ids: [],
    items: [],
    loaded: false
  }),

  getters: {
    count: (s) => s.ids.length,
    has: (s) => (id) => s.ids.includes(id)
  },

  actions: {
    async load(force = false) {
      if (this.loaded && !force) return
      try {
        const list = await getFavorites()
        this.items = list
        this.ids = list.map((d) => d.id)
        this.loaded = true
      } catch (e) {
        this.loaded = true
      }
    },

    async toggle(dish) {
      const user = useUserStore()
      if (!user.isLogin) {
        ElMessage.warning('登录后才能收藏菜品哦')
        return false
      }
      const res = await toggleFavorite(dish.id)
      if (res.favorite) {
        this.ids.unshift(dish.id)
        this.items.unshift(dish)
        ElMessage.success('已加入「想吃清单」')
      } else {
        this.ids = this.ids.filter((id) => id !== dish.id)
        this.items = this.items.filter((d) => d.id !== dish.id)
        ElMessage.info('已从清单移除')
      }
      return res.favorite
    }
  }
})