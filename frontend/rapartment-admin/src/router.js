import { createRouter, createWebHistory } from 'vue-router';
import { getToken } from './api';

const routes = [
    { path: '/login', component: () => import('./views/Login.vue'), meta: { public: true } },
    { path: '/', redirect: '/apartments' },
    { path: '/apartments', component: () => import('./views/Apartments.vue') },
    { path: '/rooms', component: () => import('./views/Rooms.vue') },
    { path: '/appointments', component: () => import('./views/Appointments.vue') },
    { path: '/leases', component: () => import('./views/Leases.vue') },
    { path: '/users', component: () => import('./views/Users.vue') },
    { path: '/posts', component: () => import('./views/Posts.vue') },
    { path: '/system-users', component: () => import('./views/SystemUsers.vue') }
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
