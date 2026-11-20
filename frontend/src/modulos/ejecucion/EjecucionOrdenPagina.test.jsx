import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import EjecucionOrdenPagina from './EjecucionOrdenPagina.jsx'
import { getMisOrden } from '../../api/mis-ordenes.js'
import {
  addConsumo,
  cerrarEjecucion,
  getEjecucion,
  iniciarEjecucion,
  marcarPunto,
  removeConsumo,
} from '../../api/ejecucion.js'
import { ErrorApi } from '../../api/cliente.js'

vi.mock('../../api/mis-ordenes.js', () => ({ getMisOrdenes: vi.fn(), getMisOrden: vi.fn() }))
vi.mock('../../api/ejecucion.js', () => ({
  getEjecucion: vi.fn(),
  iniciarEjecucion: vi.fn(),
  marcarPunto: vi.fn(),
  desmarcarPunto: vi.fn(),
  addConsumo: vi.fn(),
  removeConsumo: vi.fn(),
  cerrarEjecucion: vi.fn(),
}))

const CHECKLIST = [
  { posicion: 1, texto: 'Comprobar nivel de aceite', critico: true },
  { posicion: 2, texto: 'Limpiar filtros', critico: false },
]

const ORDEN = {
  id: 12,
  tipo: 'PREVENTIVA',
  descripcion: 'Revisión general',
  prioridad: 'ALTA',
  estado: 'PENDIENTE',
  fechaProgramada: '2026-03-10',
  duracionEstimadaHoras: 2,
  retrasada: false,
  activo: {
    id: 7,
    codigo: 'AC-001',
    nombre: 'Compresor',
    ubicacion: 'Nave 1',
    linea: { id: 2, nombre: 'Envasado' },
    planta: { id: 1, nombre: 'Planta Norte' },
  },
  planId: 3,
  checklist: CHECKLIST,
  repuestosActivo: [{ id: 9, codigo: 'RP-01', nombre: 'Filtro de aceite', unidadMedida: 'ud' }],
  averia: null,
}

const EN_CURSO = {
  ordenId: 12,
  estadoOrden: 'EN_CURSO',
  inicio: '2026-03-10T10:00:00',
  fin: null,
  minutosEmpleados: null,
  observaciones: null,
  tecnicoNombre: 'Técnico Uno',
  planPorHoras: true,
  puntos: CHECKLIST.map((p) => ({ ...p, resultado: null, observacion: null })),
  consumos: [],
}

const CONSUMO = { id: 31, repuesto: ORDEN.repuestosActivo[0], cantidad: 2 }

const noIniciada = () => Promise.reject(new ErrorApi({ estado: 404, codigo: 'NO_ENCONTRADO', mensaje: 'No iniciada' }))

const montar = () =>
  render(
    <MemoryRouter initialEntries={['/ejecucion/ordenes/12']}>
      <Routes>
        <Route path="/ejecucion/ordenes/:id" element={<EjecucionOrdenPagina />} />
      </Routes>
    </MemoryRouter>,
  )

const enCurso = async () => {
  getMisOrden.mockResolvedValue({ ...ORDEN, estado: 'EN_CURSO' })
  getEjecucion.mockResolvedValue(EN_CURSO)
  montar()
  await screen.findByText('Cerrar la orden')
}

describe('Ejecución de una orden (HU-05)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getMisOrden.mockResolvedValue(ORDEN)
    getEjecucion.mockImplementation(noIniciada)
  })

  it('HU-05-CA1: una orden pendiente se inicia y muestra el checklist para marcar', async () => {
    const user = userEvent.setup()
    iniciarEjecucion.mockResolvedValue(EN_CURSO)
    montar()

    await user.click(await screen.findByRole('button', { name: 'Iniciar ejecución' }))

    expect(iniciarEjecucion).toHaveBeenCalledWith('12')
    expect(await screen.findByText('10/03/2026 10:00')).toBeInTheDocument()
    expect(within(screen.getByTestId('punto-1')).getByRole('button', { name: 'Hecho' })).toBeInTheDocument()
  })

  it('HU-05-CA2: marcar un punto como hecho lo envía y lo muestra marcado', async () => {
    const user = userEvent.setup()
    marcarPunto.mockResolvedValue({
      ...EN_CURSO,
      puntos: [{ ...EN_CURSO.puntos[0], resultado: 'HECHO' }, EN_CURSO.puntos[1]],
    })
    await enCurso()

    await user.click(within(screen.getByTestId('punto-1')).getByRole('button', { name: 'Hecho' }))

    expect(marcarPunto).toHaveBeenCalledWith('12', 1, { resultado: 'HECHO', observacion: undefined })
    expect(await within(screen.getByTestId('punto-1')).findByText('Hecho', { selector: '.ant-tag' })).toBeInTheDocument()
  })

  it('HU-05-CA4: «no aplica» está deshabilitado en un punto crítico y exige observación en los demás', async () => {
    const user = userEvent.setup()
    marcarPunto.mockResolvedValue({
      ...EN_CURSO,
      puntos: [EN_CURSO.puntos[0], { ...EN_CURSO.puntos[1], resultado: 'NO_APLICA', observacion: 'Sin filtro' }],
    })
    await enCurso()

    expect(within(screen.getByTestId('punto-1')).getByRole('button', { name: 'No aplica' })).toBeDisabled()
    await user.click(within(screen.getByTestId('punto-2')).getByRole('button', { name: 'No aplica' }))
    const guardar = await screen.findByRole('button', { name: 'Guardar' })
    expect(guardar).toBeDisabled()

    await user.type(screen.getByLabelText('Observación'), 'Sin filtro')
    expect(guardar).toBeEnabled()
    await user.click(guardar)

    expect(marcarPunto).toHaveBeenCalledWith('12', 2, { resultado: 'NO_APLICA', observacion: 'Sin filtro' })
    expect(await within(screen.getByTestId('punto-2')).findByText('Sin filtro')).toBeInTheDocument()
  })

  it('HU-05-CA6/CA8: solo se ofrecen los repuestos del activo y el consumo añadido aparece en la tabla', async () => {
    const user = userEvent.setup()
    addConsumo.mockResolvedValue(CONSUMO)
    await enCurso()

    await user.click(screen.getByLabelText('Repuesto'))
    await user.click(await screen.findByText('RP-01 — Filtro de aceite (ud)'))
    await user.type(screen.getByLabelText('Cantidad'), '2')
    await user.click(screen.getByRole('button', { name: 'Añadir repuesto' }))

    await waitFor(() => expect(addConsumo).toHaveBeenCalledWith('12', { repuestoId: 9, cantidad: 2 }))
    expect(await screen.findByText('RP-01 — Filtro de aceite')).toBeInTheDocument()
    expect(screen.getByText('2 ud')).toBeInTheDocument()
  })

  it('HU-05-CA7: el servidor rechaza una cantidad no válida y se muestra su mensaje', async () => {
    const user = userEvent.setup()
    addConsumo.mockRejectedValue(
      new ErrorApi({ estado: 400, codigo: 'VALIDACION', mensaje: 'La cantidad debe ser mayor que 0.' }),
    )
    await enCurso()

    await user.click(screen.getByLabelText('Repuesto'))
    await user.click(await screen.findByText('RP-01 — Filtro de aceite (ud)'))
    await user.type(screen.getByLabelText('Cantidad'), '0.01')
    await user.click(screen.getByRole('button', { name: 'Añadir repuesto' }))

    expect(await screen.findByText('La cantidad debe ser mayor que 0.')).toBeInTheDocument()
  })

  it('HU-05-CA9: quitar un consumo lo elimina de la orden', async () => {
    const user = userEvent.setup()
    getMisOrden.mockResolvedValue({ ...ORDEN, estado: 'EN_CURSO' })
    getEjecucion.mockResolvedValue({ ...EN_CURSO, consumos: [CONSUMO] })
    removeConsumo.mockResolvedValue(null)
    montar()

    await user.click(await screen.findByRole('button', { name: 'Quitar' }))

    expect(removeConsumo).toHaveBeenCalledWith('12', 31)
    await waitFor(() => expect(screen.queryByText('RP-01 — Filtro de aceite')).toBeNull())
  })

  it('HU-05-CA3: si faltan puntos críticos, el cierre muestra cuáles', async () => {
    const user = userEvent.setup()
    cerrarEjecucion.mockRejectedValue(
      new ErrorApi({
        estado: 400,
        codigo: 'VALIDACION',
        mensaje: 'No se puede cerrar: hay puntos críticos sin hacer.',
        campos: { 'puntos[1]': 'Punto crítico sin hacer: Comprobar nivel de aceite' },
      }),
    )
    await enCurso()

    await user.type(screen.getByLabelText('Tiempo empleado (minutos)'), '30')
    await user.click(screen.getByRole('button', { name: 'Cerrar orden' }))

    expect(await screen.findByText('No se puede cerrar: hay puntos críticos sin hacer.')).toBeInTheDocument()
    expect(screen.getByText('Punto crítico sin hacer: Comprobar nivel de aceite')).toBeInTheDocument()
  })

  it('HU-05-CA5: sin tiempo no se envía el cierre', async () => {
    const user = userEvent.setup()
    await enCurso()

    await user.click(screen.getByRole('button', { name: 'Cerrar orden' }))

    expect(await screen.findByText('Indique el tiempo empleado')).toBeInTheDocument()
    expect(cerrarEjecucion).not.toHaveBeenCalled()
  })

  it('HU-05-CA5: más del triple del estimado pide confirmación y reenvía con confirmarExceso', async () => {
    const user = userEvent.setup()
    cerrarEjecucion
      .mockRejectedValueOnce(
        new ErrorApi({ estado: 400, codigo: 'CONFIRMACION_REQUERIDA', mensaje: 'Supera el triple de lo estimado.' }),
      )
      .mockResolvedValueOnce({ ...EN_CURSO, estadoOrden: 'COMPLETADA', fin: '2026-03-10T16:00:00', minutosEmpleados: 400 })
    await enCurso()

    await user.type(screen.getByLabelText('Tiempo empleado (minutos)'), '400')
    await user.click(screen.getByRole('button', { name: 'Cerrar orden' }))
    await user.click(await screen.findByRole('button', { name: 'Cerrar igualmente' }))

    await waitFor(() =>
      expect(cerrarEjecucion).toHaveBeenLastCalledWith('12', expect.objectContaining({ minutosEmpleados: 400, confirmarExceso: true })),
    )
    expect(await screen.findByText('Orden #12 completada')).toBeInTheDocument()
  })

  it('HU-05-CA2: al cerrar con 90 minutos se muestra la orden completada', async () => {
    const user = userEvent.setup()
    cerrarEjecucion.mockResolvedValue({ ...EN_CURSO, estadoOrden: 'COMPLETADA', fin: '2026-03-10T11:30:00', minutosEmpleados: 90 })
    await enCurso()

    await user.type(screen.getByLabelText('Tiempo empleado (minutos)'), '90')
    await user.type(screen.getByLabelText('Observaciones'), 'Sin incidencias')
    await user.click(screen.getByRole('button', { name: 'Cerrar orden' }))

    await waitFor(() =>
      expect(cerrarEjecucion).toHaveBeenCalledWith('12', expect.objectContaining({
        minutosEmpleados: 90,
        observaciones: 'Sin incidencias',
        confirmarExceso: false,
      })),
    )
    expect(await screen.findByText('Orden #12 completada')).toBeInTheDocument()
    expect(screen.getByText('Fin: 10/03/2026 11:30 · Tiempo empleado: 90 min')).toBeInTheDocument()
  })

  it('HU-05-CA10: una preventiva de un plan por horas ofrece la lectura del contador', async () => {
    await enCurso()
    expect(screen.getByLabelText('Lectura del contador (h)')).toBeInTheDocument()
  })

  it('HU-05-CA10 (clarify Q1): una preventiva de un plan por tiempo no pide la lectura', async () => {
    getMisOrden.mockResolvedValue({ ...ORDEN, estado: 'EN_CURSO' })
    getEjecucion.mockResolvedValue({ ...EN_CURSO, planPorHoras: false })
    montar()
    await screen.findByText('Cerrar la orden')
    expect(screen.queryByLabelText('Lectura del contador (h)')).toBeNull()
  })

  it('HU-05-CA10: en una correctiva no se pide la lectura del contador', async () => {
    getMisOrden.mockResolvedValue({ ...ORDEN, tipo: 'CORRECTIVA', estado: 'EN_CURSO', planId: null, checklist: [] })
    getEjecucion.mockResolvedValue({ ...EN_CURSO, planPorHoras: false, puntos: [] })
    montar()
    await screen.findByText('Cerrar la orden')
    expect(screen.queryByLabelText('Lectura del contador (h)')).toBeNull()
  })

  it('HU-05-CA12: una orden de otro técnico muestra el mensaje de acceso denegado', async () => {
    getMisOrden.mockRejectedValue(
      new ErrorApi({ estado: 403, codigo: 'ACCESO_DENEGADO', mensaje: 'La orden no está asignada al técnico actual.' }),
    )
    montar()
    expect(await screen.findByText('La orden no está asignada al técnico actual.')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Iniciar ejecución' })).toBeNull()
  })

  it('HU-05-CA13/CA14: el error de estado del servidor al iniciar se muestra al técnico', async () => {
    const user = userEvent.setup()
    iniciarEjecucion.mockRejectedValue(
      new ErrorApi({ estado: 409, codigo: 'CONFLICTO', mensaje: 'La orden está cerrada y no se puede modificar.' }),
    )
    montar()

    await user.click(await screen.findByRole('button', { name: 'Iniciar ejecución' }))

    expect(await screen.findByText('La orden está cerrada y no se puede modificar.')).toBeInTheDocument()
  })
})
