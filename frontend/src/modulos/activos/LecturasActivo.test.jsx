import './entornoPruebas.js'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import LecturasActivo from './LecturasActivo.jsx'
import { ErrorApi } from '../../api/cliente.js'
import * as api from '../../api/planes.js'

vi.mock('../../api/planes.js')

const ACTIVO = { id: 4, codigo: 'CMP-01', estado: 'OPERATIVO', horasUso: 5260 }

describe('Horas de uso en la ficha del activo', () => {
  beforeEach(() => {
    vi.mocked(api.lecturas).mockResolvedValue([
      { fechaHora: '2026-11-05T10:00:00', valorHoras: 5260, usuario: { id: 2, nombre: 'Ana Planificadora' } },
    ])
  })


  it('HU-02-CA5: el técnico registra una lectura y se refresca la ficha', async () => {
    const alCambiar = vi.fn()
    vi.mocked(api.registrarLectura).mockResolvedValue({ horasUso: 5300 })
    render(<LecturasActivo activo={ACTIVO} rol="TECNICO" alCambiar={alCambiar} />)
    // T060: la tabla muestra el nombre de quien registró la lectura, no su id.
    expect(await screen.findByText('Ana Planificadora')).toBeInTheDocument()
    expect(screen.queryByText('Usuario n.º 2')).not.toBeInTheDocument()
    const cargas = vi.mocked(api.lecturas).mock.calls.length
    await userEvent.type(screen.getByLabelText('Nueva lectura (h)'), '5300')
    await userEvent.click(screen.getByRole('button', { name: /registrar lectura/i }))
    expect(api.registrarLectura).toHaveBeenCalledWith(4, 5300)
    expect(await screen.findByText('Lectura registrada: 5300 h.')).toBeInTheDocument()
    expect(alCambiar).toHaveBeenCalled()
    // Espera a la recarga de la tabla que lanza el registro (última actualización de la prueba).
    await waitFor(() => expect(api.lecturas).toHaveBeenCalledTimes(cargas + 1))
    await waitFor(() => expect(screen.getByLabelText('Nueva lectura (h)')).toHaveValue(''))
  })

  it('HU-02-CA6: una lectura inferior muestra el rechazo del servidor', async () => {
    vi.mocked(api.registrarLectura).mockRejectedValue(
      new ErrorApi({ estado: 400, codigo: 'VALIDACION', mensaje: 'El contador no puede disminuir.' }),
    )
    render(<LecturasActivo activo={ACTIVO} rol="PLANIFICADOR" />)
    await screen.findByText('Ana Planificadora')
    await userEvent.type(screen.getByLabelText('Nueva lectura (h)'), '5100')
    await userEvent.click(screen.getByRole('button', { name: /registrar lectura/i }))
    expect(await screen.findByText('El contador no puede disminuir.')).toBeInTheDocument()
  })

  it('HU-02-CA22: no aparece para el administrador ni para el responsable de fiabilidad', () => {
    const { container, rerender } = render(<LecturasActivo activo={ACTIVO} rol="ADMIN_DATOS_MAESTROS" />)
    expect(container).toBeEmptyDOMElement()
    rerender(<LecturasActivo activo={ACTIVO} rol="RESPONSABLE_FIABILIDAD" />)
    expect(container).toBeEmptyDOMElement()
    expect(api.lecturas).not.toHaveBeenCalled()
  })

  it('con el activo de baja no se pueden registrar lecturas', async () => {
    render(<LecturasActivo activo={{ ...ACTIVO, estado: 'DE_BAJA' }} rol="TECNICO" />)
    expect(await screen.findByText(/no admite lecturas nuevas/)).toBeInTheDocument()
    expect(screen.queryByLabelText('Nueva lectura (h)')).not.toBeInTheDocument()
    // La tabla de lecturas se sigue cargando: se espera a que termine antes de acabar.
    expect(await screen.findByText('Ana Planificadora')).toBeInTheDocument()
  })
})
