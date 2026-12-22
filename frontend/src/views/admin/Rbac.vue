<template>
  <div class="rbac">
    <div class="rbac-head">
      <div>
        <h2>角色权限管理（RBAC）</h2>
        <p>权限编码控制接口访问，数据范围控制工单/审计等数据可见性；修改后立即生效并清理 Redis 权限缓存</p>
      </div>
      <div class="rbac-head__actions">
        <span v-if="dirtyCount" class="dirty-tip">有 {{ dirtyCount }} 个角色存在未保存变更</span>
        <button class="btn btn--sm" :disabled="loading || saving" @click="load">重置</button>
        <button class="btn btn--primary btn--sm" :disabled="loading || saving || !dirtyCount" @click="save">
          {{ saving ? '保存中…' : '保存变更' }}
        </button>
      </div>
    </div>

    <div v-loading="loading" class="rbac-card">
      <div class="legend">
        <span class="legend__item"><b>ALL</b> 全校全部数据</span>
        <span class="legend__item"><b>CANTEEN</b> 仅限所属食堂</span>
        <span class="legend__item"><b>STALL</b> 仅限自有窗口</span>
        <span class="legend__item"><b>SELF</b> 仅本人数据</span>
        <span class="legend__tip">ADMIN 固定 ALL 且不可移除 rbac:manage（防锁死）</span>
      </div>

      <div class="matrix-wrap">
        <table class="matrix">
          <thead>
            <tr>
              <th class="matrix__perm-col">权限点</th>
              <th v-for="role in roles" :key="role.code" class="matrix__role-col">
                <div class="role-head">
                  <div class="role-head__title">
                    <b>{{ role.name }}</b>
                    <code>{{ role.code }}</code>
                  </div>
                  <div class="role-head__meta">
                    <span>{{ role.userCount }} 人使用</span>
                    <span v-if="role.builtin" class="role-head__builtin">内置角色</span>
                  </div>
                  <p v-if="role.description">{{ role.description }}</p>
                  <label class="role-head__scope">
                    <span>数据范围</span>
                    <el-select
                      v-model="draftScope[role.code]"
                      size="small"
                      :disabled="role.code === 'ADMIN'"
                      style="width: 118px"
                    >
                      <el-option v-for="(label, val) in SCOPE_LABEL" :key="val" :label="label" :value="val" />
                    </el-select>
                  </label>
                </div>
              </th>
            </tr>
          </thead>
          <tbody>
            <template v-for="group in groupedPermissions" :key="group.module">
              <tr class="matrix__group">
                <td :colspan="roles.length + 1">{{ group.module || '其他' }}（{{ group.items.length }}）</td>
              </tr>
              <tr v-for="perm in group.items" :key="perm.code">
                <td class="matrix__perm-col">
                  <div class="perm">
                    <b>{{ perm.name }}</b>
                    <code>{{ perm.code }}</code>
                  </div>
                </td>
                <td v-for="role in roles" :key="role.code" class="matrix__cell">
                  <el-checkbox
                    :model-value="hasPerm(role.code, perm.code)"
                    :disabled="isLocked(role, perm)"
                    :title="isLocked(role, perm) ? '管理员核心权限，禁止移除' : ''"
                    @change="(val) => toggle(role.code, perm.code, val)"
                  />
                </td>
              </tr>
            </template>
          </tbody>
        </table>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getRbacRoles, getRbacPermissions, updateRolePermissions, updateRole } from '@/api'

const SCOPE_LABEL = {
  ALL: 'ALL 全部',
  CANTEEN: 'CANTEEN 本食堂',
  STALL: 'STALL 本窗口',
  SELF: 'SELF 仅本人'
}

const roles = ref([])
const permissions = ref([])
const loading = ref(false)
const saving = ref(false)

const draftPerms = reactive({})
const draftScope = reactive({})

function sameSet(a = [], b = []) {
  if (a.length !== b.length) return false
  const set = new Set(a)
  return b.every((x) => set.has(x))
}

const dirtyCount = computed(() => {
  let n = 0
  for (const role of roles.value) {
    const permsChanged = !sameSet(draftPerms[role.code] || [], role.permissionCodes || [])
    const scopeChanged = draftScope[role.code] !== role.dataScope
    if (permsChanged || scopeChanged) n += 1
  }
  return n
})

const groupedPermissions = computed(() => {
  const map = new Map()
  const list = [...permissions.value].sort((a, b) => {
    const m = String(a.module || '').localeCompare(String(b.module || ''), 'zh-CN')
    return m !== 0 ? m : Number(a.sort || 0) - Number(b.sort || 0)
  })
  for (const p of list) {
    const key = p.module || '其他'
    if (!map.has(key)) map.set(key, [])
    map.get(key).push(p)
  }
  return [...map.entries()].map(([module, items]) => ({ module, items }))
})

async function load() {
  loading.value = true
  try {
    const [roleList, permList] = await Promise.all([getRbacRoles(), getRbacPermissions()])
    roles.value = roleList || []
    permissions.value = permList || []
    Object.keys(draftPerms).forEach((k) => delete draftPerms[k])
    Object.keys(draftScope).forEach((k) => delete draftScope[k])
    for (const r of roles.value) {
      draftPerms[r.code] = [...(r.permissionCodes || [])]
      draftScope[r.code] = r.dataScope
    }
  } catch (e) {
    /* 请求层已提示 */
  } finally {
    loading.value = false
  }
}

function hasPerm(roleCode, permCode) {
  return (draftPerms[roleCode] || []).includes(permCode)
}

function isLocked(role, perm) {
  return role.code === 'ADMIN' && perm.code === 'rbac:manage'
}

function toggle(roleCode, permCode, checked) {
  const arr = draftPerms[roleCode]
  if (!arr) return
  if (checked && !arr.includes(permCode)) arr.push(permCode)
  if (!checked) {
    const i = arr.indexOf(permCode)
    if (i >= 0) arr.splice(i, 1)
  }
}

async function save() {
  saving.value = true
  try {
    for (const role of roles.value) {
      const permsChanged = !sameSet(draftPerms[role.code] || [], role.permissionCodes || [])
      if (permsChanged) {
        await updateRolePermissions(role.code, [...draftPerms[role.code]])
      }
      const scopeChanged = draftScope[role.code] !== role.dataScope
      if (scopeChanged) {
        await updateRole(role.code, { dataScope: draftScope[role.code] })
      }
    }
    ElMessage.success('权限与数据范围已保存，立即生效')
    await load()
  } catch (e) {
    // 部分保存成功时重新拉取，保证页面与后端一致
    await load()
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.rbac {
  display: grid;
  gap: 14px;
}

.rbac-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.rbac-head h2 {
  font-size: 18px;
  font-weight: 800;
}

.rbac-head p {
  margin-top: 5px;
  font-size: 12px;
  color: var(--ink-3);
  line-height: 1.65;
}

.rbac-head__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.dirty-tip {
  font-size: 12px;
  color: var(--brand-deep);
  background: var(--brand-soft);
  padding: 5px 10px;
  border-radius: 99px;
  font-weight: 600;
}

.rbac-card {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 18px;
  padding: 16px;
  min-height: 240px;
}

.legend {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  padding: 2px 4px 14px;
  font-size: 11.5px;
  color: var(--ink-3);
}

.legend__item b {
  color: var(--ink);
  font-size: 10.5px;
  background: #f3ede4;
  padding: 2px 6px;
  border-radius: 6px;
  margin-right: 4px;
}

.legend__tip {
  margin-left: auto;
  color: var(--brand-deep);
}

.matrix-wrap {
  overflow-x: auto;
  border: 1px solid var(--line);
  border-radius: 14px;
}

.matrix {
  width: 100%;
  min-width: 860px;
  border-collapse: collapse;
  table-layout: fixed;
}

.matrix th,
.matrix td {
  border-bottom: 1px solid var(--line);
  text-align: left;
  vertical-align: middle;
}

.matrix__perm-col {
  width: 240px;
  padding: 10px 14px;
  background: #fcfaf6;
  position: sticky;
  left: 0;
  z-index: 1;
}

.matrix thead .matrix__perm-col {
  font-size: 12px;
  color: var(--ink-3);
  font-weight: 600;
}

.matrix__role-col {
  padding: 12px 12px 10px;
  vertical-align: top !important;
  width: 170px;
}

.role-head {
  display: grid;
  gap: 5px;
}

.role-head__title {
  display: flex;
  align-items: center;
  gap: 6px;
}

.role-head__title b {
  font-size: 13.5px;
  font-weight: 800;
}

.role-head__title code,
.perm code {
  font-size: 10px;
  color: var(--ink-3);
  background: #f4efe7;
  padding: 1px 5px;
  border-radius: 5px;
}

.role-head__meta {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 10.5px;
  color: var(--ink-4);
}

.role-head__builtin {
  color: #a77c25;
  background: #fdf3df;
  padding: 1px 6px;
  border-radius: 99px;
  font-weight: 600;
}

.role-head p {
  margin: 0;
  font-size: 11px;
  line-height: 1.55;
  color: var(--ink-3);
  font-weight: 400;
}

.role-head__scope {
  display: grid;
  gap: 4px;
  margin-top: 4px;
  font-size: 10.5px;
  color: var(--ink-3);
  font-weight: 500;
}

.matrix__group td {
  padding: 8px 14px;
  background: #f7f2ea;
  font-size: 11.5px;
  font-weight: 700;
  color: var(--ink-2);
  letter-spacing: 0.02em;
}

.perm {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
}

.perm b {
  font-size: 12.5px;
  font-weight: 600;
}

.matrix__cell {
  padding: 8px 12px;
  text-align: center !important;
}

.matrix__cell .el-checkbox {
  margin: 0;
}

.matrix tbody tr:not(.matrix__group):hover td {
  background: #fffaf4;
}

.matrix tbody tr:not(.matrix__group):hover .matrix__perm-col {
  background: #fff5ea;
}

@media (max-width: 760px) {
  .legend__tip {
    margin-left: 0;
  }
}
</style>