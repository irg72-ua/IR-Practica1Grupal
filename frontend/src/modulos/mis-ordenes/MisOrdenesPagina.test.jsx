import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import MisOrdenesPagina from './MisOrdenesPagina.jsx'
import { getMisOrdenes } from '../../api/mis-ordenes.js'
import { ErrorApi } from '../../api/cliente.js'

vi.mock('../../api/mis-ordenes.js', () => ({
  getMisOrdenes: vi.fn(),
  getMisOrden: vi.fn(),
}))

const ORDEN = {
  id: 41,
  tipo: 'CORRECTIVA',
  descripcion: 'Ruido en rodamiento',
  prioridad: 'CRITICA',
  estado: 'EN_CURSO',
  fechaProgramada: '2026-03-02',
  duracionEstimadaHoras: 3.5,
  retrasada: true,
  tecnico: { id: 1, nombreCompleto: 'Técnico Uno' },
  activo: {
    id: 7,
    codigo: 'AC-001',
    nombre: 'Compresor',
    ubicacion: 'Nave 1, almacén',
    linea: { id: 2, nombre: 'Envasado' },
    planta: { id: 1, nombre: 'Planta Norte' },
  },
}

const PAGINA = { contenido: [ORDEN], pagina: 0, tamano: 20, totalElementos: 1, totalPaginas: 1 }

const montar = () =>
  render(
    <MemoryRouter initialEntries={['/mis-ordenes']}>
      <Routes>
        <Route path="/mis-ordenes" element={<MisOrdenesPagina />} />
        <Route path="/mis-ordenes/:id" element={<p>Detalle de la orden</p>} />
      </Routes>
    </MemoryRouter>,
  )

describe('Mis órdenes del técnico (HU-04)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getMisOrdenes.mockResolvedValue(PAGINA)
  })

  it('HU-04-CA1: muestra las columnas de FR-003 con la ubicación completa del activo', async () => {
    montar()
    expect(await screen.findByText('Ruido en rodamiento')).toBeInTheDocument()
    for (const cabecera of [
      'Tipo',
      'Descripción',
      'Prioridad',
      'Estado',
      'Fecha programada',
      'Duración (h)',
      'Ubicación',
    ]) {
      expect(screen.getByRole('columnheader', { name: cabecera })).toBeInTheDocument()
    }
    expect(
      screen.getByText('Planta Norte › Envasado · AC-001 Compresor · Nave 1, almacén'),
    ).toBeInTheDocument()
    expect(getMisOrdenes).toHaveBeenCalledWith({ filtro: 'TODAS', pagina: 0, tamano: 20 })
  })

  it('HU-04-CA3 (contrato 03, B3): marca la orden cuyo activo está dado de baja', async () => {
    getMisOrdenes.mockResolvedValue({ ...PAGINA, contenido: [{ ...ORDEN, activoDeBaja: true }] })
    montar()
    expect(await screen.findByText('Activo de baja')).toBeInTheDocument()
  })

  it('HU-04-CA5: muestra la insignia «Retrasada» en la orden con fecha anterior a hoy', async () => {
    montar()
    await screen.findByText('Ruido en rodamiento')
    expect(screen.getByText('Retrasada')).toBeInTheDocument()
  })

  it('HU-04 paginación: al pasar a la página 2 pide pagina=1 al servidor', async () => {
    const user = userEvent.setup()
    getMisOrdenes.mockResolvedValue({ ...PAGINA, totalElementos: 45, totalPaginas: 3 })
    montar()
    await screen.findByText('Ruido en rodamiento')
    const pagina2 = screen.getByTitle('2')
    await user.click(pagina2.querySelector('button, a') ?? pagina2)
    await waitFor(() =>
      expect(getMisOrdenes).toHaveBeenCalledWith({ filtro: 'TODAS', pagina: 1, tamano: 20 }),
    )
  })

  it('HU-04-CA6: cambiar a «Hoy» recarga la lista con filtro=HOY', async () => {
    const user = userEvent.setup()
    montar()
    await screen.findByText('Ruido en rodamiento')
    await user.click(screen.getByText('Hoy'))
    await waitFor(() =>
      expect(getMisOrdenes).toHaveBeenCalledWith({ filtro: 'HOY', pagina: 0, tamano: 20 }),
    )
  })

  it('HU-04-CA8: sin órdenes abiertas muestra «No tiene trabajo asignado»', async () => {
    getMisOrdenes.mockResolvedValue({
      contenido: [],
      pagina: 0,
      tamano: 20,
      totalElementos: 0,
      totalPaginas: 0,
    })
    montar()
    expect(await screen.findByText('No tiene trabajo asignado')).toBeInTheDocument()
  })

  it('HU-04 FR-003: al pulsar una fila se abre el detalle de esa orden', async () => {
    const user = userEvent.setup()
    montar()
    await user.click(await screen.findByText('Ruido en rodamiento'))
    expect(await screen.findByText('Detalle de la orden')).toBeInTheDocument()
  })

  it('HU-04-CA10: si el servidor rechaza la lista (403) se muestra su mensaje', async () => {
    getMisOrdenes.mockRejectedValue(
      new ErrorApi({ estado: 403, codigo: 'ACCESO_DENEGADO', mensaje: 'No tiene permiso para esta operación.' }),
    )
    montar()
    expect(await screen.findByText('No tiene permiso para esta operación.')).toBeInTheDocument()
  })
})
