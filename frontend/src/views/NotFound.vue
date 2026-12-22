<template>
  <div class="nf">
    <div class="nf__code num">404</div>
    <h1>这道菜还没上架</h1>
    <p>你要找的页面可能已经下架，或者链接输错了一个字。</p>
    <div class="nf__actions">
      <router-link to="/" class="btn btn--primary">回到首页</router-link>
      <router-link to="/dishes" class="btn btn--ghost">去找点吃的</router-link>
    </div>
  </div>
</template>

<script setup></script>

<style scoped>
.nf {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 40px 20px;
  gap: 8px;
}

.nf__code {
  font-size: clamp(90px, 16vw, 160px);
  font-weight: 800;
  line-height: 1;
  letter-spacing: -0.06em;
  background: linear-gradient(120deg, #ffb185, #f05423 55%, #d23f12);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  opacity: 0.9;
}

.nf h1 {
  font-size: 26px;
  font-weight: 800;
  margin-top: 10px;
}

.nf p {
  color: var(--ink-3);
  font-size: 13.5px;
}

.nf__actions {
  display: flex;
  gap: 12px;
  margin-top: 22px;
}
</style>