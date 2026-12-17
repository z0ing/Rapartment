<template>
    <section class="card">
        <div class="toolbar">
            <h2>岗位管理</h2>
            <div class="actions">
                <button @click="load">刷新</button>
                <button class="primary" @click="openCreate">新建岗位</button>
            </div>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>编码</th>
                <th>名称</th>
                <th>描述</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in records" :key="item.id">
                <td>{{ item.id }}</td>
                <td>{{ item.code }}</td>
                <td>{{ item.name }}</td>
                <td>{{ item.description }}</td>
                <td><span class="pill" :class="{ off: item.status !== 1 }">{{ baseStatus[item.status] }}</span></td>
                <td>
                    <button @click="openEdit(item)">编辑</button>
                    <button @click="toggle(item)">{{ item.status === 1 ? '停用' : '启用' }}</button>
                    <button class="danger" @click="remove(item)">删除</button>
                </td>
            </tr>
            <tr v-if="!loading && records.length === 0">
                <td colspan="6" class="subtle">暂无数据</td>
            </tr>
            </tbody>
        </table>

        <div v-if="editor.open" class="modal-mask" @click.self="editor.open = false">
            <div class="modal">
                <h3>{{ form.id ? '编辑岗位' : '新建岗位' }}</h3>
                <form class="form-grid" @submit.prevent="save">
                    <label class="field">编码<input v-model="form.code" required></label>
                    <label class="field">名称<input v-model="form.name" required></label>
                    <label class="field full">描述<input v-model="form.description"></label>
                    <label class="field">状态
                        <select v-model.number="form.status">
                            <option :value="1">正常</option>
                            <option :value="0">停用</option>
                        </select>
                    </label>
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
import { del, get, post, postJson } from '../api';
import { baseStatus } from '../dict';

const records = ref([]);
const loading = ref(false);
const error = ref('');
const editor = reactive({ open: false, saving: false, error: '' });
const form = reactive({ id: null, code: '', name: '', description: '', status: 1 });

async function load() {
    loading.value = true;
    error.value = '';
    try {
        records.value = await get('/admin/system/post/list');
    } catch (e) {
        error.value = e.message;
    } finally {
        loading.value = false;
    }
}

function openCreate() {
    Object.assign(form, { id: null, code: '', name: '', description: '', status: 1 });
    editor.error = '';
    editor.open = true;
}

function openEdit(item) {
    Object.assign(form, item);
    editor.error = '';
    editor.open = true;
}

async function save() {
    editor.saving = true;
    editor.error = '';
    try {
        await postJson('/admin/system/post/saveOrUpdate', { ...form });
        editor.open = false;
        await load();
    } catch (e) {
        editor.error = e.message;
    } finally {
        editor.saving = false;
    }
}

async function toggle(item) {
    try {
        await post(`/admin/system/post/updateStatusByPostId?id=${item.id}&status=${item.status === 1 ? 0 : 1}`);
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

async function remove(item) {
    if (!confirm(`删除岗位 ${item.name}？`)) {
        return;
    }
    try {
        await del(`/admin/system/post/deleteById?id=${item.id}`);
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

onMounted(load);
</script>
