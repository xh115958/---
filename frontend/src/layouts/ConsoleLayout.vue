<template>
  <div class="console">
    <aside class="aside">
      <router-link to="/" class="aside__brand">
        <span class="mark">食</span>
        <span class="aside__brand-text">
          <b>食光</b>
          <em>{{ consoleTitle }}</em>
        </span>
      </router-link>

      <nav class="aside__nav">
        <router-link
          v-for="m in menu"
          :key="m.to"
          :to="m.to"
          class="aside__item"
          :class="{ 'aside__item--on': route.path === m.to }"
        >
          <svg viewBox="0 0 24 24" width="17" height="17" fill="none" stroke="currentColor" stroke-width="1.8">
            <path :d="m.icon" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          {{ m.label }}
        </router-link>
      </nav>

      <div class="aside__foot">
        <router-link to="/" class="aside__back">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M19 12H5m6 6-6-6 6-6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          返回前台
        </router-link>

        <div class="aside__user">
          <span class="aside__avatar" :style="{ background: user.info?.avatar || '#F05423' }">{{ user.initials }}</span>
          <span class="aside__user-meta">
            <b>{{ user.displayName }}</b>
            <i>{{ roleTitle }}</i>
          </span>
          <button class="aside__logout" title="退出登录" @click="logout">
            <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M15 17l5-5-5-5M20 12H9M12 4H6a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </button>
        </div>
      </div>
    </aside>

    <div class="console__main">
      <header class="topbar">
        <div>
          <h1>{{ route.meta.title }}</h1>
          <p>{{ subtitle }}</p>
        </div>
        <div class="topbar__right">
          <router-link to="/notifications" class="topbar__bell" title="消息中心">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8">
              <path d="M18 8a6 6 0 1 0-12 0c0 7-3 8-3 8h18s-3-1-3-8M13.7 20a2 2 0 0 1-3.4 0" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            <span v-if="notice.unread" class="topbar__dot">{{ notice.unread > 99 ? '99+' : notice.unread }}</span>
          </router-link>
          <span class="topbar__date">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8">
              <rect x="4" y="5" width="16" height="16" rx="3" />
              <path d="M8 3v4m8-4v4M4 11h16" stroke-linecap="round" />
            </svg>
            {{ todayText }}
          </span>
          <span class="topbar__badge">
            <span class="live"></span>
            数据实时同步
          </span>
        </div>
      </header>

      <div class="console__body">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </div>
    </div>
    <AiAssistant />
  </div>
</template>

<script setup>
import { computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useNotificationStore } from '@/stores/notification'
import AiAssistant from '@/components/AiAssistant.vue'

const route = useRoute()
const router = useRouter()
const user = useUserStore()
const notice = useNotificationStore()

const isAdmin = computed(() => route.meta.console === 'admin')
const isManager = computed(() => route.meta.console === 'manager')

const consoleTitle = computed(() => {
  if (isAdmin.value) return '管理后台'
  if (isManager.value) return '食堂后台'
  return '商家后台'
})

const roleTitle = computed(() => {
  if (user.isAdmin) return '管理员'
  if (user.isManager) return '食堂负责人'
  return '商家账号'
})

const menu = computed(() => {
  if (isAdmin.value) {
    return [
      { to: '/admin/dashboard', label: '数据看板', icon: 'M4 20V10m6 10V4m6 16v-7' },
      { to: '/admin/audit', label: '评价审核', icon: 'M4 12l5 5L20 6' },
      { to: '/admin/users', label: '用户管理', icon: 'M16 20a4 4 0 0 0-8 0M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8ZM20 20a3 3 0 0 0-2-2.8' },
      { to: '/admin/workorders', label: '整改工单', icon: 'M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2M9 5a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2M8 12h8M8 16h5' },
      { to: '/admin/recommend', label: '推荐评估', icon: 'M4 17l5-6 4 3 6-8M4 20h16' },
      { to: '/admin/rbac', label: '角色权限', icon: 'M12 3l7 4v5c0 4.4-3 8-7 9-4-1-7-4.6-7-9V7l7-4Zm-2 9 1.5 1.5L14.5 10' },
      { to: '/admin/audit-logs', label: '操作审计', icon: 'M12 8v5l3 2M21 12a9 9 0 1 1-9-9 9 9 0 0 1 9 9Z' }
    ]
  }
  if (isManager.value) {
    return [
      { to: '/manager/workorders', label: '食堂工单', icon: 'M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2M9 5a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2M8 12h8M8 16h5' }
    ]
  }
  return [
    { to: '/merchant/dashboard', label: '经营概览', icon: 'M4 20V6a2 2 0 0 1 2-2h9l5 5v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2Zm4-4h8M8 12h8' },
    { to: '/merchant/dishes', label: '菜品管理', icon: 'M4 11h16a8 8 0 0 1-8 8 8 8 0 0 1-8-8Zm4-7v4m8-4v4' },
    { to: '/merchant/reviews', label: '评价与回复', icon: 'M20 15a3 3 0 0 1-3 3H8l-4 3V6a3 3 0 0 1 3-3h10a3 3 0 0 1 3 3v9Z' },
    { to: '/merchant/workorders', label: '整改工单', icon: 'M9 5H7a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2h-2M9 5a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2M8 12h8M8 16h5' }
  ]
})

const subtitle = computed(() => {
  if (isAdmin.value) return '全校食堂运营数据、食安工单与权限治理'
  if (isManager.value) return user.info?.nickname ? `${user.info.nickname} · 数据权限仅限所属食堂` : '食堂后台'
  return user.info?.college || '商家后台'
})

const WEEK_NAMES = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
const todayText = computed(() => {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${WEEK_NAMES[d.getDay()]}`
})

function logout() {
  user.logout()
  notice.reset()
  ElMessage.success('已退出登录')
  router.push('/login')
}

onMounted(() => {
  if (user.isLogin) notice.load()
})

watch(
  () => route.fullPath,
  () => {
    if (user.isLogin) notice.load()
  }
)
</script>

<style scoped>
.console {
  display: flex;
  min-height: 100vh;
  background: #f7f2ea;
}

.aside {
  width: 232px;
  flex-shrink: 0;
  position: sticky;
  top: 0;
  height: 100vh;
  padding: 22px 16px;
  display: flex;
  flex-direction: column;
  background: #fff;
  border-right: 1px solid var(--line);
}

.aside__brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 6px 6px 22px;
}

.mark {
  width: 36px;
  height: 36px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 17px;
  font-weight: 700;
  background: linear-gradient(140deg, #ff9a52, #f05423 60%, #cf3d10);
  box-shadow: 0 10px 20px -10px rgba(240, 84, 35, 0.85);
}

.aside__brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.aside__brand-text b {
  font-size: 16px;
  letter-spacing: 0.05em;
  font-weight: 800;
}

.aside__brand-text em {
  font-style: normal;
  font-size: 10px;
  color: var(--ink-3);
  letter-spacing: 0.1em;
}

.aside__nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.aside__item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 42px;
  padding: 0 12px;
  border-radius: 12px;
  font-size: 13.5px;
  color: var(--ink-2);
  transition: all 0.18s ease;
}

.aside__item:hover {
  background: #faf6ef;
  color: var(--ink);
}

.aside__item--on {
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-weight: 600;
}

.aside__foot {
  margin-top: auto;
  display: grid;
  gap: 14px;
}

.aside__back {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 12.5px;
  color: var(--ink-3);
  padding: 10px 12px;
  border-radius: 12px;
  border: 1px dashed var(--line-strong);
}

.aside__back:hover {
  color: var(--brand-deep);
  border-color: var(--brand-soft-2);
  background: var(--brand-soft);
}

.aside__user {
  display: flex;
  align-items: center;
  gap: 9px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}

.aside__avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  flex-shrink: 0;
}

.aside__user-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
  min-width: 0;
}

.aside__user-meta b {
  font-size: 12px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.aside__user-meta i {
  font-style: normal;
  font-size: 10.5px;
  color: var(--ink-3);
}

.aside__logout {
  margin-left: auto;
  width: 28px;
  height: 28px;
  border-radius: 8px;
  border: none;
  background: transparent;
  color: var(--ink-4);
  cursor: pointer;
  display: grid;
  place-items: center;
}

.aside__logout:hover {
  color: var(--danger);
  background: #fdecec;
}

/* 主区 */
.console__main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  padding: 24px 32px 18px;
  flex-wrap: wrap;
}

.topbar h1 {
  font-size: 24px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.topbar p {
  font-size: 12.5px;
  color: var(--ink-3);
  margin-top: 4px;
}

.topbar__right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.topbar__bell {
  position: relative;
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: #fff;
  border: 1px solid var(--line);
  color: var(--ink-2);
  transition: all 0.18s ease;
}

.topbar__bell:hover {
  color: var(--brand);
  border-color: var(--brand-soft-2);
  background: var(--brand-soft);
}

.topbar__dot {
  position: absolute;
  top: -4px;
  right: -4px;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border-radius: 99px;
  background: var(--brand);
  color: #fff;
  font-size: 9.5px;
  font-weight: 700;
  display: grid;
  place-items: center;
  border: 2px solid #f7f2ea;
}

.topbar__date,
.topbar__badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 12px;
  border-radius: 99px;
  background: #fff;
  border: 1px solid var(--line);
  font-size: 11.5px;
  color: var(--ink-3);
}

.live {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #58b36f;
  box-shadow: 0 0 0 3px rgba(88, 179, 111, 0.16);
}

.console__body {
  padding: 6px 32px 40px;
  flex: 1;
}

@media (max-width: 900px) {
  .console {
    flex-direction: column;
  }
  .aside {
    width: 100%;
    height: auto;
    position: static;
    flex-direction: row;
    align-items: center;
    padding: 12px 16px;
    gap: 12px;
    overflow-x: auto;
    border-right: none;
    border-bottom: 1px solid var(--line);
  }
  .aside__brand {
    padding: 0;
  }
  .aside__nav {
    flex-direction: row;
  }
  .aside__item {
    white-space: nowrap;
    height: 36px;
  }
  .aside__foot {
    margin-left: auto;
    display: flex;
    align-items: center;
    gap: 10px;
  }
  .aside__back,
  .aside__user-meta {
    display: none;
  }
  .aside__user {
    border: none;
    padding: 0;
  }
  .topbar,
  .console__body {
    padding-left: 18px;
    padding-right: 18px;
  }
}
</style>