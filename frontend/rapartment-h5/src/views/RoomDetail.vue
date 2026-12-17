<template>
    <div>
        <button class="back" @click="$router.back()">← 返回</button>
        <p class="message error" v-if="error">{{ error }}</p>
        <div v-if="!detail && loading" class="empty">加载中...</div>

        <template v-if="detail">
            <div class="images-row">
                <div v-for="graph in detail.graphVoList" :key="graph.url" class="cover">
                    <img :src="graph.url" alt="" @error="$event.target.style.display = 'none'"/>
                </div>
                <div v-if="!detail.graphVoList?.length" class="cover">暂无图片</div>
            </div>

            <div class="card">
                <div class="detail-head">
                    <div>
                        <div class="room-title">{{ detail.apartmentItemVo?.name }} · {{ detail.roomNumber }}</div>
                        <div class="muted" style="font-size:12px">
                            {{ detail.apartmentItemVo?.provinceName }}{{ detail.apartmentItemVo?.cityName }}{{ detail.apartmentItemVo?.districtName }}
                            {{ detail.apartmentItemVo?.addressDetail }}
                        </div>
                        <div class="pills" style="margin-top:6px">
                            <span v-for="label in detail.labelInfoList" :key="label.id" class="pill">{{ label.name }}</span>
                        </div>
                    </div>
                    <div class="room-price">¥{{ money(detail.rent) }}</div>
                </div>
                <p class="muted" style="font-size:12px;margin-bottom:0">{{ detail.apartmentItemVo?.introduction }}</p>
            </div>

            <div class="card">
                <div class="section-title">房间属性</div>
                <div class="kv">
                    <template v-for="attr in detail.attrValueVoList" :key="attr.id">
                        <span class="k">{{ attr.attrKeyName }}</span>
                        <span>{{ attr.name }}</span>
                    </template>
                </div>
            </div>

            <div class="card">
                <div class="section-title">配套</div>
                <div class="pills">
                    <span v-for="facility in detail.facilityInfoList" :key="facility.id" class="pill">{{ facility.name }}</span>
                    <span v-if="!detail.facilityInfoList?.length" class="muted">暂无</span>
                </div>
                <div class="section-title">支付方式</div>
                <div class="pills">
                    <span v-for="pay in detail.paymentTypeList" :key="pay.id" class="pill">{{ pay.name }}</span>
                </div>
                <div class="section-title">可租租期</div>
                <div class="pills">
                    <span v-for="term in detail.leaseTermList" :key="term.id" class="pill">{{ term.monthCount }}{{ term.unit }}</span>
                </div>
            </div>

            <div class="card">
                <div class="section-title">杂费</div>
                <div class="kv">
                    <template v-for="fee in detail.feeValueVoList" :key="fee.id">
                        <span class="k">{{ fee.feeKeyName }}</span>
                        <span>{{ fee.name }} {{ fee.unit }}</span>
                    </template>
                </div>
            </div>

            <button class="btn primary block" @click="showForm = !showForm">
                {{ showForm ? '收起预约' : '预约看房' }}
            </button>

            <div v-if="showForm" class="card" style="margin-top:12px">
                <div class="section-title">预约看房</div>
                <label class="field">看房时间
                    <input v-model="form.appointmentTime" type="datetime-local"/>
                </label>
                <label class="field">联系人
                    <input v-model.trim="form.name" placeholder="怎么称呼您"/>
                </label>
                <label class="field">联系电话
                    <input v-model.trim="form.phone" type="tel" maxlength="11"/>
                </label>
                <p class="message" :class="messageType">{{ message }}</p>
                <button class="btn primary block" :disabled="submitting" @click="submitAppointment">
                    {{ submitting ? '提交中...' : '提交预约' }}
                </button>
            </div>
        </template>
    </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';
import { get, postJson } from '../api';

const route = useRoute();
const detail = ref(null);
const loading = ref(false);
const error = ref('');
const showForm = ref(false);
const submitting = ref(false);
const message = ref('');
const messageType = ref('');

const form = reactive({ appointmentTime: '', name: '', phone: '' });

const money = (value) => Number(value || 0).toFixed(0);

async function load() {
    loading.value = true;
    error.value = '';
    try {
        detail.value = await get('/app/room/getDetailById?id=' + route.params.id);
    } catch (e) {
        error.value = e.message;
    } finally {
        loading.value = false;
    }
}

async function submitAppointment() {
    message.value = '';
    messageType.value = '';
    if (!form.appointmentTime) {
        message.value = '请选择看房时间';
        messageType.value = 'error';
        return;
    }
    submitting.value = true;
    try {
        await postJson('/app/appointment/saveOrUpdate', {
            apartmentId: detail.value.apartmentId,
            appointmentTime: form.appointmentTime,
            name: form.name,
            phone: form.phone
        });
        message.value = '预约已提交，可在「预约」页查看';
        messageType.value = 'ok';
    } catch (e) {
        message.value = e.message;
        messageType.value = 'error';
    } finally {
        submitting.value = false;
    }
}

onMounted(load);
</script>
