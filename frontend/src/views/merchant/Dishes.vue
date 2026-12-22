<template>
  <div class="dishes">
    <div class="bar">
      <div class="bar__left">
        <div class="search">
          <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2">
            <circle cx="11" cy="11" r="7" />
            <path d="m20 20-3.2-3.2" stroke-linecap="round" />
          </svg>
          <input v-model="keyword" placeholder="搜索本店菜品" />
        </div>
        <span class="bar__count">共 <b class="num">{{ rows.length }}</b> 道菜 · <b class="num">{{ onSaleCount }}</b> 在售</span>
      </div>
      <button class="btn btn--primary btn--sm" @click="openCreate">
        <svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.2">
          <path d="M12 5v14M5 12h14" stroke-linecap="round" />
        </svg>
        新增菜品
      </button>
    </div>

    <div class="table-card">
      <el-table :data="filtered" style="width: 100%" row-key="id">
        <el-table-column label="菜品" min-width="240">
          <template #default="{ row }">
            <div class="cell-dish">
              <img :src="row.image" :alt="row.name" />
              <div>
                <b>{{ row.name }}</b>
                <span>{{ row.window }}</span>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="分类" width="90">
          <template #default="{ row }">
            <span class="chip">{{ row.category }}</span>
          </template>
        </el-table-column>

        <el-table-column label="价格" width="90">
          <template #default="{ row }">
            <b class="price num">¥{{ row.price }}</b>
          </template>
        </el-table-column>

        <el-table-column label="评分" width="150">
          <template #default="{ row }">
            <div class="cell-rate">
              <RatingStars :value="row.rating" :size="11" />
              <span class="num">{{ row.rating.toFixed(1) }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="热度" width="90">
          <template #default="{ row }">
            <span class="num">{{ row.saleCount }}</span>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 'on'"
              @change="(v) => changeStatus(row, v)"
            />
          </template>
        </el-table-column>

        <el-table-column label="操作" width="130" align="right">
          <template #default="{ row }">
            <button class="link-btn" @click="openEdit(row)">编辑</button>
            <button class="link-btn link-btn--danger" @click="remove(row)">删除</button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑菜品' : '新增菜品'" width="540px" align-center>
      <div class="form">
        <label class="field">
          <span>菜品名称</span>
          <el-input v-model="form.name" placeholder="例如：麻辣香锅" />
        </label>
        <div class="form__row">
          <label class="field">
            <span>价格（元）</span>
            <el-input-number v-model="form.price" :min="1" :max="99" controls-position="right" style="width: 100%" />
          </label>
          <label class="field">
            <span>分类</span>
            <el-select v-model="form.category" style="width: 100%">
              <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
            </el-select>
          </label>
        </div>
        <label class="field">
          <span>所属窗口</span>
          <el-select v-model="form.stallId" style="width: 100%">
            <el-option
              v-for="s in stalls"
              :key="s.id"
              :label="s.canteenName ? `${s.canteenName} · ${s.name}` : s.name"
              :value="s.id"
            />
          </el-select>
        </label>
        <label class="field">
          <span>菜品描述</span>
          <el-input v-model="form.desc" type="textarea" :rows="3" placeholder="介绍一下这道菜的特色与做法" />
        </label>
      </div>
      <template #footer>
        <button class="btn btn--ghost" @click="dialogVisible = false">取消</button>
        <button class="btn btn--primary" @click="save">保存</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import RatingStars from '@/components/RatingStars.vue'
import { getCatalog, getMerchantOverview, getMerchantStalls, setDishStatus, createDish, updateDish, deleteDish } from '@/api'

const rows = ref([])
const stalls = ref([])
const categories = ref(['荤菜', '素菜', '主食', '汤品', '饮品', '小吃'])
const keyword = ref('')
const dialogVisible = ref(false)
const editing = ref(null)
const saving = ref(false)

const form = reactive({
  name: '',
  price: 15,
  category: '荤菜',
  stallId: '',
  desc: ''
})

const filtered = computed(() => {
  const kw = keyword.value.trim()
  if (!kw) return rows.value
  return rows.value.filter((r) => r.name.includes(kw) || (r.window || '').includes(kw))
})

const onSaleCount = computed(() => rows.value.filter((r) => r.status === 'on').length)

async function load() {
  const data = await getMerchantOverview()
  rows.value = data.dishes
  if (data.stalls?.length) stalls.value = data.stalls
}

async function changeStatus(row, value) {
  const res = await setDishStatus(row.id, value ? 1 : 0)
  row.status = res.status
  ElMessage.success(res.status === 'on' ? `「${row.name}」已上架` : `「${row.name}」已下架`)
}

function openCreate() {
  editing.value = null
  Object.assign(form, {
    name: '',
    price: 15,
    category: categories.value[0] || '荤菜',
    stallId: stalls.value[0]?.id || '',
    desc: ''
  })
  dialogVisible.value = true
}

function openEdit(row) {
  editing.value = row
  Object.assign(form, {
    name: row.name,
    price: row.price,
    category: row.category || categories.value[0] || '荤菜',
    stallId: row.stallId || stalls.value[0]?.id || '',
    desc: row.desc || ''
  })
  dialogVisible.value = true
}

async function save() {
  if (!form.name.trim()) return ElMessage.warning('请填写菜品名称')
  if (!form.price || Number(form.price) <= 0) return ElMessage.warning('请填写正确的价格')
  saving.value = true
  try {
    if (editing.value) {
      await updateDish(editing.value.id, {
        name: form.name.trim(),
        price: form.price,
        category: form.category,
        stallId: form.stallId,
        desc: form.desc,
        spicyLevel: editing.value.spicyLevel
      })
      ElMessage.success('已保存修改')
    } else {
      await createDish({
        name: form.name.trim(),
        price: form.price,
        category: form.category,
        stallId: form.stallId,
        desc: form.desc,
        spicyLevel: 0
      })
      ElMessage.success('菜品已创建')
    }
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除「${row.name}」吗？已有评价记录的菜品将自动改为下架保留，不会破坏历史评价。`,
      '删除菜品',
      { confirmButtonText: '删除', cancelButtonText: '取消', type: 'warning' }
    )
    const res = await deleteDish(row.id)
    if (res.removed) {
      rows.value = rows.value.filter((r) => r.id !== row.id)
      ElMessage.success('菜品已删除')
    } else {
      const target = rows.value.find((r) => r.id === row.id)
      if (target) target.status = 'off'
      ElMessage.warning('该菜品已有评价记录，已改为下架保留')
    }
  } catch (e) {
    /* 取消 */
  }
}

onMounted(async () => {
  try {
    const [catalog, stallList] = await Promise.all([getCatalog(), getMerchantStalls()])
    categories.value = (catalog.categories || []).filter((c) => c !== '全部')
    stalls.value = stallList
  } catch (e) {
    /* 字典加载失败时使用默认值 */
  }
  await load()
})
</script>

<style scoped>
.dishes {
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
  gap: 14px;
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
  width: 240px;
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

.cell-dish {
  display: flex;
  align-items: center;
  gap: 12px;
}

.cell-dish img {
  width: 48px;
  height: 48px;
  border-radius: 12px;
  object-fit: cover;
}

.cell-dish b {
  display: block;
  font-size: 13.5px;
  font-weight: 600;
}

.cell-dish span {
  font-size: 11px;
  color: var(--ink-4);
}

.price {
  color: var(--brand-deep);
  font-weight: 700;
}

.cell-rate {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--ink-3);
}

.link-btn {
  border: none;
  background: transparent;
  color: var(--brand-deep);
  font-size: 12.5px;
  cursor: pointer;
  font-family: inherit;
  padding: 4px 6px;
}

.link-btn--danger {
  color: var(--ink-4);
}

.link-btn--danger:hover {
  color: var(--danger);
}

.form {
  display: grid;
  gap: 14px;
}

.field {
  display: grid;
  gap: 6px;
}

.field > span {
  font-size: 12px;
  color: var(--ink-3);
}

.form__row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}

@media (max-width: 640px) {
  .search {
    width: 100%;
  }
}
</style>