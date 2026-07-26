import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'

import 'element-plus/theme-chalk/dark/css-vars.css'
import 'element-plus/dist/index.css'
import './assets/styles/main.css'
import './assets/styles/cockpit.css'
import './assets/styles/admin-light.css'

const app = createApp(App)

app.use(createPinia())
app.use(router)

app.mount('#app')
