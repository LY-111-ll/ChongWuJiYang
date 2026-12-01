import { createApp } from 'vue'
import './style.css'
import './pages.css'
import App from './App.vue'
import { installRouter } from './router'

installRouter()
createApp(App).mount('#app')
