import { defineConfig, loadEnv } from 'vite'
import vue from '@vitejs/plugin-vue'
import { resolve } from 'path'
import pxtorem from 'postcss-pxtorem'
import { VitePWA } from 'vite-plugin-pwa'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), 'VITE_')
  
  return {
    plugins: [
      vue(),
      VitePWA({
        registerType: 'autoUpdate',
        workbox: {
          runtimeCaching: [
            {
              urlPattern: /^https:\/\/tile\.openstreetmap\.org\/.*/i,
              handler: 'CacheFirst',
              options: {
                cacheName: 'osm-tiles',
                expiration: {
                  maxEntries: 500,
                  maxAgeSeconds: 60 * 60 * 24 * 30,
                },
                cacheableResponse: {
                  statuses: [0, 200],
                },
              },
            },
            {
              urlPattern: /\.(?:png|jpg|jpeg|svg|gif|webp)$/,
              handler: 'StaleWhileRevalidate',
              options: {
                cacheName: 'static-assets',
              },
            }
          ],
        },
        manifest: {
          name: env.VITE_APP_TITLE || '城市数字孪生平台',
          short_name: '数字孪生',
          description: '城市数字孪生公众参与平台',
          theme_color: '#1989fa',
          icons: [
            {
              src: 'favicon.svg',
              sizes: 'any',
              type: 'image/svg+xml',
              purpose: 'any maskable'
            }
          ]
        }
      })
    ],
    resolve: {
      alias: {
        '@': resolve(__dirname, 'src'),
      },
    },
    css: {
      postcss: {
        plugins: [
          pxtorem({
            rootValue: 37.5,
            propList: ['*'],
            selectorBlackList: ['.norem']
          })
        ]
      }
    },
    server: {
      host: '0.0.0.0',
      port: 3000,
      headers: {
        'Cache-Control': 'no-store',
      },
      proxy: {
        '/api': {
          target: env.VITE_API_BASE_URL || 'http://localhost:8080',
          changeOrigin: true,
          configure: (proxy) => {
            proxy.on('error', (err, _req, res) => {
              console.warn('[vite proxy /api]', err.message)
              const socket = res as import('http').ServerResponse | undefined
              if (socket && !socket.writableEnded && typeof socket.writeHead === 'function') {
                socket.writeHead(503, { 'Content-Type': 'application/json; charset=utf-8' })
                socket.end(
                  JSON.stringify({
                    status: 503,
                    error: 'Service Unavailable',
                    message: '后端服务未启动或无法连接，请确认 Spring Boot 已在 8080 端口运行',
                  })
                )
              }
            })
          },
        },
        '/uploads': {
          target: env.VITE_API_BASE_URL || 'http://localhost:8080',
          changeOrigin: true,
          configure: (proxy) => {
            proxy.on('error', (err, _req, res) => {
              console.warn('[vite proxy /uploads]', err.message)
              const socket = res as import('http').ServerResponse | undefined
              if (socket && !socket.writableEnded && typeof socket.writeHead === 'function') {
                socket.writeHead(503, { 'Content-Type': 'application/json; charset=utf-8' })
                socket.end(
                  JSON.stringify({
                    status: 503,
                    message: '后端服务未启动，静态资源暂不可用',
                  })
                )
              }
            })
          },
        },
        '/photos': {
          target: env.VITE_API_BASE_URL || 'http://localhost:8080',
          changeOrigin: true,
          configure: (proxy) => {
            proxy.on('error', (err, _req, res) => {
              console.warn('[vite proxy /photos]', err.message)
              const socket = res as import('http').ServerResponse | undefined
              if (socket && !socket.writableEnded && typeof socket.writeHead === 'function') {
                socket.writeHead(503, { 'Content-Type': 'application/json; charset=utf-8' })
                socket.end(
                  JSON.stringify({
                    status: 503,
                    message: '后端服务未启动，照片资源暂不可用',
                  })
                )
              }
            })
          },
        },
        '/ws': {
          target: env.VITE_API_BASE_URL || 'http://localhost:8080',
          changeOrigin: true,
          ws: true,
          configure: (proxy) => {
            proxy.on('error', (err) => {
              console.warn('[vite proxy /ws]', err.message)
            })
          },
        },
      },
    }
  }
})