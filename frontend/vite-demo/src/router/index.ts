import { createRouter, createWebHistory } from 'vue-router'
import MainView from '../views/MainView.vue'
import LoginView from '../views/LoginView.vue'

const router = createRouter({
    history: createWebHistory(), // ⭐ history 모드
    routes: [
        {
            path: '/',
            name: 'main',
            component: MainView
        },
        {
            path: '/login',
            name: 'login',
            component: LoginView
        }
    ]
})

export default router