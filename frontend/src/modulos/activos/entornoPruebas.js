import { act, configure, fireEvent, waitFor } from '@testing-library/react'
import { message } from 'antd'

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

// Los avisos de `message` de Ant Design se pintan en una raíz de React propia que `cleanup()` de
// Testing Library no desmonta, y cada uno se cierra solo con un temporizador de 3 s. Si el fichero
// de pruebas termina antes, ese cierre se ejecuta con jsdom ya desmontado y Vitest captura
// «ReferenceError: window is not defined» (exit 1 intermitente). Por eso, al acabar cada prueba que
// haya mostrado avisos, se cierran y se espera a que la lista de avisos desaparezca del DOM.
// jsdom aplica las clases de animación de Ant Design pero nunca emite `transitionend`, así que se
// emite a mano sobre los avisos que están en su animación de salida (lo que haría el navegador al
// terminarla). `destroy()` va dentro de `act` porque antd lo ejecuta fuera; solo se llama si hay
// avisos: si no, crearía la raíz de los mensajes sin necesidad.
export async function cerrarMensajes() {
  if (!document.querySelector('.ant-message')) return
  act(() => message.destroy())
  await waitFor(() => {
    for (const aviso of document.querySelectorAll('.ant-message [class*="-leave-active"]')) fireEvent.transitionEnd(aviso)
    expect(document.querySelector('.ant-message')).toBeNull()
  })
}
