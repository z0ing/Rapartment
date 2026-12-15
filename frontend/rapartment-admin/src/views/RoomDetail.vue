<script setup>
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { adminGet } from '../api';

const route = useRoute();
const room = ref(null);
const loading = ref(true);
const error = ref('');
const activeImg = ref(0);

const images = computed(() => (room.value?.graphInfoList || []).map(g => g.url).filter(Boolean));
const address = computed(() => {
  const r = room.value;
  if (!r) return '';
  if (r.addressDetail) return r.addressDetail;
  return [[r.provinceName, r.cityName === '市辖区' ? '' : r.cityName, r.districtName]
    .filter(Boolean).join(' '), r.addressDetail].filter(Boolean).join(' ');
});

function formatRent(v) {
  if (v === null || v === undefined) return '—';
  return Number(v).toLocaleString('zh-CN');
}

function hideBroken(e) {
  e.target.style.display = 'none';
}

async function load() {
  loading.value = true;
  error.value = '';
  room.value = null;
  activeImg.value = 0;
  try {
    const data = await adminGet('/admin/room/detail?id=' + encodeURIComponent(route.params.id));
    if (data && data.id) {
      room.value = data;
    } else {
      error.value = '未找到该房源（不存在，或正处于空值缓存续命期）。';
    }
  } catch (e) {
    error.value = e.message;
  } finally {
    loading.value = false;
  }
}

watch(() => route.params.id, load);
onMounted(load);
</script>

<template>
  <div class="page">
    <router-link to="/rooms" class="back-link">← 返回房源列表</router-link>

    <div v-if="loading" class="state-box">正在加载房源详情…</div>
    <div v-else-if="error" class="state-box">
      <p>{{ error }}</p>
      <router-link to="/rooms" class="btn-outline">回到列表</router-link>
    </div>

    <template v-else-if="room">
      <div class="detail-grid">
        <section class="gallery">
          <div class="gallery-main">
            <img
              v-if="images[activeImg]"
              :src="images[activeImg]"
              :alt="`${room.apartmentName || ''} ${room.roomNumber} 室`"
              @error="hideBroken"
            />
            <div v-else class="cover-fallback large"><span>房源图片</span></div>
          </div>
          <div v-if="images.length > 1" class="gallery-thumbs">
            <button
              v-for="(url, index) in images"
              :key="url + index"
              type="button"
              class="thumb"
              :class="{ active: index === activeImg }"
              @click="activeImg = index"
            >
              <img :src="url" alt="" loading="lazy" @error="hideBroken" />
            </button>
          </div>
        </section>

        <section class="info-panel">
          <div class="eyebrow">ROOM #{{ room.id }}</div>
          <div class="info-title-row">
            <h1>{{ room.roomNumber }} 室</h1>
            <span class="badge" :class="room.isRelease === 1 ? 'badge-ok' : 'badge-muted'">
              {{ room.isRelease === 1 ? '已发布' : '未发布' }}
            </span>
          </div>
          <p class="info-apartment">{{ room.apartmentName || '未命名公寓' }}</p>

          <div class="price-block">
            <span class="price">¥{{ formatRent(room.rent) }}</span>
            <span class="price-unit">/ 月</span>
          </div>

          <dl class="meta-list">
            <div>
              <dt>所在地址</dt>
              <dd>{{ address || '—' }}</dd>
            </div>
            <div v-if="room.longitude || room.latitude">
              <dt>坐标</dt>
              <dd>{{ room.longitude || '—' }}, {{ room.latitude || '—' }}</dd>
            </div>
          </dl>

          <div v-if="room.introduction" class="intro">
            <h3>公寓简介</h3>
            <p>{{ room.introduction }}</p>
          </div>
        </section>
      </div>

      <div class="detail-lower">
        <section class="panel">
          <header class="panel-head">
            <h3>房间标签</h3>
            <span class="panel-count">{{ (room.labelInfoList || []).length }} 个</span>
          </header>
          <div v-if="(room.labelInfoList || []).length" class="chip-list">
            <span v-for="label in room.labelInfoList" :key="label.id" class="chip">{{ label.name }}</span>
          </div>
          <p v-else class="muted">暂无标签</p>
        </section>

        <section class="panel">
          <header class="panel-head">
            <h3>房间配套</h3>
            <span class="panel-count">{{ (room.facilityInfoList || []).length }} 项</span>
          </header>
          <div v-if="(room.facilityInfoList || []).length" class="facility-grid">
            <span v-for="item in room.facilityInfoList" :key="item.id" class="facility-chip">
              <span class="facility-dot"></span>{{ item.name }}
            </span>
          </div>
          <p v-else class="muted">暂无配套</p>
        </section>
      </div>

      <footer class="detail-foot">
        数据来自 <code>GET /admin/room/detail?id={{ room.id }}</code> · 6 次查询拼装 · 命中缓存时不再回源
      </footer>
    </template>
  </div>
</template>
