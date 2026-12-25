import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import path from 'path'
import process from 'node:process'
import { fileURLToPath } from 'url'

const projectDirectory = path.dirname(fileURLToPath(import.meta.url))

export default defineConfig(({ command, mode }) => {
  if (command === 'build' && (process.env.VERCEL || mode === 'vercel')) {
    const { VITE_BACKEND_URL } = loadEnv(mode, projectDirectory, 'VITE_')
    const value = VITE_BACKEND_URL?.trim()
    const url = URL.canParse(value ?? '') ? new URL(value) : null
    if (!url || url.protocol !== 'https:' || url.username || url.password
      || url.pathname !== '/' || url.search || url.hash
      || ['localhost', '127.0.0.1', '[::1]'].includes(url.hostname)) {
      throw new Error('Set VITE_BACKEND_URL to the public HTTPS origin of the Spring Boot service.')
    }
  }
  return {
    plugins: [react(), tailwindcss()],
    resolve: {
      alias: {
        "@": path.resolve(projectDirectory, "./src"),
      },
    },
  }
})
