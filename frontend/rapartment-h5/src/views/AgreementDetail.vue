<template>
    <div>
        <button class="back" @click="$router.back()">← 返回</button>
        <p class="message error" v-if="error">{{ error }}</p>

        <template v-if="detail">
            <div class="images-row">
                <div v-for="graph in detail.roomGraphVoList" :key="graph.url" class="cover">
                    <img :src="graph.url" alt="" @error="$event.target.style.display = 'none'"/>
                </div>
                <div v-if="!detail.roomGraphVoList?.length" class="cover">暂无图片</div>
            </div>

            <div class="card">
                <div class="room-title">{{ detail.apartmentName }} · {{ detail.roomNumber }}</div>
                <div class="rent">¥{{ money(detail.rent) }}<small> /月</small></div>
                <div class="pills" style="margin-top:6px">
                    <span class="pill">{{ statusText(detail.status) }}</span>
                </div>
            </div>

            <div class="card">
                <div class="section-title">租约信息</div>
                <div class="kv">
                    <span class="k">租约编号</span><span>{{ detail.id }}</span>
                    <span class="k">承租人</span><span>{{ detail.name }}</span>
                    <span class="k">手机号</span><span>{{ detail.phone }}</span>
                    <span class="k">证件号</span><span>{{ detail.identificationNumber }}</span>
                    <span class="k">租期</span><span>{{ detail.leaseStartDate }} 至 {{ detail.leaseEndDate }}</span>
                    <span class="k">租期方案</span><span>{{ detail.leaseTermMonthCount }}{{ detail.leaseTermUnit }}</span>
                    <span class="k">支付方式</span><span>{{ detail.paymentTypeName || '无' }}</span>
                    <span class="k">押金</span><span>¥{{ money(detail.deposit) }}</span>
                    <span class="k">租金</span><span>¥{{ money(detail.rent) }} /月</span>
                    <span class="k">备注</span><span>{{ detail.additionalInfo || '无' }}</span>
                </div>
            </div>
        </template>
    </div>
</template>

<script setup>
import { onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { get } from '../api';

const route = useRoute();
const detail = ref(null);
const error = ref('');

const money = (value) => Number(value || 0).toFixed(0);
const statusText = (status) => ({
    1: '签约待确认', 2: '已签约', 3: '已取消', 4: '已到期', 5: '退租待确认', 6: '已退租', 7: '续约待确认'
}[status] || status);

onMounted(async () => {
    try {
        detail.value = await get('/app/agreement/getDetailById?id=' + route.params.id);
    } catch (e) {
        error.value = e.message;
    }
});
</script>
