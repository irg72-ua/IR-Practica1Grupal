import { render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import MisAveriasPagina from './MisAveriasPagina.jsx'
import { misAverias } from '../../api/averias.js'
import { ErrorApi } from '../../api/cliente.js'

vi.mock('../../api/averias.js', () => ({ misAverias: vi.fn(), reportarAveria: vi.fn(), activosReportables: vi.fn() }))

const AVERIAS = [
  {
    id: 2,
    activo: { id: 7, codigo: 'CNV-01', nombre: 'Cinta de transporte' },
    descripcion: 'Correa rota',
    gravedad: 'CRITICA',
    fechaDeteccion: '2026-03-10T09:15:00',
    estado: 'ABIERTA',
    fechaResolucion: null,
    ordenCorrectiva: { id: 91, estado: 'PENDIENTE', prioridad: 'CRITICA' },
  },
  {
    id: 1,
    activo: { id: 8, codigo: 'PRN-01', nombre: 'Prensa' },
    descripcion: 'Fuga de aceite',
    gravedad: 'BAJA',
    fechaDeteccion: '2026-03-01T08:00:00',
    estado: 'RESUELTA',
    fechaResolucion: '2026-03-02T12:30:00',
    ordenCorrectiva: { id: 80, estado: 'COMPLETADA', prioridad: 'BAJA' },
  },
]

describe('Mis averías (HU-06-CA10)', () => {
  beforeEach(() => vi.clearAllMocks())

  it('HU-06-CA10: muestra cada avería con activo, gravedad, estado y orden correctiva', async () => {
    misAverias.mockResolvedValue(AVERIAS)
    render(<MisAveriasPagina />)

    expect(await screen.findByText('CNV-01 — Cinta de transporte')).toBeInTheDocument()
    expect(screen.getByText('Crítica')).toBeInTheDocument()
    expect(screen.getByText('Abierta')).toBeInTheDocument()
    expect(screen.getByText('#91 · pendiente')).toBeInTheDocument()
    expect(screen.getByText('10/03/2026 09:15')).toBeInTheDocument()
    expect(screen.getByText('Resuelta 02/03/2026 12:30')).toBeInTheDocument()
    expect(screen.getByText('#80 · completada')).toBeInTheDocument()
  })

  it('HU-06-CA10: sin averías muestra el mensaje vacío', async () => {
    misAverias.mockResolvedValue([])
    render(<MisAveriasPagina />)
    expect(await screen.findByText('No ha reportado ninguna avería')).toBeInTheDocument()
  })

  it('HU-06-CA11: un error del servidor se muestra', async () => {
    misAverias.mockRejectedValue(new ErrorApi({ estado: 403, codigo: 'ACCESO_DENEGADO', mensaje: 'No tiene permiso para esta operación.' }))
    render(<MisAveriasPagina />)
    expect(await screen.findByText('No tiene permiso para esta operación.')).toBeInTheDocument()
  })
})
