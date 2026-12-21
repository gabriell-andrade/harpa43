/// <reference types="vitest/config" />
import react from '@vitejs/plugin-react'
import { defineConfig, loadEnv } from 'vite'

// Portas: process.env (o .\dev carrega o .env) com reserva no .env da raiz (só estas duas chaves).
export default defineConfig(({ mode }) => {
  const fileEnv = loadEnv(mode, '..', ['FRONTEND_PORT', 'BACKEND_PORT'])
  const frontendPort = Number(process.env.FRONTEND_PORT ?? fileEnv.FRONTEND_PORT ?? 5143)
  const backendPort = Number(process.env.BACKEND_PORT ?? fileEnv.BACKEND_PORT ?? 8043)
  const target = `http://127.0.0.1:${backendPort}`

  return {
    plugins: [react()],
    server: {
      port: frontendPort,
      strictPort: true,
      proxy: {
        '/hinos': target,
        '/actuator': target,
      },
    },
    test: {
      environment: 'jsdom',
      setupFiles: ['./src/test/setup.ts'],
      include: ['src/**/*.test.{ts,tsx}'],
    },
  }
})
