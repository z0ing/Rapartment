<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { adminGet, clearToken, getToken, request } from './api';

const route = useRoute();
const router = useRouter();
const isPublic = computed(() => Boolean(route.meta.public));
const userName = ref('管理员');

async function loadUser() {
  if (!getToken()) return;
  try {
    const info = await adminGet('/admin/info');
    if (info?.name) userName.value = info.name;
  } catch {
    // 305 等登录态问题由 api 层统一踢回登录页，这里不重复处理
  }
}

async function logout() {
  try {
    await request('/admin/login/logout', { method: 'POST' });
  } catch {
    // 后端失败也要清本地态，避免页面卡在假登录
  }
  clearToken();
  router.push({ name: 'login' });
}

watch(
  () => route.fullPath,
  () => {
    if (!isPublic.value) loadUser();
  }
);

onMounted(loadUser);
</script>

<template>
  <router-view v-if="isPublic" />
  <div v-else class="shell">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">丛</span>
        <div>
          <div class="brand-name">丛寓</div>
          <div class="brand-sub">Rapartment Admin</div>
        </div>
      </div>

      <nav class="nav">
        <router-link to="/rooms" class="nav-item" :class="{ active: route.path.startsWith('/rooms') }">
          <span class="nav-dot"></span>
          房源列表
        </router-link>
        <router-link to="/contracts" class="nav-item" :class="{ active: route.path.startsWith('/contracts') }">
          <span class="nav-dot"></span>
          合同审核
        </router-link>
      </nav>

      <div class="sidebar-foot">
        <div class="user-line">
          <span class="avatar">{{ userName.slice(0, 1) }}</span>
          <span class="user-name">{{ userName }}</span>
        </div>
        <button class="btn-ghost" type="button" @click="logout">退出登录</button>
      </div>
    </aside>

    <main class="main">
      <router-view />
    </main>
  </div>
</template>
