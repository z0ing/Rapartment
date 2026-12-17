<template>
    <router-view v-if="$route.meta.public"/>
    <div v-else class="app-shell">
        <main class="page">
            <router-view/>
        </main>
        <nav class="tabbar">
            <router-link v-for="tab in tabs" :key="tab.path" :to="tab.path" class="tab">
                <span class="tab-icon">{{ tab.icon }}</span>
                <span>{{ tab.label }}</span>
            </router-link>
        </nav>
    </div>
</template>

<script setup>
const tabs = [
    { path: '/home', label: '找房', icon: '🏠' },
    { path: '/history', label: '浏览', icon: '🕘' },
    { path: '/appointments', label: '预约', icon: '📅' },
    { path: '/agreements', label: '租约', icon: '📄' }
];
</script>
