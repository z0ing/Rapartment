<template>
    <router-view v-if="$route.meta.public"/>
    <div v-else class="shell">
        <aside class="sidebar">
            <div class="brand">丛寓 · 后台</div>
            <nav>
                <router-link v-for="item in nav" :key="item.path" :to="item.path">
                    {{ item.label }}
                </router-link>
            </nav>
            <button class="logout" @click="logout">退出登录</button>
        </aside>
        <main class="content">
            <header class="topbar">
                <span>{{ currentLabel }}</span>
                <span class="subtle">开发环境 · /admin 代理到 8080</span>
            </header>
            <router-view/>
        </main>
    </div>
</template>

<script setup>
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { clearToken } from './api';

const nav = [
    { path: '/apartments', label: '公寓管理' },
    { path: '/rooms', label: '房间管理' },
    { path: '/appointments', label: '看房预约' },
    { path: '/leases', label: '租约管理' },
    { path: '/users', label: '平台用户' },
    { path: '/posts', label: '岗位管理' },
    { path: '/system-users', label: '后台用户' }
];

const route = useRoute();
const router = useRouter();
const currentLabel = computed(() => nav.find((item) => item.path === route.path)?.label || '');

function logout() {
    clearToken();
    router.push('/login');
}
</script>
