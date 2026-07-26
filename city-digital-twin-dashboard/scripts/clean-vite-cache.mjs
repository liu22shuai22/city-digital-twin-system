import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')

function rm(target) {
  if (fs.existsSync(target)) {
    fs.rmSync(target, { recursive: true, force: true })
    console.log('[clean] removed', target)
  }
}

rm(path.join(root, 'node_modules', '.vite'))
rm(path.join(root, 'dist'))

console.log('[clean] Vite cache cleared. Run npm run dev')
