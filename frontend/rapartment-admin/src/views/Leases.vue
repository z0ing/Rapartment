<template>
    <section class="card">
        <div class="toolbar">
            <h2>租约管理</h2>
            <div class="actions">
                <button @click="load">刷新</button>
                <button class="primary" @click="openCreate">发起签约</button>
            </div>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>承租人</th>
                <th>公寓 / 房间</th>
                <th>租期</th>
                <th>租金</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in records" :key="item.id">
                <td>{{ item.id }}</td>
                <td>{{ item.name }}<br><span class="subtle">{{ item.phone }}</span></td>
                <td>{{ item.apartmentInfo?.name }} / {{ item.roomInfo?.roomNumber }}</td>
                <td>{{ item.leaseStartDate }} ~ {{ item.leaseEndDate }}</td>
                <td>{{ item.rent }}</td>
                <td><span class="pill" :class="{ off: [3, 4, 6].includes(item.status) }">{{ leaseStatus[item.status] }}</span></td>
                <td>
                    <button @click="openDetail(item)">详情</button>
                    <button :disabled="item.status !== 1" @click="transfer(item, 2)">签约</button>
                    <button :disabled="item.status !== 2" @click="transfer(item, 5)">退租申请</button>
                    <button :disabled="item.status !== 5" @click="transfer(item, 6)">确认退租</button>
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

        <div v-if="detail.open" class="modal-mask" @click.self="detail.open = false">
            <div class="modal">
                <h3>租约 #{{ detail.data?.id }} · 详情</h3>
                <div class="form-grid">
                    <div class="field">承租人 {{ detail.data?.name }}</div>
                    <div class="field">手机号 {{ detail.data?.phone }}</div>
                    <div class="field">公寓 {{ detail.data?.apartmentInfo?.name }}</div>
                    <div class="field">房间 {{ detail.data?.roomInfo?.roomNumber }}</div>
                    <div class="field">支付方式 {{ detail.data?.paymentType?.name }}</div>
                    <div class="field">租期 {{ detail.data?.leaseTerm?.monthCount }} {{ detail.data?.leaseTerm?.unit }}</div>
                    <div class="field">租金 {{ detail.data?.rent }}</div>
                    <div class="field">押金 {{ detail.data?.deposit }}</div>
                    <div class="field">状态 {{ leaseStatus[detail.data?.status] }}</div>
                    <div class="field">来源 {{ detail.data?.sourceType === 1 ? '新签' : '续约' }}</div>
                    <div class="full">备注：{{ detail.data?.additionalInfo || '无' }}</div>
                </div>
                <div class="modal-actions">
                    <button @click="detail.open = false">关闭</button>
                </div>
            </div>
        </div>

        <div v-if="editor.open" class="modal-mask" @click.self="editor.open = false">
            <div class="modal">
                <h3>发起签约</h3>
                <form class="form-grid" @submit.prevent="save">
                    <label class="field">承租人姓名<input v-model="form.name" required></label>
                    <label class="field">手机号<input v-model="form.phone" required></label>
                    <label class="field full">身份证号<input v-model="form.identificationNumber"></label>
                    <label class="field">公寓 ID<input v-model.number="form.apartmentId" type="number" required></label>
                    <label class="field">房间 ID<input v-model.number="form.roomId" type="number" required></label>
                    <label class="field">开始日期<input v-model="form.leaseStartDate" type="date" required></label>
                    <label class="field">结束日期<input v-model="form.leaseEndDate" type="date" required></label>
                    <label class="field">租期 ID<input v-model.number="form.leaseTermId" type="number" required></label>
                    <label class="field">支付方式 ID<input v-model.number="form.paymentTypeId" type="number" required></label>
                    <label class="field">月租<input v-model.number="form.rent" type="number" step="0.01" required></label>
                    <label class="field">押金<input v-model.number="form.deposit" type="number" step="0.01"></label>
                    <label class="field full">备注<input v-model="form.additionalInfo"></label>

                    <p class="message error full" v-if="editor.error">{{ editor.error }}</p>
                    <div class="modal-actions full">
                        <button type="button" @click="editor.open = false">取消</button>
                        <button class="primary" :disabled="editor.saving">{{ editor.saving ? '提交中…' : '提交' }}</button>
                    </div>
                </form>
            </div>
        </div>
    </section>
</template>

<script setup>
import { onMounted, reactive } from 'vue';
import { get, post, postJson } from '../api';
import { leaseStatus } from '../dict';
import { usePage } from '../usePage';

const { current, size, total, records, loading, error, load, go } = usePage(({ current, size }) =>
    get(`/admin/agreement/page?current=${current}&size=${size}`)
);

const detail = reactive({ open: false, data: null });
const editor = reactive({ open: false, saving: false, error: '' });
const form = reactive({
    name: '', phone: '', identificationNumber: '', apartmentId: null, roomId: null,
    leaseStartDate: '', leaseEndDate: '', leaseTermId: null, paymentTypeId: null,
    rent: null, deposit: null, additionalInfo: ''
});

async function openDetail(item) {
    detail.data = await get(`/admin/agreement/detail?id=${item.id}`);
    detail.open = true;
}

function openCreate() {
    Object.assign(form, {
        name: '', phone: '', identificationNumber: '', apartmentId: null, roomId: null,
        leaseStartDate: '', leaseEndDate: '', leaseTermId: null, paymentTypeId: null,
        rent: null, deposit: null, additionalInfo: ''
    });
    editor.error = '';
    editor.open = true;
}

async function transfer(item, status) {
    try {
        await post(`/admin/agreement/status?id=${item.id}&status=${status}`);
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

async function save() {
    editor.saving = true;
    editor.error = '';
    try {
        await postJson('/admin/agreement/save', { ...form });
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
