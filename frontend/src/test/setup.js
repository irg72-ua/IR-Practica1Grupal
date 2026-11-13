import '@testing-library/jest-dom/vitest'
import { act, cleanup, fireEvent, waitFor } from '@testing-library/react'
import { message } from 'antd'
import { afterEach, expect } from 'vitest'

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

// ---------------------------------------------------------------------------------------------
// Limpieza común de los avisos `message` de Ant Design (antes en modulos/activos/entornoPruebas.js,
// PR #3; movida aquí de acuerdo con Francisco para que valga en todos los módulos).
//
// Los avisos de `message` se pintan en una raíz de React propia que `cleanup()` de Testing Library
// no desmonta, y cada uno se cierra solo con un temporizador de 3 s. Si el fichero de pruebas
// termina antes, ese cierre se ejecuta con jsdom ya desmontado y Vitest captura
// «ReferenceError: window is not defined» (exit 1 intermitente aunque todas las pruebas pasen).
// Por eso, al acabar cada prueba, se cierran y se espera a que la lista de avisos desaparezca.
// jsdom aplica las clases de animación de Ant Design pero nunca emite `transitionend`, así que se
// emite a mano sobre los avisos que están en su animación de salida (lo que haría el navegador).
// `destroy()` va dentro de `act` porque antd lo ejecuta fuera; solo se llama si hay avisos: si no,
// crearía la raíz de los mensajes sin necesidad.
async function cerrarMensajes() {
  if (!document.querySelector('.ant-message')) return
  act(() => message.destroy())
  await waitFor(() => {
    for (const aviso of document.querySelectorAll('.ant-message [class*="-leave-active"]')) fireEvent.transitionEnd(aviso)
    expect(document.querySelector('.ant-message')).toBeNull()
  })
}

// Se llama aquí a `cleanup()` antes de cerrar los avisos para que el orden no dependa del orden en
// que Vitest ejecute los afterEach: así los avisos se cierran siempre DESPUÉS de desmontar el
// componente (y no puede aparecer uno nuevo entre medias). El `cleanup()` automático de Testing
// Library que se ejecute después no hace nada, porque ya no queda nada montado.
afterEach(async () => {
  cleanup()
  await cerrarMensajes()
})
