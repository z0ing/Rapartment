<template>
    <section class="card">
        <div class="toolbar">
            <h2>房间管理</h2>
            <div class="actions">
                <input v-model="apartmentId" placeholder="公寓 ID 过滤" style="padding: 7px 9px; border: 1px solid var(--line); border-radius: 8px; font-size: 13px; width: 140px">
                <button @click="load">查询</button>
                <button class="primary" @click="openCreate">新建房间</button>
            </div>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>房间号</th>
                <th>公寓</th>
                <th>租金</th>
                <th>租约结束</th>
                <th>入住</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in records" :key="item.id">
                <td>{{ item.id }}</td>
                <td>{{ item.roomNumber }}</td>
                <td>{{ item.apartmentInfo?.name }}</td>
                <td>{{ item.rent }}</td>
                <td>{{ item.leaseEndDate || '—' }}</td>
                <td>{{ item.isCheckIn ? '在租' : '空闲' }}</td>
                <td>
                    <span class="pill" :class="{ off: item.isRelease !== 1 }">{{ releaseStatus[item.isRelease] }}</span>
                </td>
                <td>
                    <button @click="openDetail(item)">详情</button>
                    <button @click="toggleRelease(item)">{{ item.isRelease === 1 ? '下架' : '上架' }}</button>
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
                <h3>房间 {{ detail.data?.roomNumber }} · 详情</h3>
                <div class="form-grid">
                    <div class="field">租金 {{ detail.data?.rent }}</div>
                    <div class="field">状态 {{ releaseStatus[detail.data?.isRelease] }}</div>
                    <div class="full">公寓：{{ detail.data?.apartmentName }}</div>
                    <div class="full">地址：{{ [detail.data?.provinceName, detail.data?.cityName, detail.data?.districtName, detail.data?.addressDetail].filter(Boolean).join(' ') }}</div>
                    <div class="full">标签：{{ (detail.data?.labelInfoList || []).map((l) => l.name).join('、') || '无' }}</div>
                    <div class="full">配套：{{ (detail.data?.facilityInfoList || []).map((f) => f.name).join('、') || '无' }}</div>
                    <div class="full">图片：{{ (detail.data?.graphInfoList || []).length }} 张</div>
                </div>
                <div class="modal-actions">
                    <button @click="detail.open = false">关闭</button>
                </div>
            </div>
        </div>

        <div v-if="editor.open" class="modal-mask" @click.self="editor.open = false">
            <div class="modal">
                <h3>新建房间</h3>
                <form class="form-grid" @submit.prevent="save">
                    <label class="field">房间号<input v-model="form.roomNumber" required></label>
                    <label class="field">租金<input v-model.number="form.rent" type="number" step="0.01" required></label>
                    <label class="field">公寓 ID<input v-model.number="form.apartmentId" type="number" required></label>
                    <label class="field">状态
                        <select v-model.number="form.isRelease">
                            <option :value="1">已发布</option>
                            <option :value="0">未发布</option>
                        </select>
                    </label>
                    <label class="field full">图片 URL<input v-model="form.graphUrl"></label>
                    <label class="field">属性值 ID（逗号分隔）<input v-model="form.attrValueIdsText"></label>
                    <label class="field">配套 ID（逗号分隔）<input v-model="form.facilityInfoIdsText"></label>
                    <label class="field">标签 ID（逗号分隔）<input v-model="form.labelInfoIdsText"></label>
                    <label class="field">支付方式 ID（逗号分隔）<input v-model="form.paymentTypeIdsText"></label>
                    <label class="field full">租期 ID（逗号分隔）<input v-model="form.leaseTermIdsText"></label>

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
import { onMounted, reactive, ref } from 'vue';
import { get, post, postJson } from '../api';
import { csvToIds, releaseStatus } from '../dict';
import { usePage } from '../usePage';

const apartmentId = ref('');
const { current, size, total, records, loading, error, load, go } = usePage(({ current, size }) => {
    const filter = apartmentId.value ? `&apartmentId=${apartmentId.value}` : '';
    return get(`/admin/room/pageItem?current=${current}&size=${size}${filter}`);
});

const detail = reactive({ open: false, data: null });
const editor = reactive({ open: false, saving: false, error: '' });
const form = reactive({
    roomNumber: '', rent: null, apartmentId: null, isRelease: 1, graphUrl: '',
    attrValueIdsText: '', facilityInfoIdsText: '', labelInfoIdsText: '', paymentTypeIdsText: '', leaseTermIdsText: ''
});

async function openDetail(item) {
    detail.data = await get(`/admin/room/detail?id=${item.id}`);
    detail.open = true;
}

function openCreate() {
    Object.assign(form, {
        roomNumber: '', rent: null, apartmentId: apartmentId.value ? Number(apartmentId.value) : null,
        isRelease: 1, graphUrl: '',
        attrValueIdsText: '', facilityInfoIdsText: '', labelInfoIdsText: '', paymentTypeIdsText: '', leaseTermIdsText: ''
    });
    editor.error = '';
    editor.open = true;
}

async function toggleRelease(item) {
    try {
        await post(`/admin/room/release?id=${item.id}&releaseStatus=${item.isRelease === 1 ? 0 : 1}`);
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

async function save() {
    editor.saving = true;
    editor.error = '';
    try {
        await postJson('/admin/room/saveOrUpdate', {
            roomNumber: form.roomNumber,
            rent: form.rent,
            apartmentId: form.apartmentId,
            isRelease: form.isRelease,
            graphVoList: form.graphUrl ? [{ name: '房间图', url: form.graphUrl }] : [],
            attrValueIds: csvToIds(form.attrValueIdsText),
            facilityInfoIds: csvToIds(form.facilityInfoIdsText),
            labelInfoIds: csvToIds(form.labelInfoIdsText),
            paymentTypeIds: csvToIds(form.paymentTypeIdsText),
            leaseTermIds: csvToIds(form.leaseTermIdsText)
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
