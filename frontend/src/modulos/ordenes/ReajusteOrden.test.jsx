import './entornoPruebas.js'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import dayjs from 'dayjs'
import ReajusteOrden from './ReajusteOrden.jsx'
import * as api from '../../api/ordenes.js'
import { ErrorApi } from '../../api/cliente.js'
import { HOY, carga, orden } from './datosPrueba.js'
import { cambiosDeReajuste, fechaNoValida } from './utilidades.js'

vi.mock('../../api/ordenes.js')

function abrir(datosOrden = {}, props = {}) {
  vi.mocked(api.carga).mockResolvedValue([carga(10, 'Ana López', 25), carga(11, 'Bruno Martín', 95)])
  const alGuardar = vi.fn()
  render(<ReajusteOrden orden={orden(datosOrden)} abierto hoy={HOY} alGuardar={alGuardar} {...props} />)
  return alGuardar
}

const guardar = () => userEvent.click(screen.getByRole('button', { name: 'Guardar' }))

describe('Reajuste de una orden', () => {
  beforeEach(() => vi.resetAllMocks())

  it('HU-03-CA10: no se pueden elegir fechas anteriores a hoy ni posteriores a hoy + 365 días', () => {
    expect(fechaNoValida(dayjs('2026-11-10'), HOY)).toBe(true)
    expect(fechaNoValida(dayjs('2026-11-11'), HOY)).toBe(false)
    expect(fechaNoValida(dayjs('2027-11-11'), HOY)).toBe(false)
    expect(fechaNoValida(dayjs('2027-11-12'), HOY)).toBe(true)
  })

  it('HU-03-CA7: al guardar solo se envían los campos cambiados y se avisa a la página', async () => {
    vi.mocked(api.reajustar).mockResolvedValue({ id: 1, avisos: [] })
    const alGuardar = abrir()
    await screen.findByDisplayValue('2,00').catch(() => screen.findByDisplayValue('2.00'))

    const duracion = screen.getByLabelText('Duración')
    await userEvent.clear(duracion)
    await userEvent.type(duracion, '5')
    await guardar()

    await waitFor(() => expect(api.reajustar).toHaveBeenCalledWith(1, { duracionEstimadaHoras: 5 }))
    expect(alGuardar).toHaveBeenCalled()
    expect(cambiosDeReajuste(orden(), { fechaProgramada: dayjs('2026-11-12'), tecnicoId: 11, duracionEstimadaHoras: 2 }))
      .toEqual({ tecnicoId: 11 })
  })

  it('HU-03-CA9: los avisos de sobrecarga del backend se muestran como notificación', async () => {
    vi.mocked(api.reajustar).mockResolvedValue({ id: 1, avisos: ['Ana López queda al 110 % de su capacidad.'] })
    abrir()
    const duracion = await screen.findByLabelText('Duración')
    await userEvent.clear(duracion)
    await userEvent.type(duracion, '8')
    await guardar()

    expect(await screen.findByText('Ana López queda al 110 % de su capacidad.')).toBeInTheDocument()
  })

  it('HU-03-CA18: un 400 con campos se muestra en su campo; la duración no pasa de 40', async () => {
    vi.mocked(api.reajustar).mockRejectedValue(
      new ErrorApi({ estado: 400, codigo: 'VALIDACION', mensaje: 'Hay campos con errores', campos: { tecnicoId: 'No es un técnico activo.' } }),
    )
    abrir()
    const duracion = await screen.findByLabelText('Duración')
    await userEvent.clear(duracion)
    await userEvent.type(duracion, '50')
    await userEvent.tab()
    expect(Number(duracion.value.replace(',', '.'))).toBeLessThanOrEqual(40)
    await guardar()

    expect(await screen.findByText('No es un técnico activo.')).toBeInTheDocument()
  })

  it('El selector de técnico muestra la ocupación de cada uno en la semana elegida', async () => {
    abrir()
    await waitFor(() => expect(api.carga).toHaveBeenCalledWith('2026-11-09'))
    await userEvent.click(screen.getByRole('combobox', { name: 'Técnico' }))
    expect(await screen.findByText('95 %')).toBeInTheDocument()
  })
})
