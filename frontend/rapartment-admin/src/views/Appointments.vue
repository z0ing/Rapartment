<template>
    <section class="card">
        <div class="toolbar">
            <h2>看房预约</h2>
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
                <th>姓名</th>
                <th>手机号</th>
                <th>公寓</th>
                <th>预约时间</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in records" :key="item.id">
                <td>{{ item.id }}</td>
                <td>{{ item.name }}</td>
                <td>{{ item.phone }}</td>
                <td>{{ item.apartmentInfo?.name }}</td>
                <td>{{ item.appointmentTime }}</td>
                <td><span class="pill" :class="{ off: item.appointmentStatus === 2 }">{{ appointmentStatus[item.appointmentStatus] }}</span></td>
                <td>
                    <button :disabled="item.appointmentStatus === 3" @click="updateStatus(item, 3)">已看房</button>
                    <button :disabled="item.appointmentStatus === 2" @click="updateStatus(item, 2)">已取消</button>
                </td>
            </tr>
            <tr v-if="!loading && records.length === 0">
                <td colspan="7" class="subtle">暂无数据</td>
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
import { appointmentStatus } from '../dict';
import { usePage } from '../usePage';

const phone = ref('');
const { current, size, total, records, loading, error, load, go } = usePage(({ current, size }) => {
    const filter = phone.value ? `&phone=${encodeURIComponent(phone.value)}` : '';
    return get(`/admin/appointment/page?current=${current}&size=${size}${filter}`);
});

async function updateStatus(item, status) {
    try {
        await post(`/admin/appointment/updateStatusById?id=${item.id}&status=${status}`);
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

onMounted(load);
</script>
