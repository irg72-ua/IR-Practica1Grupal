import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import AvisosPagina from './AvisosPagina.jsx'
import { listarAvisos, marcarLeido } from '../../api/avisos.js'
import { ErrorApi } from '../../api/cliente.js'

vi.mock('../../api/avisos.js', () => ({ listarAvisos: vi.fn(), marcarLeido: vi.fn(), totalNoLeidos: vi.fn() }))

const aviso = (id, extra = {}) => ({
  id,
  fechaHora: '2026-03-10T10:00:00',
  leido: false,
  leidoPor: null,
  averia: { id: 100 + id, descripcion: `Avería ${id}`, gravedad: 'CRITICA', fechaDeteccion: '2026-03-10T09:50:00' },
  activo: {
    id: 7,
    codigo: 'CNV-01',
    nombre: 'Cinta',
    ubicacion: 'Nave 2',
    linea: { id: 2, nombre: 'Pintura' },
    planta: { id: 1, nombre: 'Planta Alicante' },
  },
  ordenCorrectivaId: 200 + id,
  ...extra,
})

const montar = () =>
  render(
    <MemoryRouter initialEntries={['/avisos']}>
      <Routes>
        <Route path="/avisos" element={<AvisosPagina />} />
        <Route path="/ordenes" element={<p>Órdenes y carga</p>} />
      </Routes>
    </MemoryRouter>,
  )

describe('Bandeja de avisos urgentes (HU-06)', () => {
  beforeEach(() => vi.clearAllMocks())

  it('HU-06-CA7: muestra los avisos con activo, ubicación, descripción y el número sin leer', async () => {
    listarAvisos.mockResolvedValue([
      aviso(2),
      aviso(1, { leido: true, leidoPor: { id: 3, nombreCompleto: 'Paula Planifica' } }),
    ])
    montar()

    expect(await screen.findByText('Avería 2')).toBeInTheDocument()
    expect(screen.getByText('1 sin leer')).toBeInTheDocument()
    const primero = screen.getByTestId('aviso-2')
    expect(within(primero).getByText('Crítica')).toBeInTheDocument()
    expect(within(primero).getByText('No leído')).toBeInTheDocument()
    expect(within(primero).getByText('Planta Alicante › Pintura · Nave 2 · 10/03/2026 10:00')).toBeInTheDocument()
    expect(within(screen.getByTestId('aviso-1')).getByText('Leído por Paula Planifica')).toBeInTheDocument()
  })

  it('HU-06-CA8: marcar como leído actualiza el aviso y el número sin leer', async () => {
    const user = userEvent.setup()
    listarAvisos.mockResolvedValue([aviso(2)])
    marcarLeido.mockResolvedValue(aviso(2, { leido: true, leidoPor: { id: 3, nombreCompleto: 'Paula Planifica' } }))
    montar()

    await user.click(await screen.findByRole('button', { name: 'Marcar como leído' }))

    expect(marcarLeido).toHaveBeenCalledWith(2)
    expect(await screen.findByText('Leído por Paula Planifica')).toBeInTheDocument()
    expect(screen.getByText('0 sin leer')).toBeInTheDocument()
  })

  it('HU-06-CA8: desde el aviso se va a su orden correctiva en «Órdenes y carga»', async () => {
    const user = userEvent.setup()
    listarAvisos.mockResolvedValue([aviso(2)])
    montar()

    await user.click(await screen.findByRole('link', { name: 'Orden correctiva #202 en «Órdenes y carga»' }))

    expect(await screen.findByText('Órdenes y carga')).toBeInTheDocument()
  })

  it('HU-06-CA12: si el servidor deniega el acceso se muestra su mensaje', async () => {
    listarAvisos.mockRejectedValue(
      new ErrorApi({ estado: 403, codigo: 'ACCESO_DENEGADO', mensaje: 'No tiene permiso para esta operación.' }),
    )
    montar()
    expect(await screen.findByText('No tiene permiso para esta operación.')).toBeInTheDocument()
  })

  it('HU-06-CA7: sin avisos muestra el mensaje vacío', async () => {
    listarAvisos.mockResolvedValue([])
    montar()
    expect(await screen.findByText('No hay avisos urgentes')).toBeInTheDocument()
  })
})
