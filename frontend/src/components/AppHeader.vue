<template>
  <header class="header" :class="{ 'header--solid': scrolled }">
    <div class="page header__inner">
      <router-link to="/" class="brand">
        <span class="brand__mark">食</span>
        <span class="brand__text">
          <strong>食光</strong>
          <em>CAMPUS FOOD</em>
        </span>
      </router-link>

      <nav class="nav">
        <router-link v-for="item in navList" :key="item.to" :to="item.to" class="nav__link">
          {{ item.label }}
        </router-link>
      </nav>

      <div class="search">
        <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="2">
          <circle cx="11" cy="11" r="7" />
          <path d="m20 20-3.2-3.2" stroke-linecap="round" />
        </svg>
        <input
          v-model="keyword"
          type="text"
          placeholder="搜索菜品、窗口或食堂"
          @keyup.enter="handleSearch"
        />
        <button v-if="keyword" class="search__clear" @click="keyword = ''">×</button>
      </div>

      <div class="actions">
        <router-link to="/me?tab=fav" class="action-btn" title="想吃清单">
          <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M12 20s-7.2-4.4-9-9a4.8 4.8 0 0 1 9-2.6A4.8 4.8 0 0 1 21 11c-1.8 4.6-9 9-9 9Z" stroke-linejoin="round" />
          </svg>
          <span v-if="favorite.count" class="badge">{{ favorite.count }}</span>
        </router-link>

        <router-link v-if="user.isLogin" to="/notifications" class="action-btn" title="消息中心">
          <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M18 8a6 6 0 1 0-12 0c0 7-3 8-3 8h18s-3-1-3-8M13.7 20a2 2 0 0 1-3.4 0" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          <span v-if="notice.unread" class="badge">{{ notice.unread > 99 ? '99+' : notice.unread }}</span>
        </router-link>

        <el-dropdown v-if="user.isLogin" trigger="click" @command="handleCommand">
          <div class="account">
            <span class="avatar" :style="{ background: user.info?.avatar || '#F05423' }">{{ user.initials }}</span>
            <span class="account__meta">
              <b>{{ user.displayName }}</b>
              <i>{{ roleLabel }}</i>
            </span>
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2">
              <path d="m6 9 6 6 6-6" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="me">个人中心</el-dropdown-item>
              <el-dropdown-item command="notifications">消息中心</el-dropdown-item>
              <el-dropdown-item v-if="user.isMerchant" command="merchant">商家后台</el-dropdown-item>
              <el-dropdown-item v-if="user.isManager" command="manager">食堂后台</el-dropdown-item>
              <el-dropdown-item v-if="user.isAdmin" command="admin">管理后台</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>

        <router-link v-else to="/login" class="btn btn--primary btn--sm login-btn">登录</router-link>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useFavoriteStore } from '@/stores/favorite'
import { useNotificationStore } from '@/stores/notification'

const user = useUserStore()
const favorite = useFavoriteStore()
const notice = useNotificationStore()
const router = useRouter()
const route = useRoute()

const keyword = ref(route.query.keyword || '')
const scrolled = ref(false)

const navList = computed(() => {
  const base = [
    { label: '首页', to: '/' },
    { label: '找菜', to: '/dishes' },
    { label: '个人中心', to: '/me' }
  ]
  if (user.isMerchant) base.push({ label: '商家后台', to: '/merchant/dashboard' })
  if (user.isManager) base.push({ label: '食堂后台', to: '/manager/workorders' })
  if (user.isAdmin) base.push({ label: '管理后台', to: '/admin/dashboard' })
  return base
})

const roleLabel = computed(() => {
  if (user.isMerchant) return '商家账号'
  if (user.isManager) return '食堂负责人'
  if (user.isAdmin) return '管理员'
  return user.info?.level || '学生'
})

function onScroll() {
  scrolled.value = window.scrollY > 12
}

function handleSearch() {
  router.push({ path: '/dishes', query: keyword.value ? { keyword: keyword.value } : {} })
}

function handleCommand(cmd) {
  if (cmd === 'logout') {
    user.logout()
    notice.reset()
    ElMessage.success('已退出登录')
    router.push('/')
    return
  }
  if (cmd === 'notifications') return router.push('/notifications')
  if (cmd === 'merchant') return router.push('/merchant/dashboard')
  if (cmd === 'manager') return router.push('/manager/workorders')
  if (cmd === 'admin') return router.push('/admin/dashboard')
  router.push('/me')
}

watch(
  () => route.fullPath,
  () => {
    if (user.isLogin) notice.load()
  }
)

onMounted(() => {
  onScroll()
  window.addEventListener('scroll', onScroll, { passive: true })
  favorite.load()
  if (user.isLogin) notice.load()
})

onBeforeUnmount(() => window.removeEventListener('scroll', onScroll))
</script>

<style scoped>
.header {
  position: sticky;
  top: 0;
  z-index: 50;
  transition: background 0.25s ease, box-shadow 0.25s ease, border-color 0.25s ease;
  border-bottom: 1px solid transparent;
}

.header--solid {
  background: rgba(250, 246, 239, 0.82);
  backdrop-filter: saturate(180%) blur(18px);
  border-bottom-color: var(--line);
  box-shadow: 0 8px 30px -22px rgba(31, 26, 20, 0.5);
}

.header__inner {
  height: 76px;
  display: flex;
  align-items: center;
  gap: 32px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.brand__mark {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 19px;
  font-weight: 700;
  background: linear-gradient(140deg, #ff9a52, #f05423 60%, #cf3d10);
  box-shadow: 0 10px 20px -10px rgba(240, 84, 35, 0.9);
}

.brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.05;
}
.brand__text strong {
  font-size: 19px;
  letter-spacing: 0.06em;
  font-weight: 800;
}
.brand__text em {
  font-style: normal;
  font-size: 9px;
  letter-spacing: 0.22em;
  color: var(--ink-3);
  margin-top: 3px;
}

.nav {
  display: flex;
  align-items: center;
  gap: 4px;
}

.nav__link {
  position: relative;
  padding: 8px 14px;
  border-radius: 99px;
  font-size: 14px;
  color: var(--ink-2);
  font-weight: 500;
  transition: all 0.18s ease;
  white-space: nowrap;
}

.nav__link:hover {
  color: var(--ink);
  background: rgba(255, 255, 255, 0.75);
}

.nav__link.router-link-exact-active {
  color: var(--brand-deep);
  background: var(--brand-soft);
  font-weight: 600;
}

.search {
  flex: 1;
  max-width: 320px;
  height: 42px;
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 0 14px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.8);
  border: 1px solid var(--line);
  color: var(--ink-3);
  transition: all 0.2s ease;
}

.search:focus-within {
  border-color: var(--brand-soft-2);
  background: #fff;
  box-shadow: 0 0 0 4px rgba(240, 84, 35, 0.08);
  color: var(--brand);
}

.search input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: 13.5px;
  color: var(--ink);
  font-family: inherit;
}

.search input::placeholder {
  color: var(--ink-4);
}

.search__clear {
  border: none;
  background: transparent;
  color: var(--ink-4);
  cursor: pointer;
  font-size: 16px;
  line-height: 1;
}

.actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

.action-btn {
  position: relative;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: var(--ink-2);
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.7);
  transition: all 0.18s ease;
}

.action-btn:hover {
  color: var(--brand);
  border-color: var(--brand-soft-2);
  background: var(--brand-soft);
}

.badge {
  position: absolute;
  top: -3px;
  right: -3px;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border-radius: 99px;
  background: var(--brand);
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  display: grid;
  place-items: center;
  border: 2px solid var(--bg);
}

.account {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 5px 12px 5px 5px;
  border-radius: 99px;
  border: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.75);
  cursor: pointer;
  color: var(--ink-3);
  transition: all 0.18s ease;
}

.account:hover {
  border-color: var(--line-strong);
  background: #fff;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 13px;
  font-weight: 700;
}

.account__meta {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}
.account__meta b {
  font-size: 12.5px;
  color: var(--ink);
  font-weight: 600;
  max-width: 108px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.account__meta i {
  font-style: normal;
  font-size: 10.5px;
  color: var(--ink-3);
}

.login-btn {
  height: 38px;
  padding: 0 20px;
}

@media (max-width: 1080px) {
  .search {
    display: none;
  }
  .header__inner {
    gap: 18px;
  }
}

@media (max-width: 820px) {
  .nav {
    display: none;
  }
  .account__meta {
    display: none;
  }
  .brand__text em {
    display: none;
  }
  .header__inner {
    height: 66px;
  }
}
</style>