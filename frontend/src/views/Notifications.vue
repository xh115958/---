<template>
  <div class="noti-page">
    <div class="noti-head">
      <div>
        <h1>消息中心</h1>
        <p>审核结果、商家回复、举报处理与食安工单进度都会在这里通知你</p>
      </div>
      <button class="btn btn--sm" :disabled="!notice.unread" @click="handleReadAll">
        全部标为已读
      </button>
    </div>

    <div class="noti-bar">
      <div class="tabs">
        <button :class="{ on: tab === 'all' }" @click="switchTab('all')">全部</button>
        <button :class="{ on: tab === 'unread' }" @click="switchTab('unread')">
          未读 <span v-if="notice.unread" class="tabs__num">{{ notice.unread }}</span>
        </button>
      </div>
      <el-select v-model="type" placeholder="全部类型" style="width: 156px" @change="reload">
        <el-option label="全部类型" value="" />
        <el-option v-for="(meta, key) in TYPE_META" :key="key" :label="meta.label" :value="key" />
      </el-select>
    </div>

    <div v-if="loading" class="noti-empty">加载中…</div>
    <div v-else-if="!list.length" class="noti-empty">
      <b>暂时没有消息</b>
      <span>有新的审核结果或工单进度时，会第一时间出现在这里。</span>
    </div>
    <div v-else class="noti-list">
      <article
        v-for="n in list"
        :key="n.id"
        class="noti-item"
        :class="{ 'noti-item--unread': !n.isRead }"
        @click="openItem(n)"
      >
        <span class="noti-item__icon" :class="`noti-item__icon--${TYPE_META[n.type]?.tone || 'gray'}`">
          {{ TYPE_META[n.type]?.short || '消' }}
        </span>
        <div class="noti-item__main">
          <div class="noti-item__top">
            <span class="noti-item__type">{{ TYPE_META[n.type]?.label || '系统通知' }}</span>
            <b>{{ n.title }}</b>
            <time>{{ fmtTime(n.createTime) }}</time>
          </div>
          <p>{{ n.content }}</p>
          <div class="noti-item__foot">
            <span v-if="n.isRead">已读{{ n.readTime ? ' · ' + fmtTime(n.readTime) : '' }}</span>
            <span v-else class="unread-dot">未读</span>
            <span v-if="n.link" class="noti-link">查看详情 →</span>
          </div>
        </div>
      </article>
    </div>

    <div v-if="total > size" class="noti-pager">
      <el-pagination
        layout="prev, pager, next"
        :total="total"
        :page-size="size"
        :current-page="page"
        @current-change="onPage"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getNotifications, readNotification, readAllNotifications } from '@/api'
import { useNotificationStore } from '@/stores/notification'

const router = useRouter()
const notice = useNotificationStore()

const TYPE_META = {
  SYSTEM: { label: '系统通知', short: '系', tone: 'gray' },
  REVIEW_AUDIT: { label: '评价审核', short: '审', tone: 'orange' },
  MERCHANT_REPLY: { label: '商家回复', short: '回', tone: 'sage' },
  REPORT: { label: '举报处理', short: '报', tone: 'red' },
  WORK_ORDER: { label: '整改工单', short: '工', tone: 'blue' },
  RESERVATION: { label: '预约提醒', short: '约', tone: 'gold' }
}

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const tab = ref('all')
const type = ref('')
const loading = ref(false)

function fmtTime(t) {
  return t ? String(t).slice(5, 16) : ''
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (tab.value === 'unread') params.isRead = 0
    if (type.value) params.type = type.value
    const res = await getNotifications(params)
    list.value = res?.records || []
    total.value = Number(res?.total) || 0
  } finally {
    loading.value = false
  }
}

function reload() {
  page.value = 1
  load()
}

function switchTab(t) {
  tab.value = t
  reload()
}

function onPage(p) {
  page.value = p
  load()
}

async function openItem(n) {
  if (!n.isRead) {
    try {
      await readNotification(n.id)
      n.isRead = 1
      n.readTime = n.readTime || ''
      notice.decrease(1)
    } catch (e) {
      /* 请求层已提示 */
    }
  }
  if (n.link) router.push(n.link)
}

async function handleReadAll() {
  try {
    const updated = await readAllNotifications()
    ElMessage.success(updated ? `已将 ${updated} 条消息标为已读` : '没有未读消息')
    await Promise.all([load(), notice.load()])
  } catch (e) {
    /* 请求层已提示 */
  }
}

onMounted(() => {
  load()
  notice.load()
})
</script>

<style scoped>
.noti-page {
  max-width: 920px;
  margin: 0 auto;
  padding: 36px 24px 80px;
}

.noti-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.noti-head h1 {
  font-size: 28px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.noti-head p {
  margin-top: 8px;
  font-size: 13px;
  color: var(--ink-3);
}

.noti-bar {
  margin-top: 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.tabs {
  display: inline-flex;
  padding: 4px;
  border-radius: 12px;
  background: #f0e8dc;
  gap: 4px;
}

.tabs button {
  border: none;
  background: transparent;
  height: 34px;
  padding: 0 18px;
  border-radius: 9px;
  font-size: 13px;
  color: var(--ink-2);
  cursor: pointer;
  font-family: inherit;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.tabs button.on {
  background: #fff;
  color: var(--ink);
  font-weight: 700;
  box-shadow: 0 4px 12px -6px rgba(31, 26, 20, 0.35);
}

.tabs__num {
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border-radius: 99px;
  background: var(--brand);
  color: #fff;
  font-size: 10px;
  display: inline-grid;
  place-items: center;
}

.noti-list {
  margin-top: 16px;
  display: grid;
  gap: 10px;
}

.noti-item {
  display: flex;
  gap: 14px;
  padding: 16px 18px;
  border-radius: 16px;
  background: #fff;
  border: 1px solid var(--line);
  cursor: pointer;
  transition: all 0.18s ease;
}

.noti-item:hover {
  border-color: var(--brand-soft-2);
  box-shadow: 0 18px 34px -26px rgba(31, 26, 20, 0.45);
  transform: translateY(-1px);
}

.noti-item--unread {
  background: linear-gradient(135deg, #fffaf4, #fff);
  border-color: rgba(240, 84, 35, 0.24);
}

.noti-item__icon {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 13px;
  display: grid;
  place-items: center;
  font-size: 14px;
  font-weight: 800;
  background: #f3ede4;
  color: var(--ink-2);
}

.noti-item__icon--orange { background: var(--brand-soft); color: var(--brand-deep); }
.noti-item__icon--sage { background: var(--sage-soft); color: var(--sage); }
.noti-item__icon--red { background: #fdecec; color: #c43d3d; }
.noti-item__icon--blue { background: #e9eef7; color: #4c6188; }
.noti-item__icon--gold { background: #fdf3df; color: #a77c25; }

.noti-item__main {
  flex: 1;
  min-width: 0;
}

.noti-item__top {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.noti-item__type {
  font-size: 10.5px;
  padding: 2px 8px;
  border-radius: 99px;
  background: #f5efe6;
  color: var(--ink-3);
}

.noti-item__top b {
  font-size: 14px;
  font-weight: 700;
}

.noti-item__top time {
  margin-left: auto;
  font-size: 11.5px;
  color: var(--ink-4);
}

.noti-item__main p {
  margin-top: 7px;
  font-size: 13px;
  line-height: 1.75;
  color: var(--ink-2);
  white-space: pre-wrap;
}

.noti-item__foot {
  margin-top: 9px;
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 11.5px;
  color: var(--ink-4);
}

.unread-dot {
  color: var(--brand);
  font-weight: 600;
}

.noti-link {
  margin-left: auto;
  color: var(--brand-deep);
  font-weight: 600;
}

.noti-empty {
  margin-top: 18px;
  padding: 60px 20px;
  text-align: center;
  border-radius: 18px;
  border: 1px dashed var(--line-strong);
  background: rgba(255, 255, 255, 0.6);
  color: var(--ink-3);
  font-size: 13px;
  display: grid;
  gap: 6px;
}

.noti-empty b {
  color: var(--ink);
  font-size: 15px;
}

.noti-pager {
  margin-top: 22px;
  display: flex;
  justify-content: center;
}
</style>