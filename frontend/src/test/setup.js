import '@testing-library/jest-dom/vitest'

// jsdom no implementa matchMedia y Ant Design lo usa (Grid, Menu…).
if (!window.matchMedia) {
  window.matchMedia = (query) => ({
    matches: false,
    media: query,
    onchange: null,
    addListener: () => {},
    removeListener: () => {},
    addEventListener: () => {},
    removeEventListener: () => {},
    dispatchEvent: () => false,
  })
}

// jsdom tampoco implementa ResizeObserver (rc-table/lo virtual lo usa en las tablas).
if (!window.ResizeObserver) {
  window.ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
}
