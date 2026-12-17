<template>
    <div class="login-page">
        <div class="login-card">
            <h1>丛寓 · 后台管理</h1>
            <p class="subtitle">Vite + Vue3 + /admin 代理联调</p>
            <form @submit.prevent="submit">
                <label class="field">用户名
                    <input v-model="form.username" autocomplete="username">
                </label>
                <label class="field">密码
                    <input v-model="form.password" type="password" autocomplete="current-password">
                </label>
                <label class="field">验证码
                    <span class="captcha-row">
                        <input v-model="form.captchaCode" autocomplete="off" placeholder="输入图中字符">
                        <img :src="captchaImage" alt="点击刷新" title="点击刷新" @click="loadCaptcha">
                    </span>
                </label>
                <p class="message" :class="{ error: !!error }">{{ error || message }}</p>
                <button class="primary" style="width: 100%" :disabled="submitting">
                    {{ submitting ? '登录中…' : '登录' }}
                </button>
            </form>
        </div>
    </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { get, postJson, setToken } from '../api';

const router = useRouter();
const form = reactive({ username: 'admin', password: '123456', captchaCode: '' });
const captchaKey = ref('');
const captchaImage = ref('');
const error = ref('');
const message = ref('');
const submitting = ref(false);

async function loadCaptcha() {
    try {
        const body = await get('/admin/login/captcha');
        captchaKey.value = body.data.key;
        captchaImage.value = body.data.image;
        form.captchaCode = '';
    } catch (e) {
        error.value = e.message;
    }
}

async function submit() {
    submitting.value = true;
    error.value = '';
    message.value = '';
    try {
        const body = await postJson('/admin/login', { ...form, captchaKey: captchaKey.value });
        setToken(body.data);
        router.push('/apartments');
    } catch (e) {
        error.value = e.message;
        await loadCaptcha();
    } finally {
        submitting.value = false;
    }
}

onMounted(loadCaptcha);
</script>
