import './assets/main.css'
import { createApp } from 'vue'
import AppLayout from './components/AppLayout.vue'
import router from './router'

createApp(AppLayout).use(router).mount('#app')
