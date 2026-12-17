<template>
    <section class="card">
        <div class="toolbar">
            <h2>公寓管理</h2>
            <div class="actions">
                <button @click="load">刷新</button>
                <button class="primary" @click="openCreate">新建公寓</button>
            </div>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>名称</th>
                <th>省 / 市 / 区</th>
                <th>地址</th>
                <th>电话</th>
                <th>房间（总数 / 空闲）</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in records" :key="item.id">
                <td>{{ item.id }}</td>
                <td>{{ item.name }}</td>
                <td>{{ [item.provinceName, item.cityName, item.districtName].filter(Boolean).join(' / ') }}</td>
                <td>{{ item.addressDetail }}</td>
                <td>{{ item.phone }}</td>
                <td>{{ item.totalRoomCount }} / {{ item.freeRoomCount }}</td>
                <td>
                    <span class="pill" :class="{ off: item.isRelease !== 1 }">
                        {{ releaseStatus[item.isRelease] || item.isRelease }}
                    </span>
                </td>
                <td>
                    <button @click="openDetail(item)">详情</button>
                    <button @click="openEdit(item)">编辑</button>
                </td>
            </tr>
            <tr v-if="!loading && records.length === 0">
                <td colspan="8" class="subtle">暂无数据</td>
            </tr>
            </tbody>
        </table>

        <div class="pager">
            <span>共 {{ total }} 条</span>
            <button :disabled="current <= 1" @click="go(-1)">上一页</button>
            <span>第 {{ current }} 页</span>
            <button :disabled="current * size >= total" @click="go(1)">下一页</button>
        </div>

        <div v-if="detail.open" class="modal-mask" @click.self="detail.open = false">
            <div class="modal">
                <h3>{{ detail.data?.name }} · 详情</h3>
                <div class="form-grid">
                    <div class="full subtle">图片 {{ detail.data?.graphVoList?.length || 0 }} 张 / 标签 {{ detail.data?.labelInfoList?.length || 0 }} 个 / 配套 {{ detail.data?.facilityInfoList?.length || 0 }} 项 / 杂费 {{ detail.data?.feeValueVoList?.length || 0 }} 项</div>
                    <div class="full" v-if="detail.data?.graphVoList?.length">
                        <a v-for="graph in detail.data.graphVoList" :key="graph.url" :href="graph.url" target="_blank" rel="noreferrer" style="margin-right: 10px">图片</a>
                    </div>
                    <div class="full">标签：{{ (detail.data?.labelInfoList || []).map((l) => l.name).join('、') || '无' }}</div>
                    <div class="full">配套：{{ (detail.data?.facilityInfoList || []).map((f) => f.name).join('、') || '无' }}</div>
                    <div class="full">杂费：{{ (detail.data?.feeValueVoList || []).map((f) => (f.feeKeyName || '') + ' ' + f.name).join('、') || '无' }}</div>
                </div>
                <div class="modal-actions">
                    <button @click="detail.open = false">关闭</button>
                </div>
            </div>
        </div>

        <div v-if="editor.open" class="modal-mask" @click.self="editor.open = false">
            <div class="modal">
                <h3>{{ form.id ? '编辑公寓' : '新建公寓' }}</h3>
                <form class="form-grid" @submit.prevent="save">
                    <label class="field">名称<input v-model="form.name" required></label>
                    <label class="field">电话<input v-model="form.phone"></label>
                    <label class="field">省 ID<input v-model.number="form.provinceId" type="number"></label>
                    <label class="field">省名称<input v-model="form.provinceName"></label>
                    <label class="field">市 ID<input v-model.number="form.cityId" type="number"></label>
                    <label class="field">市名称<input v-model="form.cityName"></label>
                    <label class="field">区 ID<input v-model.number="form.districtId" type="number"></label>
                    <label class="field">区名称<input v-model="form.districtName"></label>
                    <label class="field">地址<input v-model="form.addressDetail"></label>
                    <label class="field">经度<input v-model="form.latitude"></label>
                    <label class="field">纬度<input v-model="form.longitude"></label>
                    <label class="field">状态
                        <select v-model.number="form.isRelease">
                            <option :value="1">已发布</option>
                            <option :value="0">未发布</option>
                        </select>
                    </label>
                    <label class="field full">介绍<textarea v-model="form.introduction"></textarea></label>
                    <label class="field full">图片名<input v-model="form.graphName"></label>
                    <label class="field full">图片 URL<input v-model="form.graphUrl"></label>
                    <label class="field">配套 ID（逗号分隔）<input v-model="form.facilityIdsText"></label>
                    <label class="field">标签 ID（逗号分隔）<input v-model="form.labelIdsText"></label>
                    <label class="field full">杂费 ID（逗号分隔）<input v-model="form.feeValueIdsText"></label>

                    <p class="message error full" v-if="editor.error">{{ editor.error }}</p>
                    <div class="modal-actions full">
                        <button type="button" @click="editor.open = false">取消</button>
                        <button class="primary" :disabled="editor.saving">{{ editor.saving ? '保存中…' : '保存' }}</button>
                    </div>
                </form>
            </div>
        </div>
    </section>
</template>

<script setup>
import { onMounted, reactive } from 'vue';
import { get, postJson } from '../api';
import { releaseStatus, csvToIds } from '../dict';
import { usePage } from '../usePage';

const { current, size, total, records, loading, error, load, go } = usePage(({ current, size }) =>
    get(`/admin/apartment/pageItem?current=${current}&size=${size}`)
);

const detail = reactive({ open: false, data: null });
const editor = reactive({ open: false, saving: false, error: '' });
const form = reactive({
    id: null, name: '', phone: '', provinceId: null, provinceName: '', cityId: null, cityName: '',
    districtId: null, districtName: '', addressDetail: '', latitude: '', longitude: '', isRelease: 1,
    introduction: '', graphName: '', graphUrl: '', facilityIdsText: '', labelIdsText: '', feeValueIdsText: ''
});

function resetForm() {
    Object.assign(form, {
        id: null, name: '', phone: '', provinceId: null, provinceName: '', cityId: null, cityName: '',
        districtId: null, districtName: '', addressDetail: '', latitude: '', longitude: '', isRelease: 1,
        introduction: '', graphName: '', graphUrl: '', facilityIdsText: '', labelIdsText: '', feeValueIdsText: ''
    });
}

async function openDetail(item) {
    detail.data = await get(`/admin/apartment/getDetailById?id=${item.id}`);
    detail.open = true;
}

function openCreate() {
    resetForm();
    editor.error = '';
    editor.open = true;
}

async function openEdit(item) {
    resetForm();
    const data = await get(`/admin/apartment/getDetailById?id=${item.id}`);
    Object.assign(form, {
        id: data.id, name: data.name || '', phone: data.phone || '', provinceId: data.provinceId,
        provinceName: data.provinceName || '', cityId: data.cityId, cityName: data.cityName || '',
        districtId: data.districtId, districtName: data.districtName || '', addressDetail: data.addressDetail || '',
        latitude: data.latitude || '', longitude: data.longitude || '', isRelease: data.isRelease,
        introduction: data.introduction || '',
        graphName: data.graphVoList?.[0]?.name || '', graphUrl: data.graphVoList?.[0]?.url || '',
        facilityIdsText: (data.facilityInfoList || []).map((f) => f.id).join(','),
        labelIdsText: (data.labelInfoList || []).map((l) => l.id).join(','),
        feeValueIdsText: (data.feeValueVoList || []).map((f) => f.id).join(',')
    });
    editor.error = '';
    editor.open = true;
}

async function save() {
    editor.saving = true;
    editor.error = '';
    try {
        await postJson('/admin/apartment/saveOrUpdate', {
            id: form.id,
            name: form.name,
            phone: form.phone,
            provinceId: form.provinceId,
            provinceName: form.provinceName,
            cityId: form.cityId,
            cityName: form.cityName,
            districtId: form.districtId,
            districtName: form.districtName,
            addressDetail: form.addressDetail,
            latitude: form.latitude,
            longitude: form.longitude,
            isRelease: form.isRelease,
            introduction: form.introduction,
            graphVoList: form.graphUrl ? [{ name: form.graphName || '图片', url: form.graphUrl }] : [],
            facilityInfoIds: csvToIds(form.facilityIdsText),
            labelIds: csvToIds(form.labelIdsText),
            feeValueIds: csvToIds(form.feeValueIdsText)
        });
        editor.open = false;
        await load();
    } catch (e) {
        editor.error = e.message;
    } finally {
        editor.saving = false;
    }
}

onMounted(load);
</script>
