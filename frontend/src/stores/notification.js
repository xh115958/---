import { defineStore } from 'pinia'
import { getUnreadNotificationCount } from '@/api'

/**
 * 顶栏未读消息角标。各布局在挂载、路由切换、完成业务操作后调用 load() 刷新。
 */
export const useNotificationStore = defineStore('notification', {
  state: () => ({
    unread: 0
  }),

  actions: {
    async load() {
      try {
        this.unread = await getUnreadNotificationCount()
      } catch (e) {
        /* 未登录或网络异常时保持原值 */
      }
    },
    setUnread(value) {
      this.unread = Math.max(0, Number(value) || 0)
    },
    decrease(step = 1) {
      this.unread = Math.max(0, this.unread - step)
    },
    reset() {
      this.unread = 0
    }
  }
})