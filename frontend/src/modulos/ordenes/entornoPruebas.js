import { configure } from '@testing-library/react'

// Preparación de las pruebas del módulo ordenes (spec-003). jsdom no implementa ResizeObserver y
// Ant Design lo usa (Table, Progress, Modal…). Se define aquí y no en test/setup.js para no chocar
// con spec-004, que añade el mismo sustituto en ese fichero común; si ya existe, no se toca.
if (!window.ResizeObserver) {
  window.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
}

// Con todos los workers de Vitest en paralelo dentro de Docker, 1 s (valor por defecto) no siempre
// basta para que aparezca un elemento con findBy/waitFor; 5 s evita fallos intermitentes (spec-003).
configure({ asyncUtilTimeout: 5000 })
