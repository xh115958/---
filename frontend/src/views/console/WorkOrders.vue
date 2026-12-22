<template>
  <div class="wo">
    <div class="wo-kpis">
      <div v-for="k in kpis" :key="k.key" class="kpi" :class="{ 'kpi--alert': k.alert && k.value > 0 }">
        <span class="kpi__label">{{ k.label }}</span>
        <b class="kpi__value num">{{ k.value }}</b>
        <i class="kpi__hint">{{ k.hint }}</i>
      </div>
    </div>

    <div class="wo-toolbar">
      <div class="wo-toolbar__left">
        <el-select v-model="filters.status" placeholder="全部状态" clearable style="width: 118px">
          <el-option v-for="(m, k) in STATUS_META" :key="k" :label="m.label" :value="k" />
        </el-select>
        <el-select v-model="filters.type" placeholder="全部类型" clearable style="width: 132px">
          <el-option v-for="(m, k) in TYPE_META" :key="k" :label="m.label" :value="k" />
        </el-select>
        <input v-model="filters.keyword" class="wo-input" placeholder="搜索工单号 / 标题 / 描述" @keyup.enter="search" />
        <el-checkbox v-model="filters.overdueOnly">仅超时 / 升级</el-checkbox>
        <button class="btn btn--primary btn--sm" @click="search">查询</button>
        <button class="btn btn--sm" @click="resetFilters">重置</button>
      </div>
      <div class="wo-toolbar__right">
        <button v-if="user.isAdmin" class="btn btn--sm" :disabled="scanning" @click="handleScan">
          {{ scanning ? '扫描中…' : '扫描超时工单' }}
        </button>
        <button v-if="canCreate" class="btn btn--primary btn--sm" @click="openCreate">+ 新建工单</button>
      </div>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="rows" style="width: 100%">
        <el-table-column label="工单" min-width="230">
          <template #default="{ row }">
            <div class="cell-title">
              <b>{{ row.title }}</b>
              <span>{{ row.orderNo }} · {{ sourceLabel(row.source) }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="类型 / 等级" width="160">
          <template #default="{ row }">
            <div class="cell-tags">
              <span class="tag" :class="`tag--${TYPE_META[row.type]?.tone || 'gray'}`">{{ TYPE_META[row.type]?.label || row.type }}</span>
              <span class="tag" :class="`tag--${SEV_META[row.severity]?.tone || 'gray'}`">{{ SEV_META[row.severity]?.label || row.severity }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="所属食堂 / 窗口" min-width="150">
          <template #default="{ row }">
            <div class="cell-place">
              <b>{{ row.canteenName || '—' }}</b>
              <span>{{ [row.stallName, row.dishName].filter(Boolean).join(' · ') || '食堂整体' }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="112">
          <template #default="{ row }">
            <span class="tag" :class="`tag--${STATUS_META[row.status]?.tone || 'gray'}`">{{ STATUS_META[row.status]?.label || row.status }}</span>
          </template>
        </el-table-column>

        <el-table-column label="截止时间" width="160">
          <template #default="{ row }">
            <div class="cell-deadline" :class="{ 'is-overdue': row.overdue && row.status !== 'CLOSED' }">
              <span>{{ fmt(row.deadline) }}</span>
              <i v-if="row.overdue && row.status !== 'CLOSED'">已超时</i>
              <i v-else-if="row.escalated">已升级</i>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="90" align="right">
          <template #default="{ row }">
            <button class="link-btn" @click="openDetail(row)">查看</button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > size" class="wo-pager">
        <el-pagination
          layout="total, prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPage"
        />
      </div>
    </div>

    <!-- 新建工单 -->
    <el-dialog v-model="createOpen" title="新建整改工单" width="540px" :close-on-click-modal="false">
      <el-form label-width="88px" class="wo-form">
        <el-form-item label="工单标题" required>
          <el-input v-model="form.title" maxlength="120" placeholder="例如：第一食堂二楼窗口后厨卫生整改" />
        </el-form-item>
        <el-form-item label="所属食堂" required>
          <el-select v-model="form.canteenId" :disabled="!user.isAdmin" placeholder="请选择食堂" style="width: 100%">
            <el-option v-for="c in canteens" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="工单类型">
          <el-select v-model="form.type" style="width: 100%">
            <el-option v-for="(m, k) in TYPE_META" :key="k" :label="m.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="严重程度">
          <el-select v-model="form.severity" style="width: 100%">
            <el-option v-for="(m, k) in SEV_META" :key="k" :label="m.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="问题描述" required>
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="1000" show-word-limit placeholder="描述现场检查发现的问题、涉及窗口与整改要求" />
        </el-form-item>
      </el-form>
      <template #footer>
        <button class="btn btn--sm" @click="createOpen = false">取消</button>
        <button class="btn btn--primary btn--sm" :disabled="creating" @click="submitCreate">
          {{ creating ? '提交中…' : '创建工单' }}
        </button>
      </template>
    </el-dialog>

    <!-- 工单详情 -->
    <el-drawer v-model="detailOpen" size="580px" :with-header="false">
      <div v-if="detail" class="wo-detail">
        <div class="wo-detail__head">
          <div>
            <span class="wo-detail__no">{{ detail.orderNo }}</span>
            <h2>{{ detail.title }}</h2>
          </div>
          <span class="tag" :class="`tag--${STATUS_META[detail.status]?.tone || 'gray'}`">
            {{ STATUS_META[detail.status]?.label || detail.status }}
          </span>
        </div>

        <div class="wo-detail__tags">
          <span class="tag" :class="`tag--${TYPE_META[detail.type]?.tone || 'gray'}`">{{ TYPE_META[detail.type]?.label || detail.type }}</span>
          <span class="tag" :class="`tag--${SEV_META[detail.severity]?.tone || 'gray'}`">{{ SEV_META[detail.severity]?.label || detail.severity }}</span>
          <span v-if="detail.escalated" class="tag tag--red">超时升级 L{{ detail.escalateLevel || 1 }}</span>
          <span v-if="detail.overdue && detail.status !== 'CLOSED'" class="tag tag--red">已超时</span>
        </div>

        <dl class="wo-detail__info">
          <div><dt>所属食堂</dt><dd>{{ detail.canteenName || '—' }}</dd></div>
          <div><dt>涉及窗口 / 菜品</dt><dd>{{ [detail.stallName, detail.dishName].filter(Boolean).join(' / ') || '食堂整体' }}</dd></div>
          <div><dt>工单来源</dt><dd>{{ sourceLabel(detail.source) }}<template v-if="detail.sourceId"> #{{ detail.sourceId }}</template></dd></div>
          <div><dt>创建人</dt><dd>{{ detail.creatorName || '—' }} · {{ fmt(detail.createTime) }}</dd></div>
          <div><dt>当前处理人</dt><dd>{{ detail.handlerName || '待认领' }}</dd></div>
          <div><dt>截止时间</dt><dd :class="{ 'text-danger': detail.overdue && detail.status !== 'CLOSED' }">{{ fmt(detail.deadline) }}</dd></div>
        </dl>

        <section class="wo-block">
          <h4>问题描述</h4>
          <p>{{ detail.description || '—' }}</p>
        </section>

        <section v-if="detail.measure" class="wo-block wo-block--measure">
          <h4>整改措施</h4>
          <p>{{ detail.measure }}</p>
        </section>

        <section v-if="detail.resultRemark" class="wo-block">
          <h4>验收 / 关闭意见</h4>
          <p>{{ detail.resultRemark }}</p>
        </section>

        <div v-if="availableActions.length" class="wo-actions">
          <button
            v-for="a in availableActions"
            :key="a.key"
            class="btn btn--sm"
            :class="a.primary ? 'btn--primary' : ''"
            @click="runAction(a.key)"
          >
            {{ a.label }}
          </button>
        </div>

        <section class="wo-block">
          <h4>状态流转记录</h4>
          <ol class="wo-timeline">
            <li v-for="log in logs" :key="log.id">
              <span class="wo-timeline__dot" :class="`wo-timeline__dot--${LOG_META[log.action]?.tone || 'gray'}`"></span>
              <div class="wo-timeline__body">
                <div class="wo-timeline__top">
                  <b>{{ LOG_META[log.action]?.label || log.action }}</b>
                  <time>{{ fmt(log.createTime) }}</time>
                </div>
                <p>
                  {{ log.operatorName || '系统' }}
                  <template v-if="log.fromStatus && log.toStatus"> · {{ STATUS_META[log.fromStatus]?.label || log.fromStatus }} → {{ STATUS_META[log.toStatus]?.label || log.toStatus }}</template>
                </p>
                <p v-if="log.remark" class="wo-timeline__remark">{{ log.remark }}</p>
              </div>
            </li>
            <li v-if="!logs.length" class="wo-timeline__empty">暂无流转记录</li>
          </ol>
        </section>
      </div>
      <div v-else class="wo-detail__loading">加载中…</div>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getWorkOrders,
  getWorkOrderStats,
  getWorkOrderDetail,
  createWorkOrder,
  startWorkOrder,
  rectifyWorkOrder,
  confirmWorkOrder,
  closeWorkOrder,
  scanOverdueWorkOrders,
  getCatalog
} from '@/api'
import { useUserStore } from '@/stores/user'
import { useNotificationStore } from '@/stores/notification'

const user = useUserStore()
const notice = useNotificationStore()

const TYPE_META = {
  FOOD_SAFETY: { label: '食品安全', tone: 'red' },
  HYGIENE: { label: '环境卫生', tone: 'gold' },
  QUALITY: { label: '菜品质量', tone: 'orange' },
  SERVICE: { label: '服务态度', tone: 'blue' },
  RECTIFY: { label: '整改复查', tone: 'sage' }
}

const SEV_META = {
  CRITICAL: { label: '严重', tone: 'red' },
  HIGH: { label: '高', tone: 'orange' },
  MEDIUM: { label: '中', tone: 'gold' },
  LOW: { label: '低', tone: 'gray' }
}

const STATUS_META = {
  PENDING: { label: '待处理', tone: 'blue' },
  PROCESSING: { label: '处理中', tone: 'orange' },
  RECTIFIED: { label: '已整改', tone: 'gold' },
  CONFIRMED: { label: '已验收', tone: 'sage' },
  CLOSED: { label: '已关闭', tone: 'gray' }
}

const LOG_META = {
  CREATE: { label: '创建工单', tone: 'blue' },
  START: { label: '开始处理', tone: 'orange' },
  RECTIFY: { label: '提交整改', tone: 'gold' },
  REJECT: { label: '验收退回', tone: 'red' },
  CONFIRM: { label: '验收通过', tone: 'sage' },
  CLOSE: { label: '关闭归档', tone: 'gray' },
  ESCALATE: { label: '超时升级', tone: 'red' }
}

const SOURCE_LABEL = { REVIEW: '评价自动触发', MANUAL: '人工创建', INSPECTION: '日常检查' }

function sourceLabel(s) {
  return SOURCE_LABEL[s] || s || '系统'
}

function fmt(t) {
  return t ? String(t).slice(0, 16) : '—'
}

function toNum(v) {
  const n = Number(v)
  return Number.isFinite(n) ? n : 0
}

const canCreate = computed(() => user.isAdmin || user.isManager)
const canConfirm = computed(() => user.isAdmin || user.isManager)

const filters = reactive({ status: '', type: '', keyword: '', overdueOnly: false })
const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)
const scanning = ref(false)
const stats = ref({})

const kpis = computed(() => {
  const s = stats.value || {}
  const overdue = toNum(s.overdue)
  const escalated = toNum(s.escalated)
  return [
    { key: 'total', label: '工单总数', value: toNum(s.total), hint: '当前数据权限范围内' },
    { key: 'pending', label: '待处理', value: toNum(s.pending), hint: '等待认领与开始处理' },
    { key: 'processing', label: '处理中', value: toNum(s.processing), hint: '商家 / 食堂整改中' },
    { key: 'rectified', label: '已整改待验收', value: toNum(s.rectified), hint: '等待管理员或负责人验收' },
    { key: 'confirmed', label: '已验收', value: toNum(s.confirmed), hint: '等待关闭归档' },
    { key: 'overdue', label: '超时 / 升级', value: overdue + escalated, hint: '含已自动升级工单', alert: true }
  ]
})

async function loadStats() {
  try {
    stats.value = (await getWorkOrderStats()) || {}
  } catch (e) {
    /* 请求层已提示 */
  }
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (filters.status) params.status = filters.status
    if (filters.type) params.type = filters.type
    if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
    if (filters.overdueOnly) params.overdueOnly = true
    const res = await getWorkOrders(params)
    rows.value = res?.records || []
    total.value = toNum(res?.total)
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

function resetFilters() {
  filters.status = ''
  filters.type = ''
  filters.keyword = ''
  filters.overdueOnly = false
  search()
}

function onPage(p) {
  page.value = p
  load()
}

async function refreshAll() {
  await Promise.all([load(), loadStats(), notice.load()])
}

async function handleScan() {
  scanning.value = true
  try {
    const res = await scanOverdueWorkOrders()
    const n = toNum(res?.escalated)
    ElMessage.success(n ? `扫描完成，已将 ${n} 条超时工单升级` : '扫描完成，暂无新的超时工单')
    await refreshAll()
  } catch (e) {
    /* 请求层已提示 */
  } finally {
    scanning.value = false
  }
}

/* ------------------------------- 新建工单 ------------------------------- */
const createOpen = ref(false)
const creating = ref(false)
const canteens = ref([])
const form = reactive({ title: '', canteenId: '', type: 'HYGIENE', severity: 'MEDIUM', description: '' })

async function openCreate() {
  form.title = ''
  form.type = 'HYGIENE'
  form.severity = 'MEDIUM'
  form.description = ''
  form.canteenId = user.isManager ? String(user.info?.canteenId ?? '') : ''
  createOpen.value = true
  if (!canteens.value.length) {
    try {
      const catalog = await getCatalog()
      canteens.value = catalog?.canteens || []
    } catch (e) {
      /* 请求层已提示 */
    }
  }
}

async function submitCreate() {
  if (!form.title.trim()) return ElMessage.warning('请填写工单标题')
  if (!form.canteenId) return ElMessage.warning('请选择所属食堂')
  if (!form.description.trim()) return ElMessage.warning('请填写问题描述')
  creating.value = true
  try {
    await createWorkOrder({
      title: form.title.trim(),
      type: form.type,
      severity: form.severity,
      canteenId: form.canteenId,
      description: form.description.trim()
    })
    ElMessage.success('工单已创建，并已通知相关负责人')
    createOpen.value = false
    await refreshAll()
  } catch (e) {
    /* 请求层已提示 */
  } finally {
    creating.value = false
  }
}

/* ------------------------------- 详情与流转 ------------------------------- */
const detailOpen = ref(false)
const detail = ref(null)
const logs = ref([])
let currentId = null

async function loadDetail(id) {
  try {
    const res = await getWorkOrderDetail(id)
    detail.value = res?.order || null
    logs.value = res?.logs || []
  } catch (e) {
    detail.value = null
    logs.value = []
  }
}

async function openDetail(row) {
  currentId = row.id
  detail.value = row
  logs.value = []
  detailOpen.value = true
  await loadDetail(row.id)
}

const availableActions = computed(() => {
  const d = detail.value
  if (!d) return []
  const list = []
  if (d.status === 'PENDING' && !d.closed) {
    list.push({ key: 'start', label: '开始处理', primary: true })
  }
  if (d.status === 'PROCESSING') {
    list.push({ key: 'rectify', label: '提交整改措施', primary: true })
  }
  if (canConfirm.value && d.status === 'RECTIFIED') {
    list.push({ key: 'confirm', label: '验收通过', primary: true })
    list.push({ key: 'reject', label: '退回整改' })
  }
  if (canConfirm.value && d.status !== 'CLOSED') {
    list.push({ key: 'close', label: '关闭归档' })
  }
  return list
})

async function afterAction(message) {
  ElMessage.success(message)
  await refreshAll()
  if (currentId) await loadDetail(currentId)
}

async function runAction(key) {
  const id = detail.value?.id
  if (!id) return
  try {
    if (key === 'start') {
      await ElMessageBox.confirm('确认开始处理该工单？状态将变更为「处理中」。', '开始处理', { type: 'info', confirmButtonText: '开始处理', cancelButtonText: '取消' })
      await startWorkOrder(id, '')
      await afterAction('已开始处理')
    } else if (key === 'rectify') {
      const { value } = await ElMessageBox.prompt('请填写具体整改措施，便于验收留痕。', '提交整改措施', {
        inputType: 'textarea',
        inputPlaceholder: '例如：已停用涉事窗口餐具，完成后厨全面消杀并组织员工培训',
        inputValidator: (v) => (v && v.trim() ? true : '整改措施不能为空'),
        confirmButtonText: '提交整改',
        cancelButtonText: '取消'
      })
      await rectifyWorkOrder(id, value.trim())
      await afterAction('整改措施已提交，等待验收')
    } else if (key === 'confirm') {
      await ElMessageBox.confirm('确认整改到位并通过验收？验收后可由管理员或食堂负责人关闭归档。', '验收通过', { type: 'success', confirmButtonText: '通过验收', cancelButtonText: '取消' })
      await confirmWorkOrder(id, true, '验收通过')
      await afterAction('验收通过')
    } else if (key === 'reject') {
      const { value } = await ElMessageBox.prompt('请说明退回原因和进一步整改要求。', '退回整改', {
        inputType: 'textarea',
        inputPlaceholder: '例如：后厨地面仍有油污，请重新清洁后再次提交',
        inputValidator: (v) => (v && v.trim() ? true : '退回原因不能为空'),
        confirmButtonText: '退回整改',
        cancelButtonText: '取消'
      })
      await confirmWorkOrder(id, false, value.trim())
      await afterAction('已退回商家重新整改')
    } else if (key === 'close') {
      const { value } = await ElMessageBox.prompt('可选填写关闭归档说明。', '关闭归档', {
        inputType: 'textarea',
        inputPlaceholder: '可选：整改完成并复核无误，予以归档',
        inputValidator: () => true,
        confirmButtonText: '关闭归档',
        cancelButtonText: '取消'
      })
      await closeWorkOrder(id, (value || '').trim())
      await afterAction('工单已关闭归档')
    }
  } catch (e) {
    // 'cancel' / 'close' 为用户主动取消弹窗，不提示
  }
}

onMounted(() => {
  load()
  loadStats()
})
</script>

<style scoped>
.wo {
  display: grid;
  gap: 16px;
}

.wo-kpis {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
}

.kpi {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 14px 16px;
  display: grid;
  gap: 4px;
}

.kpi--alert {
  border-color: rgba(196, 61, 61, 0.35);
  background: #fff8f7;
}

.kpi__label {
  font-size: 11.5px;
  color: var(--ink-3);
}

.kpi__value {
  font-size: 24px;
  font-weight: 800;
  line-height: 1.2;
}

.kpi--alert .kpi__value {
  color: #c43d3d;
}

.kpi__hint {
  font-style: normal;
  font-size: 10.5px;
  color: var(--ink-4);
}

.wo-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 12px 14px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
}

.wo-toolbar__left,
.wo-toolbar__right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.wo-input {
  height: 32px;
  width: 210px;
  padding: 0 12px;
  border-radius: 10px;
  border: 1px solid var(--line);
  font-size: 12.5px;
  font-family: inherit;
  outline: none;
  color: var(--ink);
  background: #fbf8f3;
}

.wo-input:focus {
  border-color: var(--brand-soft-2);
  background: #fff;
}

.table-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 16px;
  padding: 6px 10px 12px;
}

.cell-title {
  display: grid;
  gap: 3px;
}

.cell-title b {
  font-size: 13px;
  font-weight: 700;
  line-height: 1.45;
}

.cell-title span {
  font-size: 11px;
  color: var(--ink-4);
}

.cell-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.cell-place {
  display: grid;
  gap: 2px;
}

.cell-place b {
  font-size: 12.5px;
  font-weight: 600;
}

.cell-place span {
  font-size: 11px;
  color: var(--ink-3);
}

.cell-deadline {
  display: grid;
  gap: 2px;
  font-size: 12px;
  color: var(--ink-2);
}

.cell-deadline i {
  font-style: normal;
  font-size: 10.5px;
  color: #b17a1c;
}

.cell-deadline.is-overdue {
  color: #c43d3d;
}

.cell-deadline.is-overdue i {
  color: #c43d3d;
  font-weight: 600;
}

.tag {
  display: inline-flex;
  align-items: center;
  height: 22px;
  padding: 0 9px;
  border-radius: 99px;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
  background: #f3ede4;
  color: var(--ink-2);
}

.tag--red { background: #fdecec; color: #c43d3d; }
.tag--orange { background: var(--brand-soft); color: var(--brand-deep); }
.tag--gold { background: #fdf3df; color: #a77c25; }
.tag--blue { background: #e9eef7; color: #4c6188; }
.tag--sage { background: var(--sage-soft); color: var(--sage); }
.tag--gray { background: #efece6; color: var(--ink-3); }

.wo-pager {
  display: flex;
  justify-content: flex-end;
  padding: 12px 6px 0;
}

.link-btn {
  border: none;
  background: transparent;
  color: var(--brand-deep);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  font-family: inherit;
}

.wo-form {
  padding: 4px 6px 0;
}

/* 详情抽屉 */
.wo-detail {
  padding: 4px 8px 24px;
  display: grid;
  gap: 16px;
}

.wo-detail__loading {
  padding: 60px 0;
  text-align: center;
  color: var(--ink-3);
  font-size: 13px;
}

.wo-detail__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.wo-detail__no {
  font-size: 11px;
  color: var(--ink-4);
  letter-spacing: 0.04em;
}

.wo-detail__head h2 {
  margin-top: 5px;
  font-size: 20px;
  font-weight: 800;
  line-height: 1.35;
}

.wo-detail__tags {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.wo-detail__info {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 16px;
  margin: 0;
  padding: 14px 16px;
  border-radius: 14px;
  background: #fbf8f3;
  border: 1px solid var(--line);
}

.wo-detail__info dt {
  font-size: 10.5px;
  color: var(--ink-4);
  margin-bottom: 3px;
}

.wo-detail__info dd {
  margin: 0;
  font-size: 12.5px;
  color: var(--ink);
  font-weight: 600;
  line-height: 1.5;
}

.text-danger {
  color: #c43d3d !important;
}

.wo-block h4 {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink-2);
  margin-bottom: 7px;
}

.wo-block p {
  font-size: 13px;
  line-height: 1.8;
  color: var(--ink);
  white-space: pre-wrap;
  padding: 12px 14px;
  border-radius: 12px;
  background: #fbf8f3;
  border: 1px solid var(--line);
}

.wo-block--measure p {
  background: #f4f8f4;
  border-color: #dbe8dc;
}

.wo-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding: 12px 14px;
  border-radius: 14px;
  background: #fffaf4;
  border: 1px dashed rgba(240, 84, 35, 0.35);
}

.wo-timeline {
  list-style: none;
  margin: 0;
  padding: 0 0 0 6px;
  display: grid;
  gap: 0;
}

.wo-timeline li {
  position: relative;
  display: flex;
  gap: 12px;
  padding-bottom: 16px;
}

.wo-timeline li::before {
  content: '';
  position: absolute;
  left: 5px;
  top: 14px;
  bottom: 0;
  width: 1px;
  background: var(--line);
}

.wo-timeline li:last-child::before {
  display: none;
}

.wo-timeline__dot {
  position: relative;
  z-index: 1;
  width: 11px;
  height: 11px;
  margin-top: 3px;
  border-radius: 50%;
  flex-shrink: 0;
  background: #cfc6b8;
  box-shadow: 0 0 0 3px #fff;
}

.wo-timeline__dot--red { background: #c43d3d; }
.wo-timeline__dot--orange { background: var(--brand); }
.wo-timeline__dot--gold { background: #c19342; }
.wo-timeline__dot--blue { background: #5c78a8; }
.wo-timeline__dot--sage { background: #4f7a5b; }
.wo-timeline__dot--gray { background: #9b9286; }

.wo-timeline__body {
  flex: 1;
  min-width: 0;
}

.wo-timeline__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.wo-timeline__top b {
  font-size: 12.5px;
  font-weight: 700;
}

.wo-timeline__top time {
  font-size: 11px;
  color: var(--ink-4);
}

.wo-timeline__body p {
  margin-top: 3px;
  font-size: 12px;
  color: var(--ink-3);
  line-height: 1.65;
  background: none;
  border: none;
  padding: 0;
}

.wo-timeline__remark {
  color: var(--ink-2) !important;
  white-space: pre-wrap;
}

.wo-timeline__empty {
  font-size: 12.5px;
  color: var(--ink-4);
}

@media (max-width: 1100px) {
  .wo-kpis {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .wo-kpis {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .wo-detail__info {
    grid-template-columns: 1fr;
  }
}
</style>