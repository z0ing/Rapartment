<script setup>
import { onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { request, setToken } from '../api';

const router = useRouter();
const route = useRoute();

const form = reactive({ username: 'admin', password: '123456', captchaCode: '' });
const captcha = ref({ key: '', image: '' });
const error = ref('');
const loading = ref(false);
const captchaLoading = ref(false);

async function refreshCaptcha() {
  captchaLoading.value = true;
  try {
    const res = await request('/admin/login/captcha', { auth: false });
    if (res?.code === 200 && res.data) {
      captcha.value = { key: res.data.key, image: res.data.image };
      form.captchaCode = '';
    } else {
      error.value = res?.message || '验证码获取失败';
    }
  } catch (e) {
    error.value = '无法连接后台服务：' + e.message;
  } finally {
    captchaLoading.value = false;
  }
}

async function submit() {
  if (loading.value) return;
  if (!form.captchaCode.trim()) {
    error.value = '请输入验证码';
    return;
  }
  loading.value = true;
  error.value = '';
  try {
    const res = await request('/admin/login', {
      method: 'POST',
      auth: false,
      body: {
        username: form.username,
        password: form.password,
        captchaKey: captcha.value.key,
        captchaCode: form.captchaCode.trim()
      }
    });
    if (res?.code !== 200 || !res.data) {
      error.value = res?.message || '登录失败';
      await refreshCaptcha();
      return;
    }
    setToken(res.data);
    router.replace(typeof route.query.redirect === 'string' ? route.query.redirect : '/rooms');
  } catch (e) {
    error.value = '登录请求失败：' + e.message;
    await refreshCaptcha();
  } finally {
    loading.value = false;
  }
}

onMounted(refreshCaptcha);
</script>

<template>
  <div class="login-page">
    <section class="login-hero">
      <div class="hero-brand">
        <span class="brand-mark big">丛</span>
        <span class="brand-name light">丛寓</span>
      </div>
      <h1>长租公寓租赁平台<br /><em>后台管理</em></h1>
      <p class="hero-desc">
        房源聚合与缓存、JWT + Redis 登录态、AI 合同风险审核——一条从入口验到落库的完整链路。
      </p>
      <ul class="hero-points">
        <li>房源详情 6 次查询 Java 拼装 + 缓存三件套</li>
        <li>无状态 JWT 配可撤销 Redis 会话</li>
        <li>独立 AI 进程：上传 → 抽取 → 规则检索 → 流式出报告</li>
      </ul>
      <div class="hero-foot">Rapartment · 2026</div>
    </section>

    <section class="login-panel">
      <div class="login-card">
        <div class="eyebrow">ADMIN LOGIN</div>
        <h2>登录后台</h2>
        <p class="login-sub">演示账号已预填：admin / 123456</p>

        <form class="form" @submit.prevent="submit">
          <label class="field">
            <span>用户名</span>
            <input v-model.trim="form.username" type="text" autocomplete="username" placeholder="请输入用户名" />
          </label>

          <label class="field">
            <span>密码</span>
            <input v-model.trim="form.password" type="password" autocomplete="current-password" placeholder="请输入密码" />
          </label>

          <label class="field">
            <span>验证码</span>
            <div class="captcha-row">
              <input v-model.trim="form.captchaCode" type="text" maxlength="4" placeholder="输入右侧四位字符" />
              <button class="captcha-box" type="button" title="点击刷新验证码" @click="refreshCaptcha">
                <img v-if="captcha.image" :src="captcha.image" alt="验证码" />
                <span v-else>{{ captchaLoading ? '加载中…' : '点我刷新' }}</span>
              </button>
            </div>
          </label>

          <p v-if="error" class="form-error">{{ error }}</p>

          <button class="btn-primary" type="submit" :disabled="loading">
            {{ loading ? '登录中…' : '进入后台' }}
          </button>
        </form>

        <p class="login-foot">验证码存 Redis（5 分钟 TTL）· 登录写 <code>admin:token:&lt;uid&gt;</code>（24h）</p>
      </div>
    </section>
  </div>
</template>
