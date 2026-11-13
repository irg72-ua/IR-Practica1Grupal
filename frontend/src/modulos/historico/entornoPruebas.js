import { configure } from '@testing-library/react'

// Preparación de las pruebas del módulo historico (spec-007). jsdom no implementa ResizeObserver y
// Ant Design lo usa (Table, Drawer…). Se define aquí y no en test/setup.js para no chocar con
// spec-004, que añade el mismo sustituto en ese fichero común; si ya existe, no se toca.
if (!window.ResizeObserver) {
  window.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
}

// Con todos los workers de Vitest en paralelo dentro de Docker, 1 s (valor por defecto) no siempre
// basta para que aparezca un elemento con findBy/waitFor (igual que en activos, planes y ordenes).
configure({ asyncUtilTimeout: 5000 })
