import { cerrarMensajes } from './entornoPruebas.js'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import RepuestosPagina from './RepuestosPagina.jsx'
import { ErrorApi } from '../../api/cliente.js'
import * as api from '../../api/activos.js'

vi.mock('../../api/activos.js')

const RD = { id: 1, codigo: 'RD-6204', nombre: 'Rodamiento 6204', unidadMedida: 'ud' }

async function eliminarRD() {
  render(<RepuestosPagina />)
  await screen.findByText('RD-6204')
  await userEvent.click(screen.getByRole('button', { name: 'Eliminar' }))
  const botones = await screen.findAllByRole('button', { name: 'Eliminar' })
  await userEvent.click(botones[botones.length - 1])
}

describe('Catálogo de repuestos', () => {
  beforeEach(() => {
    vi.mocked(api.repuestos).mockResolvedValue([RD])
  })

  // Cierra los avisos de antd antes de que acabe la prueba (ver entornoPruebas.js).
  afterEach(cerrarMensajes)

  it('HU-01-CA11: un código repetido muestra el error del servidor en el campo código', async () => {
    vi.mocked(api.crearRepuesto).mockRejectedValue(
      new ErrorApi({ estado: 409, codigo: 'CONFLICTO', mensaje: 'Ya existe un repuesto con el código «RD-6204».' }),
    )
    render(<RepuestosPagina />)
    await screen.findByText('RD-6204')
    await userEvent.click(screen.getByRole('button', { name: /nuevo repuesto/i }))
    await userEvent.type(screen.getByLabelText('Código'), 'rd-6204')
    await userEvent.type(screen.getByLabelText('Nombre'), 'Otro rodamiento')
    await userEvent.type(screen.getByLabelText('Unidad de medida'), 'ud')
    await userEvent.click(screen.getByRole('button', { name: /guardar/i }))
    expect((await screen.findAllByText('Ya existe un repuesto con el código «RD-6204».')).length).toBeGreaterThan(0)
  })

  it('HU-01-CA17: no se elimina un repuesto con consumos y se explica el motivo', async () => {
    vi.mocked(api.borrarRepuesto).mockRejectedValue(
      new ErrorApi({ estado: 409, codigo: 'CONFLICTO', mensaje: 'No se puede eliminar el repuesto: tiene consumos registrados en órdenes.' }),
    )
    await eliminarRD()
    expect(await screen.findByText(/tiene consumos registrados/)).toBeInTheDocument()
  })

  it('HU-01-CA18: al eliminar un repuesto vinculado avisa de los activos afectados', async () => {
    vi.mocked(api.borrarRepuesto).mockResolvedValue({
      activosAfectados: 2,
      avisos: ['Se ha quitado el repuesto de 2 activo(s).'],
    })
    const cargas = vi.mocked(api.repuestos).mock.calls.length
    await eliminarRD()
    expect(await screen.findByText('Se ha quitado el repuesto de 2 activo(s).')).toBeInTheDocument()
    expect(api.borrarRepuesto).toHaveBeenCalledWith(1)
    // Espera al aviso de éxito y a la recarga del catálogo (última actualización de la prueba).
    expect(await screen.findByText('Repuesto RD-6204 eliminado.')).toBeInTheDocument()
    await waitFor(() => expect(api.repuestos).toHaveBeenCalledTimes(cargas + 2))
  })
})
