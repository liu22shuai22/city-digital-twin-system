import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'amfe-flexible'
import App from './App.vue'
import router from './router'

// Pinia Store
const pinia = createPinia()

// Import Vant
import Vant from 'vant'
import 'vant/lib/index.css'

// Import Leaflet CSS
import 'leaflet/dist/leaflet.css'

// Fix Leaflet Default Icon Path Issue
import L from 'leaflet'
import iconRetinaUrl from 'leaflet/dist/images/marker-icon-2x.png'
import iconUrl from 'leaflet/dist/images/marker-icon.png'
import shadowUrl from 'leaflet/dist/images/marker-shadow.png'

delete (L.Icon.Default.prototype as any)._getIconUrl
L.Icon.Default.mergeOptions({
  iconRetinaUrl,
  iconUrl,
  shadowUrl,
})

import './style.css'

const app = createApp(App)
app.use(pinia)
app.use(router)
app.use(Vant)
app.mount('#app')
