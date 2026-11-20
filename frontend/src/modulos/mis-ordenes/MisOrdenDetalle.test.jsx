import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import MisOrdenDetalle from './MisOrdenDetalle.jsx'
import { getMisOrden } from '../../api/mis-ordenes.js'
import { ErrorApi } from '../../api/cliente.js'

vi.mock('../../api/mis-ordenes.js', () => ({
  getMisOrdenes: vi.fn(),
  getMisOrden: vi.fn(),
}))

const ACTIVO = {
  id: 7,
  codigo: 'AC-001',
  nombre: 'Compresor',
  ubicacion: 'Nave 1, almacén',
  linea: { id: 2, nombre: 'Envasado' },
  planta: { id: 1, nombre: 'Planta Norte' },
}

const PREVENTIVA = {
  id: 12,
  tipo: 'PREVENTIVA',
  descripcion: 'Revisión general',
  prioridad: 'ALTA',
  estado: 'PENDIENTE',
  fechaProgramada: '2026-03-10',
  duracionEstimadaHoras: 2,
  retrasada: false,
  tecnico: { id: 1, nombreCompleto: 'Técnico Uno' },
  activo: ACTIVO,
  planId: 3,
  motivoCancelacion: null,
  checklist: [
    { posicion: 1, texto: 'Comprobar nivel de aceite', critico: true },
    { posicion: 2, texto: 'Limpiar filtros de admisión', critico: false },
  ],
  repuestosActivo: [{ id: 9, codigo: 'RP-01', nombre: 'Filtro de aceite', unidadMedida: 'ud' }],
  averia: null,
}

const CORRECTIVA = {
  ...PREVENTIVA,
  id: 13,
  tipo: 'CORRECTIVA',
  descripcion: 'Reparación de avería',
  prioridad: 'CRITICA',
  estado: 'EN_CURSO',
  fechaProgramada: '2026-03-09',
  duracionEstimadaHoras: 4,
  retrasada: true,
  planId: null,
  checklist: [],
  repuestosActivo: [],
  averia: {
    id: 5,
    descripcion: 'Ruido en rodamiento',
    gravedad: 'ALTA',
    fechaDeteccion: '2026-03-08T09:30:00',
    estado: 'ABIERTA',
  },
}

const montar = (id = 12) =>
  render(
    <MemoryRouter initialEntries={[`/mis-ordenes/${id}`]}>
      <Routes>
        <Route path="/mis-ordenes/:id" element={<MisOrdenDetalle />} />
        <Route path="/mis-ordenes" element={<p>Lista de mis órdenes</p>} />
        <Route path="/ejecucion/ordenes/:id" element={<p>Ejecución de la orden</p>} />
      </Routes>
    </MemoryRouter>,
  )

describe('Detalle de una orden del técnico (HU-04)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getMisOrden.mockResolvedValue(PREVENTIVA)
  })

  it('HU-04-CA7: la preventiva muestra checklist, repuestos y sin avería', async () => {
    montar()
    expect(await screen.findByText('1. Comprobar nivel de aceite')).toBeInTheDocument()
    expect(screen.getByText('2. Limpiar filtros de admisión')).toBeInTheDocument()
    expect(screen.getByText('Crítico')).toBeInTheDocument()
    expect(screen.getByText('RP-01 — Filtro de aceite (ud)')).toBeInTheDocument()
    expect(screen.getByText('Planta Norte › Envasado · AC-001 Compresor · Nave 1, almacén')).toBeInTheDocument()
    expect(screen.queryByText('Esta orden correctiva no tiene checklist')).toBeNull()
    expect(screen.queryByText('Avería asociada')).toBeNull()
  })

  it('HU-04-CA7: la correctiva muestra el aviso sin checklist y el bloque de la avería', async () => {
    getMisOrden.mockResolvedValue(CORRECTIVA)
    montar(13)
    expect(await screen.findByText('Esta orden correctiva no tiene checklist')).toBeInTheDocument()
    expect(screen.getByText('Avería asociada')).toBeInTheDocument()
    expect(screen.getByText('Ruido en rodamiento')).toBeInTheDocument()
    expect(screen.getByText('ABIERTA')).toBeInTheDocument()
    expect(screen.queryByText('Comprobar nivel de aceite')).toBeNull()
  })

  it('HU-04-FR-008: el botón «Iniciar» solo aparece en PENDIENTE y navega a la HU-05', async () => {
    const user = userEvent.setup()
    montar()
    await screen.findByText('Revisión general')
    await user.click(screen.getByRole('button', { name: 'Iniciar' }))
    expect(await screen.findByText('Ejecución de la orden')).toBeInTheDocument()
  })

  it('HU-04-CA3 (contrato 03, B3): con el activo de baja se marca y no se puede iniciar', async () => {
    getMisOrden.mockResolvedValue({ ...PREVENTIVA, activoDeBaja: true })
    montar()
    expect(await screen.findByText('Activo de baja')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Iniciar' })).toBeDisabled()
  })

  it('HU-04-FR-008: una orden EN_CURSO no muestra el botón «Iniciar»', async () => {
    getMisOrden.mockResolvedValue({ ...PREVENTIVA, estado: 'EN_CURSO' })
    montar()
    await screen.findByText('Revisión general')
    expect(screen.queryByRole('button', { name: 'Iniciar' })).toBeNull()
  })

  it('HU-04-CA4: el detalle de una orden cerrada muestra el aviso «orden cerrada»', async () => {
    getMisOrden.mockRejectedValue(
      new ErrorApi({ estado: 404, codigo: 'NO_ENCONTRADO', mensaje: 'La orden ya está cerrada.' }),
    )
    montar()
    expect(await screen.findByText('La orden ya está cerrada.')).toBeInTheDocument()
  })

  it('HU-04-CA9: el detalle de una orden de otro técnico muestra el mensaje de acceso denegado', async () => {
    getMisOrden.mockRejectedValue(
      new ErrorApi({
        estado: 403,
        codigo: 'ACCESO_DENEGADO',
        mensaje: 'La orden no está asignada al técnico actual.',
      }),
    )
    montar()
    expect(await screen.findByText('La orden no está asignada al técnico actual.')).toBeInTheDocument()
    expect(screen.queryByText('Revisión general')).toBeNull()
  })
})
