<template>
  <div class="ai-wrap">
    <transition name="ai-pop">
      <section v-if="open" class="ai-panel">
        <header class="ai-head">
          <span class="ai-head__mark">AI</span>
          <div class="ai-head__meta">
            <b>{{ status?.name || '食光 AI 助手' }}</b>
            <i>{{ status?.placeholder ? '预留模式 · 当前为 Mock 回复' : status?.enabled ? '已接入大模型' : '功能预留' }}</i>
          </div>
          <button class="ai-head__close" title="收起" @click="open = false">×</button>
        </header>

        <div ref="listRef" class="ai-body">
          <div v-for="m in messages" :key="m.id" class="ai-msg" :class="`ai-msg--${m.role}`">
            <span v-if="m.role === 'assistant'" class="ai-msg__avatar">AI</span>
            <p>{{ m.content }}</p>
          </div>
          <div v-if="sending" class="ai-msg ai-msg--assistant">
            <span class="ai-msg__avatar">AI</span>
            <p class="ai-typing">正在思考…</p>
          </div>
        </div>

        <div v-if="quickQuestions.length" class="ai-quick">
          <button v-for="q in quickQuestions" :key="q" :disabled="sending" @click="send(q)">{{ q }}</button>
        </div>

        <footer v-if="user.isLogin" class="ai-foot">
          <textarea
            v-model="draft"
            rows="2"
            maxlength="500"
            placeholder="问问推荐理由、食安工单或系统使用…（Enter 发送）"
            @keydown.enter.exact.prevent="send()"
          ></textarea>
          <button class="ai-send" :disabled="sending || !draft.trim()" @click="send()">发送</button>
        </footer>
        <footer v-else class="ai-foot ai-foot--guest">
          <span>登录后即可使用智能问答助手</span>
          <button class="ai-login" @click="goLogin">去登录</button>
        </footer>
      </section>
    </transition>

    <button class="ai-fab" :class="{ 'ai-fab--open': open }" title="AI 智能问答助手" @click="toggle">
      <svg v-if="!open" viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" stroke-width="1.9">
        <path d="M12 3l1.9 4.6L18.5 9.5l-4.6 1.9L12 16l-1.9-4.6L5.5 9.5l4.6-1.9L12 3ZM18 15l.9 2.1L21 18l-2.1.9L18 21l-.9-2.1L15 18l2.1-.9L18 15Z" stroke-linejoin="round" />
      </svg>
      <svg v-else viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="2.2">
        <path d="M6 6l12 12M18 6 6 18" stroke-linecap="round" />
      </svg>
      <span v-if="!open && user.isLogin && status?.enabled" class="ai-fab__dot"></span>
    </button>
  </div>
</template>

<script setup>
import { nextTick, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getAiStatus, aiChat } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const user = useUserStore()

const open = ref(false)
const status = ref(null)
const loaded = ref(false)
const messages = ref([])
const draft = ref('')
const sending = ref(false)
const sessionId = ref('')
const listRef = ref(null)
let seq = 0

function push(role, content) {
  seq += 1
  messages.value.push({ id: seq, role, content })
  nextTick(() => {
    if (listRef.value) listRef.value.scrollTop = listRef.value.scrollHeight
  })
}

const quickQuestions = ref([])

async function loadStatus() {
  if (loaded.value) return
  loaded.value = true
  try {
    status.value = await getAiStatus()
  } catch (e) {
    status.value = null
  }
  quickQuestions.value = status.value?.quickQuestions || [
    '今天吃什么？',
    '推荐是怎么算出来的？',
    '食安整改工单怎么流转？'
  ]
  if (!messages.value.length) {
    push(
      'assistant',
      status.value?.welcome ||
        '你好，我是食光 AI 助手（当前为功能预留的 Mock 模式）。你可以问我菜品推荐、食安工单流转等问题。'
    )
  }
}

function toggle() {
  open.value = !open.value
  if (open.value) loadStatus()
}

async function send(text) {
  const content = String(text ?? draft.value).trim()
  if (!content || sending.value) return
  if (!user.isLogin) {
    ElMessage.warning('请先登录后再使用 AI 助手')
    return
  }
  push('user', content)
  draft.value = ''
  sending.value = true
  try {
    const res = await aiChat({ message: content, sessionId: sessionId.value || undefined })
    sessionId.value = res?.sessionId || sessionId.value
    push('assistant', res?.reply || '暂时没有回复，请稍后再试。')
    if (res?.placeholder && status.value) status.value = { ...status.value, placeholder: true }
  } catch (e) {
    // 请求层已提示错误，这里补充一条兜底回复，避免对话中断
    push('assistant', '抱歉，AI 助手暂时不可用，请稍后再试。')
  } finally {
    sending.value = false
  }
}

function goLogin() {
  open.value = false
  router.push({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } })
}

watch(
  () => user.isLogin,
  (logged) => {
    if (!logged) {
      messages.value = []
      sessionId.value = ''
      loaded.value = false
      status.value = null
    } else if (open.value) {
      loadStatus()
    }
  }
)
</script>

<style scoped>
.ai-wrap {
  position: fixed;
  right: 26px;
  bottom: 26px;
  z-index: 90;
}

.ai-fab {
  position: relative;
  width: 54px;
  height: 54px;
  border-radius: 50%;
  border: none;
  cursor: pointer;
  display: grid;
  place-items: center;
  color: #fff;
  background: linear-gradient(140deg, #ff9a52, #f05423 60%, #cf3d10);
  box-shadow: 0 18px 34px -14px rgba(240, 84, 35, 0.85);
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.ai-fab:hover {
  transform: translateY(-3px) scale(1.03);
}

.ai-fab--open {
  background: #2b241d;
  box-shadow: 0 14px 28px -16px rgba(31, 26, 20, 0.7);
}

.ai-fab__dot {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: #58b36f;
  border: 2px solid #fff;
}

.ai-panel {
  position: absolute;
  right: 0;
  bottom: 68px;
  width: 372px;
  max-width: calc(100vw - 36px);
  height: 520px;
  max-height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid var(--line);
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 28px 60px -24px rgba(31, 26, 20, 0.45);
}

.ai-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  background: linear-gradient(135deg, #fff7ef, #fff);
  border-bottom: 1px solid var(--line);
}

.ai-head__mark {
  width: 34px;
  height: 34px;
  border-radius: 12px;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 800;
  color: #fff;
  background: linear-gradient(140deg, #ff9a52, #f05423);
}

.ai-head__meta {
  display: flex;
  flex-direction: column;
  min-width: 0;
  line-height: 1.25;
}

.ai-head__meta b {
  font-size: 13.5px;
  font-weight: 700;
}

.ai-head__meta i {
  font-style: normal;
  font-size: 10.5px;
  color: var(--ink-3);
  margin-top: 2px;
}

.ai-head__close {
  margin-left: auto;
  width: 28px;
  height: 28px;
  border-radius: 8px;
  border: none;
  background: transparent;
  color: var(--ink-3);
  font-size: 20px;
  cursor: pointer;
}

.ai-head__close:hover {
  background: #f5efe6;
  color: var(--ink);
}

.ai-body {
  flex: 1;
  overflow-y: auto;
  padding: 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  background: #fbf8f3;
}

.ai-msg {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  max-width: 100%;
}

.ai-msg p {
  margin: 0;
  padding: 9px 12px;
  border-radius: 14px;
  font-size: 12.5px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.ai-msg--assistant p {
  background: #fff;
  border: 1px solid var(--line);
  color: var(--ink);
  border-top-left-radius: 4px;
}

.ai-msg--user {
  justify-content: flex-end;
}

.ai-msg--user p {
  background: linear-gradient(135deg, #f05423, #e24a1c);
  color: #fff;
  border-top-right-radius: 4px;
}

.ai-msg__avatar {
  width: 24px;
  height: 24px;
  flex-shrink: 0;
  border-radius: 8px;
  display: grid;
  place-items: center;
  font-size: 9px;
  font-weight: 800;
  color: #fff;
  background: #2b241d;
  margin-top: 2px;
}

.ai-typing {
  color: var(--ink-3);
}

.ai-quick {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding: 10px 14px 4px;
  background: #fff;
  border-top: 1px solid var(--line);
}

.ai-quick button {
  border: 1px solid var(--line);
  background: #faf6ef;
  color: var(--ink-2);
  font-size: 11px;
  padding: 5px 10px;
  border-radius: 99px;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.16s ease;
}

.ai-quick button:hover {
  border-color: var(--brand-soft-2);
  background: var(--brand-soft);
  color: var(--brand-deep);
}

.ai-foot {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding: 10px 14px 14px;
  background: #fff;
}

.ai-foot textarea {
  flex: 1;
  resize: none;
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 9px 11px;
  font-size: 12.5px;
  line-height: 1.5;
  font-family: inherit;
  color: var(--ink);
  outline: none;
  background: #fbf8f3;
}

.ai-foot textarea:focus {
  border-color: var(--brand-soft-2);
  background: #fff;
  box-shadow: 0 0 0 3px rgba(240, 84, 35, 0.08);
}

.ai-send {
  height: 38px;
  padding: 0 16px;
  border-radius: 12px;
  border: none;
  background: linear-gradient(135deg, #f05423, #d94517);
  color: #fff;
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  font-family: inherit;
}

.ai-send:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.ai-foot--guest {
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: var(--ink-3);
  border-top: 1px solid var(--line);
}

.ai-login {
  border: none;
  background: var(--brand);
  color: #fff;
  height: 32px;
  padding: 0 14px;
  border-radius: 10px;
  font-size: 12px;
  cursor: pointer;
  font-family: inherit;
}

.ai-pop-enter-active,
.ai-pop-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.ai-pop-enter-from,
.ai-pop-leave-to {
  opacity: 0;
  transform: translateY(10px) scale(0.98);
}

@media (max-width: 560px) {
  .ai-wrap {
    right: 16px;
    bottom: 16px;
  }
}
</style>