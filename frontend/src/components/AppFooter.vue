<template>
  <footer class="footer">
    <div class="page footer__inner">
      <div class="footer__brand">
        <div class="footer__logo">
          <span class="mark">食</span>
          <span>食光</span>
        </div>
        <p>一个由学生共同维护的校园食堂口味地图。<br />每一份评价，都在帮下一位同学少踩一次坑。</p>
        <div class="footer__tags">
          <span>Vue 3</span>
          <span>Spring Boot</span>
          <span>毕设作品</span>
        </div>
      </div>

      <div class="footer__col">
        <h4>逛逛</h4>
        <router-link to="/">首页</router-link>
        <router-link to="/dishes">找菜</router-link>
        <router-link to="/dishes?tag=减脂">减脂专区</router-link>
        <router-link to="/dishes?sort=hot">本周热榜</router-link>
      </div>

      <div class="footer__col">
        <h4>参与</h4>
        <router-link to="/me">写评价</router-link>
        <router-link to="/me?tab=fav">想吃清单</router-link>
        <router-link to="/login">商家入驻</router-link>
        <router-link to="/login">意见反馈</router-link>
      </div>

      <div class="footer__col footer__note">
        <h4>数据说明</h4>
        <p>页面数据来自同学们真实提交的菜品评价与系统推荐日志，推荐结果均附带可解释理由。</p>
        <div class="footer__time">
          <span class="dot"></span>
          数据同步于 {{ syncedAt }}
        </div>
      </div>
    </div>

    <div class="page footer__bottom">
      <span>© 2026 食光 · 校园菜品评价与推荐系统</span>
      <span class="footer__meta">软件工程专业毕业设计 · 前端基于 Vue3 + Vite 实现</span>
    </div>
  </footer>
</template>

<script setup>
const d = new Date()
const p = (n) => String(n).padStart(2, '0')
const syncedAt = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
</script>

<style scoped>
.footer {
  margin-top: 80px;
  background: #211b14;
  color: rgba(255, 246, 235, 0.72);
  border-radius: 40px 40px 0 0;
  overflow: hidden;
  position: relative;
}

.footer::before {
  content: '';
  position: absolute;
  inset: -40% 40% auto -10%;
  height: 320px;
  background: radial-gradient(closest-side, rgba(240, 84, 35, 0.24), transparent);
  pointer-events: none;
}

.footer__inner {
  display: grid;
  grid-template-columns: 1.6fr 0.8fr 0.8fr 1.2fr;
  gap: 48px;
  padding-top: 64px;
  padding-bottom: 44px;
  position: relative;
}

.footer__logo {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 20px;
  font-weight: 800;
  color: #fff;
  letter-spacing: 0.06em;
}

.mark {
  width: 34px;
  height: 34px;
  border-radius: 11px;
  display: grid;
  place-items: center;
  font-size: 17px;
  background: linear-gradient(140deg, #ff9a52, #f05423 60%, #cf3d10);
  color: #fff;
}

.footer__brand p {
  margin-top: 16px;
  font-size: 13px;
  line-height: 1.9;
  color: rgba(255, 246, 235, 0.55);
}

.footer__tags {
  display: flex;
  gap: 8px;
  margin-top: 20px;
  flex-wrap: wrap;
}

.footer__tags span {
  font-size: 11.5px;
  padding: 4px 10px;
  border-radius: 99px;
  border: 1px solid rgba(255, 246, 235, 0.16);
  color: rgba(255, 246, 235, 0.6);
}

.footer__col {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.footer__col h4 {
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: rgba(255, 246, 235, 0.42);
  margin-bottom: 4px;
  font-weight: 600;
}

.footer__col a {
  font-size: 13.5px;
  color: rgba(255, 246, 235, 0.72);
  transition: color 0.18s ease;
  width: fit-content;
}

.footer__col a:hover {
  color: #ff9a52;
}

.footer__note p {
  font-size: 12.5px;
  line-height: 1.9;
  color: rgba(255, 246, 235, 0.5);
}

.footer__time {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 11.5px;
  color: rgba(255, 246, 235, 0.42);
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #63c07b;
  box-shadow: 0 0 0 4px rgba(99, 192, 123, 0.16);
}

.footer__bottom {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding-top: 20px;
  padding-bottom: 28px;
  border-top: 1px solid rgba(255, 246, 235, 0.08);
  font-size: 12px;
  color: rgba(255, 246, 235, 0.4);
  flex-wrap: wrap;
}

@media (max-width: 900px) {
  .footer__inner {
    grid-template-columns: 1fr 1fr;
    gap: 32px;
    padding-top: 44px;
  }
  .footer__note {
    grid-column: span 2;
  }
  .footer {
    margin-top: 48px;
    border-radius: 28px 28px 0 0;
  }
}
</style>