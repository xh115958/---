<template>
  <div class="login">
    <div class="login__art">
      <img src="/img/canteen.jpg" alt="校园食堂" />
      <div class="login__overlay"></div>

      <router-link to="/" class="login__brand">
        <span class="mark">食</span>
        <span>食光</span>
      </router-link>

      <div class="login__quote">
        <span class="eyebrow" style="color: #ffc09c">Campus Food</span>
        <h2>今天这顿饭<br />值不值得排队？</h2>
        <p>{{ stats.reviews }} 条真实评价，来自和你坐在同一个食堂的同学。</p>
        <div class="login__stats">
          <div><b class="num">{{ stats.users }}</b><span>注册同学</span></div>
          <div><b class="num">{{ stats.dishes }}</b><span>在售菜品</span></div>
          <div><b class="num">{{ stats.goodRate }}</b><span>好评率</span></div>
        </div>
      </div>
    </div>

    <div class="login__panel">
      <div class="panel__inner">
        <router-link to="/" class="panel__back">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
            <path d="M19 12H5m6 6-6-6 6-6" stroke-linecap="round" stroke-linejoin="round" />
          </svg>
          回到首页
        </router-link>

        <h1 class="panel__title">欢迎回来</h1>
        <p class="panel__desc">登录后可以收藏菜品、发表评价，并查看属于你的口味画像。</p>

        <div class="roles">
          <button
            v-for="r in roles"
            :key="r.key"
            class="role"
            :class="{ 'role--on': form.role === r.key }"
            @click="form.role = r.key"
          >
            {{ r.label }}
          </button>
        </div>

        <form class="form" @submit.prevent="submit">
          <label class="field">
            <span>{{ form.role === 'student' ? '学号' : '账号' }}</span>
            <div class="field__box">
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8">
                <circle cx="12" cy="8" r="3.6" />
                <path d="M4.5 20a7.5 7.5 0 0 1 15 0" stroke-linecap="round" />
              </svg>
              <input v-model="form.account" type="text" placeholder="请输入学号 / 账号" autocomplete="username" />
            </div>
          </label>

          <label class="field">
            <span>密码</span>
            <div class="field__box">
              <svg viewBox="0 0 24 24" width="16" height="16" fill="none" stroke="currentColor" stroke-width="1.8">
                <rect x="4.5" y="10" width="15" height="10" rx="3" />
                <path d="M8 10V7.5a4 4 0 0 1 8 0V10" stroke-linecap="round" />
              </svg>
              <input
                v-model="form.password"
                :type="showPwd ? 'text' : 'password'"
                placeholder="请输入密码"
                autocomplete="current-password"
              />
              <button type="button" class="field__eye" @click="showPwd = !showPwd">
                {{ showPwd ? '隐藏' : '显示' }}
              </button>
            </div>
          </label>

          <div class="form__row">
            <label class="check">
              <input v-model="remember" type="checkbox" />
              <span>记住我</span>
            </label>
            <button type="button" class="link" @click="ElMessage.info('请联系管理员在「用户管理」中重置密码')">
              忘记密码？
            </button>
          </div>

          <button class="btn btn--primary submit" type="submit" :disabled="user.loading">
            {{ user.loading ? '登录中…' : '登录' }}
          </button>
        </form>

        <div class="demo">
          <div class="demo__title">
            <span></span>
            演示账号（点击自动填充）
          </div>
          <div class="demo__list">
            <button v-for="d in demoAccounts" :key="d.account" class="demo__item" @click="fill(d)">
              <span class="demo__avatar" :style="{ background: d.avatar }">{{ d.nickname.slice(0, 1) }}</span>
              <span class="demo__meta">
                <b>{{ roleName(d.role) }}</b>
                <i>{{ d.account }} / {{ d.password }}</i>
              </span>
              <span class="demo__arrow">→</span>
            </button>
          </div>
        </div>

        <p class="panel__foot">
          登录即表示同意《校园食堂评价社区公约》<br />
          所有评价将经过审核，请文明发言。
        </p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getPlatformStats } from '@/api'

const router = useRouter()
const route = useRoute()
const user = useUserStore()

const showPwd = ref(false)
const remember = ref(true)
const stats = ref({ users: '—', dishes: '—', reviews: '—', goodRate: '—' })

const roles = [
  { key: 'student', label: '学生' },
  { key: 'merchant', label: '商家' },
  { key: 'manager', label: '食堂负责人' },
  { key: 'admin', label: '管理员' }
]

const demoAccounts = [
  { account: '20210101', password: '123456', role: 'student', nickname: '张三', avatar: '#F05423' },
  { account: 'merchant01', password: '123456', role: 'merchant', nickname: '川味小炒', avatar: '#4F7A5B' },
  { account: 'canteen01', password: '123456', role: 'manager', nickname: '第一食堂负责人', avatar: '#6B7FA3' },
  { account: 'admin', password: 'admin123', role: 'admin', nickname: '系统管理员', avatar: '#1F1A14' }
]

const form = reactive({
  account: '20210101',
  password: '123456',
  role: 'student'
})

onMounted(async () => {
  try {
    stats.value = await getPlatformStats()
  } catch (e) {
    /* 概览数字加载失败不影响登录 */
  }
})

function roleName(role) {
  if (role === 'student') return '学生账号'
  if (role === 'merchant') return '商家账号'
  if (role === 'manager') return '食堂负责人账号'
  return '管理员账号'
}

function fill(d) {
  form.account = d.account
  form.password = d.password
  form.role = d.role
}

async function submit() {
  if (!form.account || !form.password) return ElMessage.warning('请填写账号和密码')
  try {
    const info = await user.login({ ...form })
    ElMessage.success(`欢迎回来，${info.nickname}`)
    const redirect = route.query.redirect
    if (redirect) router.replace(redirect)
    else router.replace(user.homePath)
  } catch (e) {
    ElMessage.error(e.message || '登录失败')
  }
}
</script>

<style scoped>
.login {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.05fr 1fr;
  background: var(--bg);
}

/* 左侧视觉 */
.login__art {
  position: relative;
  margin: 18px 0 18px 18px;
  border-radius: 28px;
  overflow: hidden;
  min-height: calc(100vh - 36px);
}

.login__art img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  position: absolute;
  inset: 0;
}

.login__overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, rgba(26, 18, 10, 0.55) 0%, rgba(26, 18, 10, 0.1) 35%, rgba(26, 18, 10, 0.82) 100%);
}

.login__brand {
  position: absolute;
  top: 30px;
  left: 34px;
  display: flex;
  align-items: center;
  gap: 10px;
  color: #fff;
  font-size: 19px;
  font-weight: 800;
  letter-spacing: 0.08em;
}

.mark {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-size: 16px;
  background: linear-gradient(140deg, #ff9a52, #f05423 60%, #cf3d10);
}

.login__quote {
  position: absolute;
  left: 34px;
  right: 34px;
  bottom: 38px;
  color: #fff;
}

.login__quote h2 {
  font-size: clamp(28px, 3vw, 40px);
  line-height: 1.25;
  font-weight: 800;
  letter-spacing: -0.02em;
  margin-top: 12px;
}

.login__quote p {
  margin-top: 12px;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.72);
}

.login__stats {
  display: flex;
  gap: 34px;
  margin-top: 26px;
  padding-top: 22px;
  border-top: 1px solid rgba(255, 255, 255, 0.16);
}

.login__stats b {
  display: block;
  font-size: 22px;
  font-weight: 800;
}

.login__stats span {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.62);
}

/* 右侧表单 */
.login__panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 40px;
}

.panel__inner {
  width: 100%;
  max-width: 396px;
}

.panel__back {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: var(--ink-3);
  margin-bottom: 26px;
}

.panel__back:hover {
  color: var(--brand-deep);
}

.panel__title {
  font-size: 34px;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.panel__desc {
  margin-top: 10px;
  font-size: 13.5px;
  color: var(--ink-3);
  line-height: 1.75;
}

.roles {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 4px;
  padding: 5px;
  border-radius: 14px;
  background: #f2ebe0;
  margin-top: 26px;
}

.role {
  height: 38px;
  border: none;
  border-radius: 10px;
  background: transparent;
  color: var(--ink-2);
  font-size: 12.5px;
  font-family: inherit;
  cursor: pointer;
  transition: all 0.2s ease;
}

.role--on {
  background: #fff;
  color: var(--ink);
  font-weight: 700;
  box-shadow: 0 4px 12px -6px rgba(31, 26, 20, 0.4);
}

.form {
  display: grid;
  gap: 16px;
  margin-top: 22px;
}

.field {
  display: grid;
  gap: 7px;
}

.field > span {
  font-size: 12px;
  color: var(--ink-3);
  font-weight: 600;
  letter-spacing: 0.02em;
}

.field__box {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 48px;
  padding: 0 14px;
  border-radius: 14px;
  background: #fff;
  border: 1px solid var(--line-strong);
  color: var(--ink-3);
  transition: all 0.2s ease;
}

.field__box:focus-within {
  border-color: var(--brand);
  box-shadow: 0 0 0 4px rgba(240, 84, 35, 0.1);
  color: var(--brand);
}

.field__box input {
  flex: 1;
  min-width: 0;
  border: none;
  outline: none;
  background: transparent;
  font-size: 14px;
  color: var(--ink);
  font-family: inherit;
}

.field__eye {
  border: none;
  background: transparent;
  color: var(--ink-3);
  font-size: 11.5px;
  cursor: pointer;
  font-family: inherit;
}

.form__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12.5px;
}

.check {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: var(--ink-2);
  cursor: pointer;
}

.check input {
  accent-color: var(--brand);
  width: 14px;
  height: 14px;
}

.link {
  border: none;
  background: transparent;
  color: var(--brand-deep);
  font-size: 12.5px;
  cursor: pointer;
  font-family: inherit;
}

.submit {
  height: 50px;
  font-size: 15px;
  margin-top: 6px;
}

.submit:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

/* 演示账号 */
.demo {
  margin-top: 26px;
  padding-top: 22px;
  border-top: 1px dashed var(--line-strong);
}

.demo__title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11.5px;
  color: var(--ink-4);
  letter-spacing: 0.04em;
}

.demo__title span {
  width: 16px;
  height: 2px;
  border-radius: 2px;
  background: var(--brand-soft-2);
}

.demo__list {
  display: grid;
  gap: 8px;
  margin-top: 12px;
}

.demo__item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: 12px;
  border: 1px solid var(--line);
  background: #fff;
  cursor: pointer;
  font-family: inherit;
  text-align: left;
  transition: all 0.18s ease;
}

.demo__item:hover {
  border-color: var(--brand-soft-2);
  background: #fffaf6;
  transform: translateX(2px);
}

.demo__avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}

.demo__meta {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.demo__meta b {
  font-size: 12.5px;
}

.demo__meta i {
  font-style: normal;
  font-size: 11px;
  color: var(--ink-4);
}

.demo__arrow {
  margin-left: auto;
  color: var(--ink-4);
  font-size: 13px;
}

.panel__foot {
  margin-top: 24px;
  font-size: 11.5px;
  color: var(--ink-4);
  line-height: 1.9;
}

@media (max-width: 940px) {
  .login {
    grid-template-columns: 1fr;
  }
  .login__art {
    display: none;
  }
  .login__panel {
    padding: 36px 22px 56px;
  }
}
</style>