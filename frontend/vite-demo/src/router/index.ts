import { createRouter, createWebHistory } from 'vue-router'
import MainView from '../views/MainView.vue'

const router = createRouter({
    history: createWebHistory(), // ⭐ history 모드
    routes: [
        {
            path: '/',
            name: 'main',
            component: MainView
        }
    ]
})

export default router