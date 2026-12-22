<template>
  <div class="users">
    <div class="bar">
      <div class="bar__left">
        <div class="search">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="7" />
            <path d="m20 20-3.2-3.2" stroke-linecap="round" />
          </svg>
          <input v-model="keyword" placeholder="搜索昵称或学号" />
        </div>
        <el-select v-model="role" placeholder="全部角色" style="width: 132px">
          <el-option label="全部角色" value="" />
          <el-option label="学生" value="学生" />
          <el-option label="商家" value="商家" />
          <el-option label="食堂负责人" value="食堂负责人" />
          <el-option label="管理员" value="管理员" />
        </el-select>
      </div>
      <span class="bar__count">
        共 <b class="num">{{ filtered.length }}</b> 个账号 · 限制中
        <b class="num">{{ limitedCount }}</b> 个
      </span>
    </div>

    <div class="table-card">
      <el-table :data="filtered" style="width: 100%">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="cell-user">
              <span class="cell-user__avatar" :style="{ background: avatarColor(row.name) }">
                {{ row.name.slice(0, 1) }}
              </span>
              <div>
                <b>{{ row.name }}</b>
                <span>{{ row.account }}</span>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <span class="role-tag" :class="roleClass(row.role)">{{ row.role }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="college" label="学院 / 联系方式" min-width="140" />

        <el-table-column label="评价数" width="96">
          <template #default="{ row }">
            <span class="num">{{ row.reviews }}</span>
          </template>
        </el-table-column>

        <el-table-column label="注册时间" width="118">
          <template #default="{ row }">
            <span class="muted">{{ row.joined }}</span>
          </template>
        </el-table-column>

        <el-table-column label="账号状态" width="130">
          <template #default="{ row }">
            <div class="cell-status">
              <el-switch
                :model-value="row.status === '正常'"
                @change="() => toggle(row)"
              />
              <span :class="{ 'is-limited': row.status !== '正常' }">{{ row.status }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="110" align="right">
          <template #default="{ row }">
            <button class="link-btn" @click="resetPwd(row)">重置密码</button>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUsers, toggleUserStatus, resetUserPassword } from '@/api'
import { useUserStore } from '@/stores/user'

const user = useUserStore()
const rows = ref([])
const keyword = ref('')
const role = ref('')

const filtered = computed(() =>
  rows.value.filter((r) => {
    const kw = keyword.value.trim()
    const okKw = !kw || r.name.includes(kw) || r.account.includes(kw)
    const okRole = !role.value || r.role === role.value
    return okKw && okRole
  })
)

const limitedCount = computed(() => rows.value.filter((r) => r.status !== '正常').length)

function avatarColor(name) {
  const palette = ['#F05423', '#4F7A5B', '#C19342', '#6B7FA3', '#A7596E', '#5C8374']
  return palette[(name.charCodeAt(0) || 0) % palette.length]
}

function roleClass(r) {
  if (r === '商家') return 'role-tag--sage'
  if (r === '管理员') return 'role-tag--ink'
  if (r === '食堂负责人') return 'role-tag--blue'
  return ''
}

async function toggle(row) {
  const target = row.status === '正常' ? 0 : 1
  const res = await toggleUserStatus(row.id, target)
  row.status = res.status
  ElMessage.success(res.status === '正常' ? `已解除对 ${row.name} 的限制` : `已限制 ${row.name} 的登录`)
}

async function resetPwd(row) {
  if (row.account === user.info?.account) {
    return ElMessage.warning('不能在此重置自己的密码')
  }
  try {
    await ElMessageBox.confirm(
      `确定将 ${row.name}（${row.account}）的密码重置为初始密码吗？`,
      '重置密码',
      { confirmButtonText: '重置', cancelButtonText: '取消' }
    )
    const res = await resetUserPassword(row.id)
    ElMessage.success(`密码已重置为 ${res.password}，请提醒用户尽快修改`)
  } catch (e) {
    /* 取消 */
  }
}

onMounted(async () => {
  rows.value = await getUsers()
})
</script>

<style scoped>
.users {
  display: grid;
  gap: 16px;
}

.bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.bar__left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.bar__count {
  font-size: 12.5px;
  color: var(--ink-3);
}

.bar__count b {
  color: var(--ink);
  font-weight: 700;
}

.search {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 14px;
  border-radius: 99px;
  background: #fff;
  border: 1px solid var(--line);
  color: var(--ink-3);
  width: 230px;
}

.search input {
  border: none;
  outline: none;
  background: transparent;
  font-size: 13px;
  font-family: inherit;
  width: 100%;
  color: var(--ink);
}

.table-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 22px;
  padding: 6px 6px 10px;
  overflow: hidden;
}

.cell-user {
  display: flex;
  align-items: center;
  gap: 10px;
}

.cell-user__avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: #fff;
  font-size: 13px;
  font-weight: 700;
}

.cell-user b {
  display: block;
  font-size: 13.5px;
  font-weight: 600;
}

.cell-user span {
  font-size: 11px;
  color: var(--ink-4);
}

.role-tag {
  display: inline-block;
  font-size: 11.5px;
  padding: 2px 10px;
  border-radius: 99px;
  background: #f7f2ea;
  color: var(--ink-2);
}

.role-tag--sage {
  background: var(--sage-soft);
  color: var(--sage);
}

.role-tag--ink {
  background: #efece6;
  color: var(--ink);
}

.role-tag--blue {
  background: #e9eef7;
  color: #4c6188;
}

.cell-status {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--ink-2);
}

.is-limited {
  color: var(--danger);
}

.link-btn {
  border: none;
  background: transparent;
  color: var(--brand-deep);
  font-size: 12.5px;
  cursor: pointer;
  font-family: inherit;
}

.muted {
  color: var(--ink-3);
  font-size: 12px;
}

@media (max-width: 640px) {
  .search {
    width: 100%;
  }
}
</style>