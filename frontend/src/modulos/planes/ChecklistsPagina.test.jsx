import '../activos/entornoPruebas.js'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import ChecklistsPagina from './ChecklistsPagina.jsx'
import * as api from '../../api/planes.js'
import * as apiActivos from '../../api/activos.js'

vi.mock('../../api/planes.js')
vi.mock('../../api/activos.js')

const PUNTOS = [
  { id: 1, posicion: 1, texto: 'Comprobar nivel de aceite', critico: true },
  { id: 2, posicion: 2, texto: 'Revisar fugas', critico: true },
  { id: 3, posicion: 3, texto: 'Limpiar zona de trabajo', critico: false },
]

async function elegirTipo() {
  vi.mocked(apiActivos.tipos).mockResolvedValue([{ id: 7, nombre: 'Prensa hidráulica', numActivos: 3 }])
  vi.mocked(api.checklist).mockResolvedValue(PUNTOS)
  render(<ChecklistsPagina />)
  await userEvent.click(screen.getByRole('combobox'))
  await userEvent.click(await screen.findByText('Prensa hidráulica (3 activos)'))
  await screen.findByTestId('punto-1')
}

describe('Checklist por tipo de activo', () => {
  it('HU-02-CA7: los puntos se muestran en orden con la marca de crítico', async () => {
    await elegirTipo()
    const tarjetas = screen.getAllByTestId(/^punto-/)
    expect(tarjetas.map((t) => t.textContent)).toEqual([
      expect.stringContaining('Comprobar nivel de aceite'),
      expect.stringContaining('Revisar fugas'),
      expect.stringContaining('Limpiar zona de trabajo'),
    ])
    expect(within(screen.getByTestId('punto-1')).getByText('Crítico')).toBeInTheDocument()
    expect(within(screen.getByTestId('punto-3')).queryByText('Crítico')).not.toBeInTheDocument()
  })

  it('HU-02-CA7: «subir» envía el nuevo orden completo', async () => {
    vi.mocked(api.reordenarPuntos).mockResolvedValue([PUNTOS[1], PUNTOS[0], PUNTOS[2]])
    await elegirTipo()
    await userEvent.click(screen.getByRole('button', { name: 'Subir Revisar fugas' }))
    expect(api.reordenarPuntos).toHaveBeenCalledWith(7, [2, 1, 3])
  })

  it('HU-02-CA8: retirar un punto pide confirmación y avisa de que las órdenes lo conservan', async () => {
    vi.mocked(api.retirarPunto).mockResolvedValue(null)
    await elegirTipo()
    await userEvent.click(screen.getByRole('button', { name: 'Retirar Limpiar zona de trabajo' }))
    expect(await screen.findByText('¿Retirar este punto?')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Retirar' }))
    expect(api.retirarPunto).toHaveBeenCalledWith(7, 3)
    expect(await screen.findByText(/las órdenes ya generadas lo conservan/i)).toBeInTheDocument()
  })
})
