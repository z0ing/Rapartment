<template>
    <section class="card">
        <div class="toolbar">
            <h2>平台用户</h2>
            <div class="actions">
                <input v-model="phone" placeholder="手机号过滤" style="padding: 7px 9px; border: 1px solid var(--line); border-radius: 8px; font-size: 13px; width: 150px">
                <button @click="load">查询</button>
            </div>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>手机号</th>
                <th>昵称</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in records" :key="item.id">
                <td>{{ item.id }}</td>
                <td>{{ item.phone }}</td>
                <td>{{ item.nickname }}</td>
                <td><span class="pill" :class="{ off: item.status !== 1 }">{{ baseStatus[item.status] }}</span></td>
                <td>
                    <button @click="toggle(item)">{{ item.status === 1 ? '禁用' : '启用' }}</button>
                </td>
            </tr>
            <tr v-if="!loading && records.length === 0">
                <td colspan="5" class="subtle">暂无数据</td>
            </tr>
            </tbody>
        </table>

        <div class="pager">
            <span>共 {{ total }} 条</span>
            <button :disabled="current <= 1" @click="go(-1)">上一页</button>
            <span>第 {{ current }} 页</span>
            <button :disabled="current * size >= total" @click="go(1)">下一页</button>
        </div>
    </section>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { get, post } from '../api';
import { baseStatus } from '../dict';
import { usePage } from '../usePage';

const phone = ref('');
const { current, size, total, records, loading, error, load, go } = usePage(({ current, size }) => {
    const filter = phone.value ? `&phone=${encodeURIComponent(phone.value)}` : '';
    return get(`/admin/user/page?current=${current}&size=${size}${filter}`);
});

async function toggle(item) {
    try {
        await post(`/admin/user/updateStatusById?id=${item.id}&status=${item.status === 1 ? 0 : 1}`);
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

onMounted(load);
</script>
