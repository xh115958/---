<template>
  <div class="al">
    <div class="al-head">
      <div>
        <h2>操作审计日志</h2>
        <p>系统自动记录所有 /api 写操作（POST / PUT / DELETE），包含操作人、角色、目标、耗时、IP 与失败原因，可用于安全追溯与答辩演示</p>
      </div>
      <button class="btn btn--sm" :disabled="loading" @click="load">{{ loading ? '加载中…' : '刷新' }}</button>
    </div>

    <div class="al-toolbar">
      <el-select v-model="filters.module" placeholder="全部模块" clearable style="width: 140px" @change="reload">
        <el-option v-for="m in MODULES" :key="m" :label="m" :value="m" />
      </el-select>
      <el-select v-model="filters.status" placeholder="全部结果" clearable style="width: 120px" @change="reload">
        <el-option label="仅成功" value="1" />
        <el-option label="仅失败" value="0" />
      </el-select>
      <input
        v-model="filters.keyword"
        class="al-input"
        placeholder="搜索操作人 / 动作 / 请求路径"
        @keyup.enter="reload"
      />
      <button class="btn btn--primary btn--sm" @click="reload">查询</button>
      <button class="btn btn--sm" @click="reset">重置</button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="al-expand">
              <div><b>请求详情</b><span>{{ row.detail || '—' }}</span></div>
              <div><b>目标对象</b><span>{{ row.targetType || '—' }}{{ row.targetId ? ' #' + row.targetId : '' }}</span></div>
              <div><b>客户端 IP</b><span>{{ row.ip || '—' }}</span></div>
              <div><b>日志 ID</b><span>{{ row.id }}</span></div>
              <div v-if="row.errorMsg" class="al-expand__error"><b>失败原因</b><span>{{ row.errorMsg }}</span></div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="时间" width="150">
          <template #default="{ row }">
            <span class="al-time">{{ fmt(row.createTime) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作人" min-width="150">
          <template #default="{ row }">
            <div class="al-user">
              <b>{{ row.nickname || row.username || '匿名' }}</b>
              <span>{{ row.username || '—' }} · {{ roleLabel(row.role) }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="模块 / 动作" min-width="170">
          <template #default="{ row }">
            <div class="al-action">
              <span class="al-module">{{ row.module || '其他' }}</span>
              <b>{{ row.action || '写操作' }}</b>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="请求" min-width="220">
          <template #default="{ row }">
            <div class="al-req">
              <code :class="`m-${(row.method || '').toLowerCase()}`">{{ row.method }}</code>
              <span :title="row.path">{{ row.path }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="结果" width="112">
          <template #default="{ row }">
            <div class="al-result">
              <span class="al-tag" :class="toNum(row.status) === 1 ? 'al-tag--ok' : 'al-tag--fail'">
                {{ toNum(row.status) === 1 ? '成功' : '失败' }}
              </span>
              <i v-if="toNum(row.status) !== 1 && row.errorMsg" :title="row.errorMsg">{{ row.errorMsg }}</i>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="耗时" width="82" align="right">
          <template #default="{ row }">
            <span class="num" :class="{ 'al-slow': toNum(row.durationMs) > 800 }">{{ toNum(row.durationMs) }} ms</span>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > size" class="al-pager">
        <el-pagination
          layout="total, prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPage"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { getAuditLogs } from '@/api'

const MODULES = [
  '角色权限',
  '整改工单',
  '消息通知',
  '评价审核',
  '举报处理',
  '用户管理',
  '菜品管理',
  '数据看板',
  'AI助手',
  '文件',
  '认证',
  '商家中心',
  '评价',
  '收藏',
  '食堂',
  '窗口',
  '公告',
  '菜品',
  '用户',
  '推荐',
  '其他'
]

const ROLE_TEXT = {
  ADMIN: '管理员',
  CANTEEN_MANAGER: '食堂负责人',
  MERCHANT: '商家',
  STUDENT: '学生'
}

function roleLabel(r) {
  return ROLE_TEXT[r] || r || '未知角色'
}

function toNum(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n : 0
}

function fmt(t) {
  return t ? String(t).slice(0, 19) : '—'
}

const filters = reactive({ module: '', status: '', keyword: '' })
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 12
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (filters.module) params.module = filters.module
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.status !== '') params.status = Number(filters.status)
    const res = await getAuditLogs(params)
    rows.value = res?.records || []
    total.value = toNum(res?.total)
  } catch (e) {
    /* 请求层已提示 */
  } finally {
    loading.value = false
  }
}

function reload() {
  page.value = 1
  load()
}

function reset() {
  filters.module = ''
  filters.status = ''
  filters.keyword = ''
  reload()
}

function onPage(p) {
  page.value = p
  load()
}

onMounted(load)
</script>

<style scoped>
.al {
  display: grid;
  gap: 14px;
}

.al-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.al-head h2 {
  font-size: 18px;
  font-weight: 800;
}

.al-head p {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink-3);
  line-height: 1.65;
  max-width: 780px;
}

.al-toolbar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  padding: 12px 14px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
}

.al-input {
  height: 32px;
  width: 260px;
  max-width: 100%;
  padding: 0 12px;
  border-radius: 10px;
  border: 1px solid var(--line);
  font-size: 12.5px;
  font-family: inherit;
  outline: none;
  color: var(--ink);
  background: #fbf8f3;
}

.al-input:focus {
  border-color: var(--brand-soft-2);
  background: #fff;
}

.table-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 6px 10px 12px;
}

.al-time {
  font-size: 11.5px;
  color: var(--ink-2);
  font-variant-numeric: tabular-nums;
}

.al-user {
  display: grid;
  gap: 2px;
}

.al-user b {
  font-size: 12.5px;
  font-weight: 700;
}

.al-user span {
  font-size: 10.5px;
  color: var(--ink-3);
}

.al-action {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.al-module {
  font-size: 10.5px;
  padding: 1px 7px;
  border-radius: 99px;
  background: #f3ede4;
  color: var(--ink-2);
}

.al-action b {
  font-size: 12.5px;
  font-weight: 600;
}

.al-req {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}

.al-req code {
  font-size: 9.5px;
  font-weight: 800;
  padding: 2px 5px;
  border-radius: 5px;
  background: #eef2ea;
  color: #3f6a4c;
  flex-shrink: 0;
}

.al-req code.m-post { background: #e9eef7; color: #46608f; }
.al-req code.m-put { background: #fdf3df; color: #9a6f1e; }
.al-req code.m-delete { background: #fdecec; color: #b53b3b; }

.al-req span {
  font-size: 11.5px;
  color: var(--ink-2);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 230px;
}

.al-result {
  display: grid;
  gap: 3px;
  justify-items: start;
}

.al-tag {
  display: inline-flex;
  height: 21px;
  align-items: center;
  padding: 0 9px;
  border-radius: 99px;
  font-size: 11px;
  font-weight: 700;
}

.al-tag--ok {
  background: var(--sage-soft);
  color: var(--sage);
}

.al-tag--fail {
  background: #fdecec;
  color: #c43d3d;
}

.al-result i {
  font-style: normal;
  font-size: 10.5px;
  color: #c43d3d;
  max-width: 108px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.al-slow {
  color: #b17a1c;
  font-weight: 700;
}

.al-expand {
  padding: 10px 20px 12px 48px;
  display: grid;
  gap: 7px;
  background: #fcfaf6;
}

.al-expand > div {
  display: flex;
  gap: 10px;
  font-size: 12px;
  line-height: 1.6;
}

.al-expand b {
  width: 72px;
  flex-shrink: 0;
  color: var(--ink-3);
  font-weight: 600;
}

.al-expand span {
  color: var(--ink);
  word-break: break-all;
}

.al-expand__error span {
  color: #c43d3d;
}

.al-pager {
  display: flex;
  justify-content: flex-end;
  padding: 12px 6px 0;
}
</style>