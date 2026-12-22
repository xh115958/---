<template>
  <div class="mreviews">
    <div class="sum">
      <div class="sum__item">
        <b class="num">{{ list.length }}</b>
        <span>本店评价</span>
      </div>
      <div class="sum__item">
        <b class="num">{{ pending.length }}</b>
        <span>待回复</span>
      </div>
      <div class="sum__item">
        <b class="num">{{ badCount }}</b>
        <span>3 星及以下</span>
      </div>
      <div class="sum__hint">
        <span class="dot"></span>
        回复会展示在评价下方，认真处理差评能明显提升好感度
      </div>
    </div>

    <div class="tabs">
      <button
        v-for="t in tabs"
        :key="t.key"
        class="tab"
        :class="{ 'tab--on': tab === t.key }"
        @click="tab = t.key"
      >
        {{ t.label }}
        <em v-if="t.key === 'pending' && pending.length" class="tab__num">{{ pending.length }}</em>
      </button>
    </div>

    <div class="list">
      <article v-for="r in filtered" :key="r.id" class="item">
        <div class="item__head">
          <span class="item__avatar">{{ r.userName.slice(0, 1) }}</span>
          <div class="item__who">
            <b>{{ r.userName }}</b>
            <span>{{ r.userLevel }} · {{ r.time }}</span>
          </div>
          <span class="chip">{{ r.dishName }}</span>
          <div class="item__rate">
            <RatingStars :value="r.rating" :size="13" show-value />
          </div>
        </div>

        <p class="item__content">{{ r.content }}</p>

        <div v-if="r.images?.length" class="item__imgs">
          <img v-for="(img, i) in r.images" :key="i" :src="img" alt="" />
        </div>

        <div class="item__dims">
          <span>口味 <b class="num">{{ r.dimensions.taste }}</b></span>
          <span>性价比 <b class="num">{{ r.dimensions.portion }}</b></span>
          <span>卫生 <b class="num">{{ r.dimensions.hygiene }}</b></span>
          <span class="item__likes">👍 {{ r.likes }}</span>
        </div>

        <div v-if="r.reply" class="item__reply">
          <b>我的回复</b>
          <span>{{ r.reply }}</span>
          <button class="item__edit" @click="openReply(r)">修改</button>
        </div>

        <div v-else class="item__actions">
          <button class="btn btn--primary btn--sm" @click="openReply(r)">回复这条评价</button>
          <span class="item__tip">24 小时内回复的用户满意度提升约 18%</span>
        </div>
      </article>
    </div>

    <el-dialog v-model="dialogVisible" title="回复评价" width="480px" align-center>
      <div v-if="current" class="quote">
        <span class="quote__user">{{ current.userName }}</span>
        <p>{{ current.content }}</p>
      </div>
      <el-input
        v-model="replyText"
        type="textarea"
        :rows="4"
        maxlength="120"
        show-word-limit
        placeholder="态度诚恳、给出具体改进方案，效果最好"
      />
      <template #footer>
        <button class="btn btn--ghost" @click="dialogVisible = false">取消</button>
        <button class="btn btn--primary" @click="submitReply">发布回复</button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import RatingStars from '@/components/RatingStars.vue'
import { getMerchantOverview, replyReview } from '@/api'

const list = ref([])
const tab = ref('all')
const dialogVisible = ref(false)
const current = ref(null)
const replyText = ref('')

const tabs = [
  { key: 'all', label: '全部' },
  { key: 'pending', label: '待回复' },
  { key: 'replied', label: '已回复' },
  { key: 'bad', label: '差评' }
]

const pending = computed(() => list.value.filter((r) => !r.reply))
const badCount = computed(() => list.value.filter((r) => r.rating <= 3).length)

const filtered = computed(() => {
  if (tab.value === 'pending') return pending.value
  if (tab.value === 'replied') return list.value.filter((r) => r.reply)
  if (tab.value === 'bad') return list.value.filter((r) => r.rating <= 3)
  return list.value
})

function openReply(r) {
  current.value = r
  replyText.value = r.reply || ''
  dialogVisible.value = true
}

async function submitReply() {
  if (!replyText.value.trim()) return ElMessage.warning('请输入回复内容')
  await replyReview({ reviewId: current.value.id, content: replyText.value.trim() })
  current.value.reply = replyText.value.trim()
  dialogVisible.value = false
  ElMessage.success('回复已发布')
}

onMounted(async () => {
  const data = await getMerchantOverview()
  list.value = data.reviews
})
</script>

<style scoped>
.mreviews {
  display: grid;
  gap: 16px;
}

.sum {
  display: flex;
  align-items: center;
  gap: 36px;
  padding: 20px 26px;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 20px;
  flex-wrap: wrap;
}

.sum__item b {
  font-size: 24px;
  font-weight: 800;
  line-height: 1.2;
}

.sum__item span {
  display: block;
  font-size: 11.5px;
  color: var(--ink-3);
}

.sum__hint {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
  color: var(--ink-3);
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--brand);
}

.tabs {
  display: flex;
  gap: 6px;
  padding: 5px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid var(--line);
  border-radius: 99px;
  width: fit-content;
}

.tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: none;
  background: transparent;
  padding: 8px 18px;
  border-radius: 99px;
  font-size: 13px;
  color: var(--ink-3);
  cursor: pointer;
  font-family: inherit;
  transition: all 0.18s ease;
}

.tab--on {
  background: var(--ink);
  color: #fff;
  font-weight: 600;
}

.tab__num {
  font-style: normal;
  font-size: 10.5px;
  background: var(--brand);
  color: #fff;
  padding: 0 6px;
  border-radius: 99px;
  line-height: 16px;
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
}

.item__head {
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
  background: var(--brand-soft);
  color: var(--brand-deep);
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

.item__imgs {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.item__imgs img {
  width: 84px;
  height: 84px;
  border-radius: 12px;
  object-fit: cover;
}

.item__dims {
  display: flex;
  gap: 8px;
  margin-top: 12px;
  flex-wrap: wrap;
  align-items: center;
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

.item__likes {
  margin-left: auto;
}

.item__reply {
  display: flex;
  gap: 10px;
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f7faf7;
  border-left: 3px solid var(--sage);
  font-size: 12.5px;
  color: var(--ink-2);
  align-items: flex-start;
}

.item__reply b {
  color: var(--sage);
  flex-shrink: 0;
}

.item__edit {
  margin-left: auto;
  border: none;
  background: transparent;
  color: var(--ink-4);
  font-size: 11.5px;
  cursor: pointer;
  font-family: inherit;
}

.item__actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 14px;
  flex-wrap: wrap;
}

.item__tip {
  font-size: 11px;
  color: var(--ink-4);
}

.quote {
  padding: 12px 14px;
  border-radius: 12px;
  background: #faf6ef;
  margin-bottom: 14px;
}

.quote__user {
  font-size: 11.5px;
  color: var(--ink-3);
}

.quote p {
  font-size: 13px;
  color: var(--ink-2);
  margin-top: 4px;
  line-height: 1.7;
}

@media (max-width: 700px) {
  .sum {
    gap: 20px;
  }
  .sum__hint {
    margin-left: 0;
    width: 100%;
  }
}
</style>