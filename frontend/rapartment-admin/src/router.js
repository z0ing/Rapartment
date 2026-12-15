import { createRouter, createWebHistory } from 'vue-router';
import { getToken } from './api';
import Login from './views/Login.vue';
import RoomList from './views/RoomList.vue';
import RoomDetail from './views/RoomDetail.vue';
import ContractReview from './views/ContractReview.vue';

// 硬上限四页（Plan/开发计划-v3 b9④）：登录 / 房源列表 / 房源详情 / 合同审核
const routes = [
  { path: '/login', name: 'login', component: Login, meta: { public: true } },
  { path: '/', redirect: '/rooms' },
  { path: '/rooms', name: 'rooms', component: RoomList },
  { path: '/rooms/:id', name: 'room-detail', component: RoomDetail },
  { path: '/contracts', name: 'contracts', component: ContractReview },
  { path: '/:pathMatch(.*)*', redirect: '/rooms' }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.beforeEach(to => {
  const token = getToken();
  if (!to.meta.public && !token) {
    return { name: 'login', query: { redirect: to.fullPath } };
  }
  if (to.name === 'login' && token) {
    return { name: 'rooms' };
  }
  return true;
});

export default router;
