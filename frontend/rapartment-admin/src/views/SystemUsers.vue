<template>
    <section class="card">
        <div class="toolbar">
            <h2>后台用户</h2>
            <div class="actions">
                <input v-model="name" placeholder="姓名过滤" style="padding: 7px 9px; border: 1px solid var(--line); border-radius: 8px; font-size: 13px; width: 140px">
                <button @click="load">查询</button>
                <button class="primary" @click="openCreate">新建用户</button>
            </div>
        </div>

        <p class="message error" v-if="error">{{ error }}</p>
        <table>
            <thead>
            <tr>
                <th>ID</th>
                <th>用户名</th>
                <th>姓名</th>
                <th>手机号</th>
                <th>岗位</th>
                <th>状态</th>
                <th>操作</th>
            </tr>
            </thead>
            <tbody>
            <tr v-for="item in records" :key="item.id">
                <td>{{ item.id }}</td>
                <td>{{ item.username }}</td>
                <td>{{ item.name }}</td>
                <td>{{ item.phone }}</td>
                <td>{{ item.postName }}</td>
                <td><span class="pill" :class="{ off: item.status !== 1 }">{{ baseStatus[item.status] }}</span></td>
                <td>
                    <button @click="openEdit(item)">编辑</button>
                    <button @click="toggle(item)">{{ item.status === 1 ? '禁用' : '启用' }}</button>
                    <button class="danger" @click="remove(item)">删除</button>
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

        <div v-if="editor.open" class="modal-mask" @click.self="editor.open = false">
            <div class="modal">
                <h3>{{ form.id ? '编辑后台用户' : '新建后台用户' }}</h3>
                <form class="form-grid" @submit.prevent="save">
                    <label class="field">用户名<input v-model="form.username" required></label>
                    <label class="field">密码（编辑留空不改）<input v-model="form.password" type="password" autocomplete="new-password"></label>
                    <label class="field">姓名<input v-model="form.name"></label>
                    <label class="field">手机号<input v-model="form.phone"></label>
                    <label class="field">岗位
                        <select v-model.number="form.postId">
                            <option :value="null">未分配</option>
                            <option v-for="post in posts" :key="post.id" :value="post.id">{{ post.name }}</option>
                        </select>
                    </label>
                    <label class="field">状态
                        <select v-model.number="form.status">
                            <option :value="1">正常</option>
                            <option :value="0">禁用</option>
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
import { usePage } from '../usePage';

const name = ref('');
const posts = ref([]);
const { current, size, total, records, loading, error, load, go } = usePage(({ current, size }) => {
    const filter = name.value ? `&name=${encodeURIComponent(name.value)}` : '';
    return get(`/admin/system/user/page?current=${current}&size=${size}${filter}`);
});

const editor = reactive({ open: false, saving: false, error: '' });
const form = reactive({ id: null, username: '', password: '', name: '', phone: '', postId: null, status: 1 });

async function loadPosts() {
    posts.value = await get('/admin/system/post/list');
}

function openCreate() {
    Object.assign(form, { id: null, username: '', password: '', name: '', phone: '', postId: null, status: 1 });
    editor.error = '';
    editor.open = true;
}

function openEdit(item) {
    Object.assign(form, { id: item.id, username: item.username, password: '', name: item.name || '', phone: item.phone || '', postId: item.postId ?? null, status: item.status });
    editor.error = '';
    editor.open = true;
}

async function save() {
    editor.saving = true;
    editor.error = '';
    try {
        const payload = { ...form };
        if (!payload.password) {
            delete payload.password;
        }
        await postJson('/admin/system/user/saveOrUpdate', payload);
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
        await post(`/admin/system/user/updateStatusByUserId?id=${item.id}&status=${item.status === 1 ? 0 : 1}`);
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

async function remove(item) {
    if (!confirm(`删除用户 ${item.username}？`)) {
        return;
    }
    try {
        await del(`/admin/system/user/deleteById?id=${item.id}`);
        await load();
    } catch (e) {
        error.value = e.message;
    }
}

onMounted(async () => {
    await Promise.all([load(), loadPosts()]);
});
</script>
