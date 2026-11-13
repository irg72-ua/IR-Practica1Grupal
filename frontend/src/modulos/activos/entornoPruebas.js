import { configure } from '@testing-library/react'

// Preparación de las pruebas del módulo activos (spec-001). jsdom no implementa ResizeObserver y
// Ant Design lo usa (Tree, Popconfirm…). Se define aquí y no en test/setup.js para no chocar con
// spec-004, que añade el mismo sustituto en ese fichero común; si ya existe, no se toca.
if (!window.ResizeObserver) {
  window.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
}

// Con todos los workers de Vitest en paralelo dentro de Docker, 1 s (valor por defecto) no siempre
// basta para que aparezca un elemento con findBy/waitFor; 5 s evita fallos intermitentes (spec-001 y spec-002).
configure({ asyncUtilTimeout: 5000 })

// El cierre de los avisos `message` de Ant Design al acabar cada prueba (`cerrarMensajes`, PR #3)
// se ha movido a test/setup.js como afterEach global, para todos los módulos.
