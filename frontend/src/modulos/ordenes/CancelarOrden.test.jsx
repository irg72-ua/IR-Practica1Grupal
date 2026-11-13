import './entornoPruebas.js'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import CancelarOrden from './CancelarOrden.jsx'
import * as api from '../../api/ordenes.js'
import { orden } from './datosPrueba.js'

vi.mock('../../api/ordenes.js')

describe('Cancelar una orden', () => {
  beforeEach(() => vi.resetAllMocks())

  it('HU-03-CA12: el motivo es obligatorio; con motivo se cancela y se avisa a la página', async () => {
    vi.mocked(api.cancelar).mockResolvedValue({ id: 1, estado: 'CANCELADA' })
    const alCancelada = vi.fn()
    render(<CancelarOrden orden={orden()} abierto alCancelada={alCancelada} />)

    await userEvent.click(screen.getByRole('button', { name: 'Cancelar la orden' }))
    expect(await screen.findByText('Indique el motivo de la cancelación')).toBeInTheDocument()
    expect(api.cancelar).not.toHaveBeenCalled()

    await userEvent.type(screen.getByRole('textbox'), '  Parada de línea ')
    await userEvent.click(screen.getByRole('button', { name: 'Cancelar la orden' }))

    await waitFor(() => expect(api.cancelar).toHaveBeenCalledWith(1, 'Parada de línea'))
    expect(alCancelada).toHaveBeenCalled()
  })

  it('HU-03-CA12: el motivo tiene un máximo de 255 caracteres con contador', async () => {
    render(<CancelarOrden orden={orden()} abierto />)
    const texto = screen.getByRole('textbox')
    expect(texto).toHaveAttribute('maxlength', '255')
    await userEvent.type(texto, 'abc')
    expect(screen.getByText('3 / 255')).toBeInTheDocument()
  })
})
