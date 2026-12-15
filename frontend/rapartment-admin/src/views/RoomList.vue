<script setup>
import { computed, onMounted, ref } from 'vue';
import { adminGet } from '../api';

const rooms = ref([]);
const loading = ref(true);
const error = ref('');
const keyword = ref('');

const filtered = computed(() => {
  const k = keyword.value.trim().toLowerCase();
  if (!k) return rooms.value;
  return rooms.value.filter(r =>
    [r.roomNumber, r.apartmentName, r.cityName, r.districtName, r.addressDetail]
      .some(v => (v || '').toLowerCase().includes(k))
  );
});

const publishedCount = computed(() => rooms.value.filter(r => r.isRelease === 1).length);

function formatRent(v) {
  if (v === null || v === undefined) return '—';
  return Number(v).toLocaleString('zh-CN');
}

function statusText(v) {
  return v === 1 ? '已发布' : '未发布';
}

function locationOf(r) {
  if (r.addressDetail) return r.addressDetail;
  const city = r.cityName === '市辖区' ? '' : r.cityName;
  return [city, r.districtName].filter(Boolean).join(' · ') || '地址待补';
}

function hideBroken(e) {
  e.target.classList.add('img-failed');
  e.target.style.display = 'none';
}

async function load() {
  loading.value = true;
  error.value = '';
  try {
    rooms.value = (await adminGet('/admin/room/list')) || [];
  } catch (e) {
    error.value = e.message;
  } finally {
    loading.value = false;
  }
}

onMounted(load);
</script>

<template>
  <div class="page">
    <header class="page-head">
      <div>
        <div class="eyebrow">ROOMS · b1</div>
        <h1>房源列表</h1>
        <p class="page-sub">点击房源进入详情页，详情接口走「6 次查询 Java 拼装 + Redis 缓存三件套」。</p>
      </div>
      <div class="head-stats">
        <div class="stat">
          <strong>{{ rooms.length }}</strong>
          <span>全部房源</span>
        </div>
        <div class="stat">
          <strong>{{ publishedCount }}</strong>
          <span>已发布</span>
        </div>
      </div>
    </header>

    <div class="toolbar">
      <div class="search">
        <span class="search-icon"></span>
        <input v-model="keyword" type="text" placeholder="按房间号 / 公寓 / 地址筛选" />
      </div>
      <span class="toolbar-note">共 {{ filtered.length }} 条</span>
    </div>

    <p v-if="error" class="banner error">{{ error }}</p>

    <div v-if="loading" class="state-box">正在加载房源…</div>
    <div v-else-if="!error && filtered.length === 0" class="state-box">
      {{ rooms.length === 0 ? '暂无房源数据' : '没有匹配的房源' }}
    </div>

    <div v-else class="room-grid">
      <router-link v-for="room in filtered" :key="room.id" :to="`/rooms/${room.id}`" class="room-card">
        <div class="room-cover">
          <img
            v-if="room.coverUrl"
            :src="room.coverUrl"
            :alt="`${room.apartmentName || ''} ${room.roomNumber}`"
            loading="lazy"
            @error="hideBroken"
          />
          <div v-else class="cover-fallback">
            <span>{{ room.apartmentName ? room.apartmentName.slice(0, 1) : '房' }}</span>
          </div>
          <span class="badge" :class="room.isRelease === 1 ? 'badge-ok' : 'badge-muted'">
            {{ statusText(room.isRelease) }}
          </span>
        </div>
        <div class="room-body">
          <div class="room-title-row">
            <h3>{{ room.roomNumber }} 室</h3>
            <span class="room-apartment">{{ room.apartmentName || '未命名公寓' }}</span>
          </div>
          <p class="room-loc">{{ locationOf(room) }}</p>
          <div class="room-foot">
            <span class="rent">¥{{ formatRent(room.rent) }}<small> /月</small></span>
            <span class="detail-link">查看详情 →</span>
          </div>
        </div>
      </router-link>
    </div>
  </div>
</template>
