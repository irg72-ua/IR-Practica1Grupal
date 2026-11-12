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
