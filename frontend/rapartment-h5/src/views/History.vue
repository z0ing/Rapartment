<template>
    <div>
        <div class="page-head">
            <h1>浏览历史</h1>
            <span class="muted">最多保留 20 条</span>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>

        <div v-for="item in items" :key="item.roomId" class="card room-card" @click="$router.push('/rooms/' + item.roomId)">
            <div class="cover">
                <img v-if="coverOf(item)" :src="coverOf(item)" alt="" @error="$event.target.style.display = 'none'"/>
                <span v-else>{{ item.roomNumber }}</span>
            </div>
            <div class="room-main">
                <div class="room-title">{{ item.apartmentName }} · {{ item.roomNumber }}</div>
                <div class="muted" style="font-size:12px">{{ item.provinceName }}{{ item.cityName }}{{ item.districtName }}</div>
                <div class="rent">¥{{ money(item.rent) }}<small> /月</small></div>
                <div class="muted" style="font-size:11px">{{ item.browseTime?.replace('T', ' ') }}</div>
            </div>
        </div>

        <div v-if="!loading && !items.length" class="empty">还没有浏览记录，去看看房源吧</div>
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { get } from '../api';

const items = ref([]);
const loading = ref(false);
const error = ref('');

const money = (value) => Number(value || 0).toFixed(0);
const coverOf = (item) => item.graphVoList?.[0]?.url || '';

onMounted(async () => {
    loading.value = true;
    try {
        items.value = await get('/app/history/list');
    } catch (e) {
        error.value = e.message;
    } finally {
        loading.value = false;
    }
});
</script>
