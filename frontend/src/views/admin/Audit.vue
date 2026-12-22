<template>
  <div class="audit">
    <div class="banner">
      <div>
        <h3>待审核评价 <b class="num">{{ list.length }}</b></h3>
        <p>审核通过的评价才会公开展示；涉及食品安全、人身攻击的内容请人工核实后再处理。</p>
      </div>
      <div class="banner__stat">
        <div><b class="num">{{ handled }}</b><span>本次已处理</span></div>
        <div><b class="num">24h</b><span>处理时限</span></div>
      </div>
    </div>

    <div v-if="list.length" class="list">
      <article v-for="r in list" :key="r.id" class="item">
        <div class="item__top">
          <span class="item__avatar">{{ r.userName.slice(0, 1) }}</span>
          <div class="item__who">
            <b>{{ r.userName }}</b>
            <span>{{ r.userLevel }} · {{ r.time }}</span>
          </div>
          <span class="chip">{{ r.dishName }}</span>
          <div class="item__rate"><RatingStars :value="r.rating" :size="12" show-value /></div>
        </div>

        <p class="item__content">{{ r.content }}</p>

        <div v-if="r.risk" class="item__risk">
          <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8">
            <path d="M12 8v5m0 3.5v.5" stroke-linecap="round" />
            <path d="M10.3 4.2 2.9 17a2 2 0 0 0 1.7 3h14.8a2 2 0 0 0 1.7-3L13.7 4.2a2 2 0 0 0-3.4 0Z" stroke-linejoin="round" />
          </svg>
          系统提示：{{ r.risk }}
        </div>

        <div class="item__dims">
          <span>口味 <b class="num">{{ r.dimensions.taste }}</b></span>
          <span>性价比 <b class="num">{{ r.dimensions.portion }}</b></span>
          <span>卫生 <b class="num">{{ r.dimensions.hygiene }}</b></span>
          <router-link :to="`/dish/${r.dishId}`" class="item__link">查看菜品 →</router-link>
        </div>

        <div class="item__actions">
          <button class="btn btn--primary btn--sm" @click="handle(r, 'approve')">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2">
              <path d="M4 12.5 9 17.5 20 6.5" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
            通过并展示
          </button>
          <button class="btn btn--ghost btn--sm" @click="handle(r, 'reject')">
            <svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2.2">
              <path d="M6 6l12 12M18 6 6 18" stroke-linecap="round" />
            </svg>
            驳回
          </button>
          <span class="item__tip">驳回理由将自动通知发布者</span>
        </div>
      </article>
    </div>

    <EmptyState
      v-else
      title="全部审核完毕"
      desc="当前没有待处理的评价，新的评价提交后会第一时间出现在这里。"
    >
      <button class="btn btn--ghost btn--sm" style="margin-top: 14px" @click="load">刷新列表</button>
    </EmptyState>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import RatingStars from '@/components/RatingStars.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getAuditList, auditReview } from '@/api'

const list = ref([])
const handled = ref(0)

async function load() {
  list.value = await getAuditList()
}

async function handle(row, action) {
  await auditReview({ reviewId: row.id, action })
  list.value = list.value.filter((r) => r.id !== row.id)
  handled.value += 1
  ElMessage.success(action === 'approve' ? '已通过，评价将公开展示' : '已驳回，已通知发布者')
}

onMounted(load)
</script>

<style scoped>
.audit {
  display: grid;
  gap: 16px;
}

.banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 24px 28px;
  border-radius: 22px;
  background: linear-gradient(120deg, #2a2118, #3a2a1c 60%, #241c14);
  color: #fff;
  flex-wrap: wrap;
}

.banner h3 {
  font-size: 18px;
  font-weight: 700;
}

.banner h3 b {
  color: #ffb185;
  font-size: 22px;
  margin-left: 4px;
}

.banner p {
  margin-top: 6px;
  font-size: 12.5px;
  color: rgba(255, 246, 235, 0.6);
  max-width: 560px;
  line-height: 1.7;
}

.banner__stat {
  display: flex;
  gap: 34px;
}

.banner__stat b {
  display: block;
  font-size: 22px;
  font-weight: 800;
}

.banner__stat span {
  font-size: 11px;
  color: rgba(255, 246, 235, 0.5);
}

.list {
  display: grid;
  gap: 14px;
}

.item {
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 20px;
  padding: 20px 24px;
  transition: box-shadow 0.2s ease;
}

.item:hover {
  box-shadow: var(--shadow-sm);
}

.item__top {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.item__avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: #f2ebe0;
  color: var(--ink-2);
  font-size: 13px;
  font-weight: 700;
}

.item__who {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.item__who b {
  font-size: 13.5px;
}

.item__who span {
  font-size: 11px;
  color: var(--ink-4);
}

.item__rate {
  margin-left: auto;
}

.item__content {
  margin-top: 12px;
  font-size: 13.5px;
  line-height: 1.85;
  color: var(--ink-2);
}

.item__risk {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-top: 12px;
  padding: 9px 12px;
  border-radius: 10px;
  background: #fdf6e8;
  border: 1px solid #f6e5c4;
  color: #96701f;
  font-size: 12px;
}

.item__dims {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  flex-wrap: wrap;
}

.item__dims span {
  font-size: 11.5px;
  color: var(--ink-3);
  background: #faf6ef;
  border: 1px solid var(--line);
  padding: 2px 9px;
  border-radius: 99px;
}

.item__dims b {
  color: var(--ink);
}

.item__link {
  margin-left: auto;
  font-size: 12px;
  color: var(--brand-deep);
}

.item__actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 16px;
  padding-top: 16px;
  border-top: 1px dashed var(--line-strong);
  flex-wrap: wrap;
}

.item__tip {
  font-size: 11px;
  color: var(--ink-4);
}

@media (max-width: 700px) {
  .banner {
    padding: 20px;
  }
  .banner__stat {
    gap: 22px;
  }
  .item {
    padding: 16px 18px;
  }
  .item__rate {
    margin-left: 0;
    width: 100%;
  }
}
</style>