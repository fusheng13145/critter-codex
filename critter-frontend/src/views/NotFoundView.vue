<script setup lang="ts">
import { useRouter } from 'vue-router'
import brandMark from '@/assets/brand-mark-white.png'

const router = useRouter()
</script>

<template>
  <div class="notfound-shell">
    <header class="notfound-head">
      <div class="notfound-brand">
        <img class="notfound-mark" :src="brandMark" alt="青檐万灵册" />
        <div>
          <b>青檐万灵册</b>
          <small>校园生物档案与救助平台</small>
        </div>
      </div>
    </header>

    <main class="notfound-card">
      <div class="notfound-code">404</div>
      <h1>这一页不在名册里</h1>
      <p>链接可能已经失效，或档案编号有误。你可以回到工作台，或返回上一页继续浏览。</p>
      <div class="notfound-actions">
        <button class="btn" type="button" @click="router.replace('/')">回工作台</button>
        <button class="btn ghost" type="button" @click="router.back()">返回上一页</button>
      </div>
    </main>
  </div>
</template>

<style scoped>
.notfound-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--bg);
  color: var(--ink);
}

.notfound-head {
  padding: 22px 32px;
}

.notfound-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.notfound-brand b {
  display: block;
  font-size: 15px;
  letter-spacing: 0.08em;
}

.notfound-brand small {
  display: block;
  margin-top: 2px;
  color: var(--muted);
  font-size: 11px;
  letter-spacing: 0.06em;
}

.notfound-mark {
  width: 32px;
  height: 32px;
  object-fit: contain;
}

.notfound-card {
  width: min(560px, calc(100% - 48px));
  margin: auto;
  padding: 44px 40px 40px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--panel);
  box-shadow: var(--shadow);
  text-align: center;
}

.notfound-code {
  font-family: var(--head);
  font-size: 54px;
  line-height: 1;
  letter-spacing: 0.08em;
  color: var(--accent);
}

.notfound-card h1 {
  margin: 16px 0 10px;
  font-size: 22px;
}

.notfound-card p {
  margin: 0 auto;
  max-width: 420px;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.9;
}

.notfound-actions {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin-top: 26px;
}
</style>
