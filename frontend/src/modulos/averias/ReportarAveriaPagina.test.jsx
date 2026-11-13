import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import ReportarAveriaPagina from './ReportarAveriaPagina.jsx'
import { activosReportables, reportarAveria } from '../../api/averias.js'
import { ErrorApi } from '../../api/cliente.js'
import { useAuth } from '../../auth/AuthContext.jsx'

vi.mock('../../api/averias.js', () => ({ activosReportables: vi.fn(), reportarAveria: vi.fn(), misAverias: vi.fn() }))
vi.mock('../../auth/AuthContext.jsx', () => ({ useAuth: vi.fn() }))

const ACTIVOS = [
  { id: 7, codigo: 'CNV-01', nombre: 'Cinta de transporte', ubicacion: 'Nave 2', estado: 'OPERATIVO' },
  { id: 8, codigo: 'PRN-01', nombre: 'Prensa hidráulica', ubicacion: 'Nave 1', estado: 'EN_AVERIA' },
]

const RESPUESTA = {
  id: 40,
  activo: { id: 7, codigo: 'CNV-01', nombre: 'Cinta de transporte' },
  descripcion: 'Correa rota',
  gravedad: 'MEDIA',
  fechaDeteccion: '2026-03-10T10:00:00',
  estado: 'ABIERTA',
  ordenCorrectiva: { id: 91, estado: 'PENDIENTE', prioridad: 'MEDIA' },
  avisos: [],
}

const montar = () =>
  render(
    <MemoryRouter>
      <ReportarAveriaPagina />
    </MemoryRouter>,
  )

const rellenar = async (user, { activo = 'CNV-01', gravedad, descripcion = 'Correa rota' } = {}) => {
  await user.click(screen.getByRole('combobox'))
  await user.click(await screen.findByText(new RegExp(`^${activo} —`)))
  if (gravedad) await user.click(screen.getByText(gravedad))
  if (descripcion) await user.type(screen.getByLabelText('Descripción'), descripcion)
}

describe('Reportar avería (HU-06)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    useAuth.mockReturnValue({ usuario: { rol: 'TECNICO' } })
    activosReportables.mockResolvedValue(ACTIVOS)
  })

  it('HU-06-CA5: solo se ofrecen los activos no dados de baja que devuelve el servidor', async () => {
    const user = userEvent.setup()
    montar()
    await user.click(screen.getByRole('combobox'))
    expect(await screen.findByText('CNV-01 — Cinta de transporte (Nave 2)')).toBeInTheDocument()
    expect(activosReportables).toHaveBeenCalled()
  })

  it('HU-06-CA1/CA2: al reportar se muestra la avería registrada y su orden correctiva', async () => {
    const user = userEvent.setup()
    reportarAveria.mockResolvedValue(RESPUESTA)
    montar()

    await rellenar(user)
    await user.click(screen.getByRole('button', { name: 'Reportar avería' }))

    await waitFor(() =>
      expect(reportarAveria).toHaveBeenCalledWith({
        activoId: 7,
        gravedad: 'MEDIA',
        descripcion: 'Correa rota',
        fechaDeteccion: undefined,
      }),
    )
    expect(await screen.findByText('Avería registrada')).toBeInTheDocument()
    expect(screen.getByText(/orden correctiva #91 \(prioridad media, pendiente de asignar\)/)).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Ver mis averías' })).toBeInTheDocument()
  })

  it('HU-06-CA3: sin activo ni descripción no se envía y se indica qué falta', async () => {
    const user = userEvent.setup()
    montar()

    await user.click(screen.getByRole('button', { name: 'Reportar avería' }))

    expect(await screen.findByText('Elija el activo averiado')).toBeInTheDocument()
    expect(screen.getByText('Describa la avería')).toBeInTheDocument()
    expect(reportarAveria).not.toHaveBeenCalled()
  })

  it('HU-06-CA4: si el servidor rechaza la fecha, el error aparece en el campo', async () => {
    const user = userEvent.setup()
    reportarAveria.mockRejectedValue(
      new ErrorApi({
        estado: 400,
        codigo: 'VALIDACION',
        mensaje: 'La fecha de detección no puede ser futura.',
        campos: { fechaDeteccion: 'Indique una fecha y hora que no sea posterior a la actual.' },
      }),
    )
    montar()

    await rellenar(user)
    await user.click(screen.getByRole('button', { name: 'Reportar avería' }))

    expect(await screen.findByText('Indique una fecha y hora que no sea posterior a la actual.')).toBeInTheDocument()
  })

  it('HU-06-CA6: una crítica avisa de que se ha enviado el aviso urgente', async () => {
    const user = userEvent.setup()
    reportarAveria.mockResolvedValue({
      ...RESPUESTA,
      gravedad: 'CRITICA',
      ordenCorrectiva: { id: 92, estado: 'PENDIENTE', prioridad: 'CRITICA' },
    })
    montar()

    await rellenar(user, { gravedad: 'Crítica' })
    await user.click(screen.getByRole('button', { name: 'Reportar avería' }))

    await waitFor(() => expect(reportarAveria).toHaveBeenCalledWith(expect.objectContaining({ gravedad: 'CRITICA' })))
    expect(await screen.findByText('Avería crítica: se ha enviado un aviso urgente a los planificadores.')).toBeInTheDocument()
  })

  it('Caso límite: si el activo ya tenía otra avería abierta se muestra el aviso del servidor', async () => {
    const user = userEvent.setup()
    reportarAveria.mockResolvedValue({ ...RESPUESTA, avisos: ['El activo ya tenía otra avería abierta; se registra igualmente.'] })
    montar()

    await rellenar(user, { activo: 'PRN-01' })
    await user.click(screen.getByRole('button', { name: 'Reportar avería' }))

    expect(await screen.findByText('El activo ya tenía otra avería abierta; se registra igualmente.')).toBeInTheDocument()
  })

  it('HU-06-CA5: el 409 por activo de baja se muestra al usuario', async () => {
    const user = userEvent.setup()
    reportarAveria.mockRejectedValue(
      new ErrorApi({ estado: 409, codigo: 'CONFLICTO', mensaje: 'El activo CNV-01 está dado de baja.' }),
    )
    montar()

    await rellenar(user)
    await user.click(screen.getByRole('button', { name: 'Reportar avería' }))

    expect(await screen.findByText('El activo CNV-01 está dado de baja.')).toBeInTheDocument()
  })
})
