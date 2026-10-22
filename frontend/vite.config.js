import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// No hay servidor de desarrollo: la SPA se compila y la sirve nginx en Docker (research R15).
export default defineConfig({
  plugins: [react()],
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: './src/test/setup.js',
    passWithNoTests: true,
  },
})
