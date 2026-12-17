<template>
    <div>
        <div class="page-head">
            <h1>我的租约</h1>
            <span class="muted">{{ items.length }} 份</span>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>

        <div v-for="item in items" :key="item.id" class="card room-card" @click="$router.push('/agreements/' + item.id)">
            <div class="cover">
                <img v-if="coverOf(item)" :src="coverOf(item)" alt="" @error="$event.target.style.display = 'none'"/>
                <span v-else>房间</span>
            </div>
            <div class="room-main">
                <div class="room-title">{{ item.apartmentName }} · {{ item.roomNumber }}</div>
                <div class="muted" style="font-size:12px">{{ item.leaseStartDate }} 至 {{ item.leaseEndDate }}</div>
                <div class="rent">¥{{ money(item.rent) }}<small> /月</small></div>
                <div class="pills">
                    <span class="pill">{{ statusText(item.leaseStatus) }}</span>
                    <span class="pill">{{ sourceText(item.sourceType) }}</span>
                </div>
            </div>
        </div>

        <div v-if="!items.length" class="empty">暂无租约，先找房预约吧</div>
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { get } from '../api';

const items = ref([]);
const error = ref('');

const money = (value) => Number(value || 0).toFixed(0);
const coverOf = (item) => item.roomGraphVoList?.[0]?.url || '';
const statusText = (status) => ({
    1: '签约待确认', 2: '已签约', 3: '已取消', 4: '已到期', 5: '退租待确认', 6: '已退租', 7: '续约待确认'
}[status] || status);
const sourceText = (source) => ({ 1: '新签', 2: '续约' }[source] || '');

onMounted(async () => {
    try {
        items.value = await get('/app/agreement/listItem');
    } catch (e) {
        error.value = e.message;
    }
});
</script>
