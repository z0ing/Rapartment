import { createRouter, createWebHistory } from 'vue-router';
import { getToken } from './api';

const routes = [
    { path: '/login', component: () => import('./views/Login.vue'), meta: { public: true } },
    { path: '/', redirect: '/home' },
    { path: '/home', component: () => import('./views/Home.vue') },
    { path: '/rooms/:id', component: () => import('./views/RoomDetail.vue') },
    { path: '/history', component: () => import('./views/History.vue') },
    { path: '/appointments', component: () => import('./views/Appointments.vue') },
    { path: '/agreements', component: () => import('./views/Agreements.vue') },
    { path: '/agreements/:id', component: () => import('./views/AgreementDetail.vue') }
];

const router = createRouter({
    history: createWebHistory(),
    routes
});

router.beforeEach((to) => {
    if (!to.meta.public && !getToken()) {
        return '/login';
    }
});

export default router;
