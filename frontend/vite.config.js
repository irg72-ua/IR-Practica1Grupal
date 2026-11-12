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
    // En Docker sobre Windows la primera prueba de cada fichero tarda más de 5 s con todos los
    // workers en paralelo (Ant Design se carga en frío); 20 s evita falsos fallos (spec-003).
    testTimeout: 20000,
  },
})
