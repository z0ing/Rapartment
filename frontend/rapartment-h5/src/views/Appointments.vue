<template>
    <div>
        <div class="page-head">
            <h1>我的预约</h1>
            <span class="muted">{{ items.length }} 条</span>
        </div>

        <p class="message" :class="error ? 'error' : 'ok'">{{ error || message }}</p>

        <div v-for="item in items" :key="item.id" class="card">
            <div class="room-card">
                <div class="cover">
                    <img v-if="coverOf(item)" :src="coverOf(item)" alt="" @error="$event.target.style.display = 'none'"/>
                    <span v-else>公寓</span>
                </div>
                <div class="room-main">
                    <div class="room-title">{{ item.apartmentName }}</div>
                    <div class="muted" style="font-size:12px">看房时间 {{ item.appointmentTime }}</div>
                    <div class="pills">
                        <span class="pill">{{ statusText(item.appointmentStatus) }}</span>
                    </div>
                </div>
            </div>
            <button v-if="item.appointmentStatus === 1" class="btn danger block" style="margin-top:10px"
                    @click="cancel(item.id)">取消预约
            </button>
        </div>

        <div v-if="!items.length" class="empty">还没有预约记录，去房源详情页约看房吧</div>
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { get, post } from '../api';

const items = ref([]);
const error = ref('');
const message = ref('');

const coverOf = (item) => item.graphVoList?.[0]?.url || '';
const statusText = (status) => ({ 1: '待看房', 2: '已取消', 3: '已看房' }[status] || status);

async function load() {
    try {
        items.value = await get('/app/appointment/listItem');
    } catch (e) {
        error.value = e.message;
    }
}

async function cancel(id) {
    error.value = '';
    message.value = '';
    try {
        await post('/app/appointment/cancel?id=' + id);
        message.value = '预约已取消';
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

onMounted(load);
</script>
