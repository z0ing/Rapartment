<template>
    <div>
        <div class="page-head">
            <h1>丛寓</h1>
            <span class="muted">共 {{ total }} 间房源</span>
        </div>

        <div class="card">
            <div class="filters">
                <select v-model="filters.provinceId" @change="onProvinceChange">
                    <option value="">全部省份</option>
                    <option v-for="p in provinces" :key="p.id" :value="p.id">{{ p.name }}</option>
                </select>
                <select v-model="filters.cityId" :disabled="!cities.length" @change="onCityChange">
                    <option value="">全部城市</option>
                    <option v-for="c in cities" :key="c.id" :value="c.id">{{ c.name }}</option>
                </select>
                <select v-model="filters.districtId" :disabled="!districts.length">
                    <option value="">全部区县</option>
                    <option v-for="d in districts" :key="d.id" :value="d.id">{{ d.name }}</option>
                </select>
                <select v-model="filters.paymentTypeId">
                    <option value="">不限支付方式</option>
                    <option v-for="p in payments" :key="p.id" :value="p.id">{{ p.name }}</option>
                </select>
                <input v-model.trim="filters.minRent" type="number" placeholder="最低租金"/>
                <input v-model.trim="filters.maxRent" type="number" placeholder="最高租金"/>
                <select v-model="filters.orderType">
                    <option value="">默认排序</option>
                    <option value="asc">租金从低到高</option>
                    <option value="desc">租金从高到低</option>
                </select>
                <button class="btn primary" :disabled="loading" @click="search(true)">查询</button>
            </div>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>

        <div v-for="room in rooms" :key="room.id" class="card room-card" @click="$router.push('/rooms/' + room.id)">
            <div class="cover">
                <img v-if="coverOf(room)" :src="coverOf(room)" alt="" @error="$event.target.style.display = 'none'"/>
                <span v-else>{{ room.roomNumber }}</span>
            </div>
            <div class="room-main">
                <div class="room-title">{{ room.apartmentInfo?.name }} · {{ room.roomNumber }}</div>
                <div class="muted" style="font-size:12px">
                    {{ room.apartmentInfo?.cityName }}{{ room.apartmentInfo?.districtName }}
                </div>
                <div class="rent">¥{{ money(room.rent) }}<small> /月</small></div>
                <div class="pills">
                    <span v-for="label in room.labelInfoList" :key="label.id" class="pill">{{ label.name }}</span>
                </div>
            </div>
        </div>

        <div v-if="!loading && !rooms.length" class="empty">没有符合条件的房源</div>

        <button v-if="rooms.length < total" class="btn block load-more" :disabled="loading" @click="search(false)">
            {{ loading ? '加载中...' : '加载更多' }}
        </button>
    </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { get } from '../api';

const provinces = ref([]);
const cities = ref([]);
const districts = ref([]);
const payments = ref([]);
const rooms = ref([]);
const total = ref(0);
const loading = ref(false);
const error = ref('');
const page = ref(1);
const size = 5;

const filters = reactive({
    provinceId: '',
    cityId: '',
    districtId: '',
    paymentTypeId: '',
    minRent: '',
    maxRent: '',
    orderType: ''
});

const money = (value) => Number(value || 0).toFixed(0);
const coverOf = (room) => room.graphVoList?.[0]?.url || '';

function queryString() {
    const params = new URLSearchParams({ current: page.value, size });
    Object.entries(filters).forEach(([key, value]) => {
        if (value !== '' && value !== null && value !== undefined) {
            params.set(key, value);
        }
    });
    return params.toString();
}

async function search(reset) {
    error.value = '';
    loading.value = true;
    if (reset) {
        page.value = 1;
        rooms.value = [];
    }
    try {
        const data = await get('/app/room/pageItem?' + queryString());
        rooms.value = reset ? data.records : rooms.value.concat(data.records);
        total.value = Number(data.total);
    } catch (e) {
        error.value = e.message;
    } finally {
        loading.value = false;
    }
}

async function onProvinceChange() {
    filters.cityId = '';
    filters.districtId = '';
    districts.value = [];
    try {
        cities.value = filters.provinceId ? await get('/app/region/city/listByProvinceId?id=' + filters.provinceId) : [];
    } catch (e) {
        error.value = e.message;
    }
}

async function onCityChange() {
    filters.districtId = '';
    try {
        districts.value = filters.cityId ? await get('/app/region/district/listByCityId?id=' + filters.cityId) : [];
    } catch (e) {
        error.value = e.message;
    }
}

onMounted(async () => {
    try {
        [provinces.value, payments.value] = await Promise.all([
            get('/app/region/province/list'),
            get('/app/payment/list')
        ]);
    } catch (e) {
        error.value = e.message;
    }
    await search(true);
});
</script>
