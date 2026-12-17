<template>
    <div class="login-page">
        <div class="login-brand">丛寓</div>
        <p class="muted">手机号验证码登录，未注册会自动创建账号</p>

        <label class="field">手机号
            <input v-model.trim="phone" type="tel" maxlength="11" placeholder="请输入 11 位手机号"/>
        </label>
        <label class="field">验证码
            <div class="code-row">
                <input v-model.trim="code" type="text" maxlength="6" placeholder="6 位验证码"/>
                <button class="btn ghost" :disabled="countdown > 0" @click="sendCode">
                    {{ countdown > 0 ? countdown + 's' : '获取验证码' }}
                </button>
            </div>
        </label>

        <p class="message" :class="error ? 'error' : ''">{{ error || '开发环境验证码打印在 web-app 日志里' }}</p>
        <button class="btn primary block" :disabled="loading" @click="login">{{ loading ? '登录中...' : '登录' }}</button>
    </div>
</template>

<script setup>
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { get, postJson, setToken } from '../api';

const router = useRouter();
const phone = ref('13900000009');
const code = ref('');
const countdown = ref(0);
const loading = ref(false);
const error = ref('');

async function sendCode() {
    error.value = '';
    try {
        await get('/app/login/getCode?phone=' + encodeURIComponent(phone.value));
        countdown.value = 60;
        const timer = setInterval(() => {
            countdown.value -= 1;
            if (countdown.value <= 0) clearInterval(timer);
        }, 1000);
    } catch (e) {
        error.value = e.message;
    }
}

async function login() {
    error.value = '';
    loading.value = true;
    try {
        const token = await postJson('/app/login', { phone: phone.value, code: code.value });
        setToken(token);
        router.replace('/home');
    } catch (e) {
        error.value = e.message;
    } finally {
        loading.value = false;
    }
}
</script>
