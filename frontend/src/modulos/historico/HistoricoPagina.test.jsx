import './entornoPruebas.js'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { vi } from 'vitest'
import HistoricoPagina from './HistoricoPagina.jsx'
import { ErrorApi } from '../../api/cliente.js'
import * as api from '../../api/historico.js'
import { ACTIVO, RESUMEN, historico } from './datosPrueba.js'

vi.mock('../../api/historico.js')

const pagina = (ruta = '/historico?activo=1') =>
  render(
    <MemoryRouter initialEntries={[ruta]}>
      <HistoricoPagina />
    </MemoryRouter>,
  )

describe('Página del histórico', () => {
  beforeEach(() => {
    vi.mocked(api.historico).mockResolvedValue(historico())
    vi.mocked(api.resumen).mockResolvedValue(RESUMEN)
    vi.mocked(api.buscarActivos).mockResolvedValue([])
  })

  it('HU-07-CA17: el buscador incluye los activos de baja marcados «De baja» y al elegir uno se abre su histórico', async () => {
    vi.mocked(api.buscarActivos).mockResolvedValue([
      { id: 1, codigo: 'PRN-01', nombre: 'Prensa 250 t', estado: 'OPERATIVO' },
      { id: 8, codigo: 'PRN-03', nombre: 'Prensa antigua', estado: 'DE_BAJA' },
    ])
    vi.mocked(api.historico).mockResolvedValue(
      historico({ activo: { ...ACTIVO, id: 8, codigo: 'PRN-03', nombre: 'Prensa antigua', estado: 'DE_BAJA' } }),
    )
    pagina('/historico')
    expect(screen.getByText('Busque un activo para ver su histórico')).toBeInTheDocument()
    await userEvent.type(screen.getByLabelText('Buscar activo'), 'PRN')
    expect(await screen.findByText('PRN-03 · Prensa antigua')).toBeInTheDocument()
    expect(api.buscarActivos).toHaveBeenLastCalledWith('PRN')
    expect(screen.getByText('De baja')).toBeInTheDocument()
    expect(screen.getByText('Operativo')).toBeInTheDocument()
    await userEvent.click(screen.getByText('PRN-03 · Prensa antigua'))
    await waitFor(() => expect(api.historico).toHaveBeenCalledWith('8', expect.objectContaining({ pagina: 0 })))
    expect(await screen.findByText('Intervenciones')).toBeInTheDocument()
    expect(screen.queryByText('Busque un activo para ver su histórico')).not.toBeInTheDocument()
  })

  it('HU-07-CA19: con ?activo= en la URL carga la cabecera, el resumen y las intervenciones de ese activo', async () => {
    pagina()
    expect(await screen.findByText('PRN-01 · Prensa hidráulica 250 t')).toBeInTheDocument()
    expect(screen.getByText('Planta Alicante › Estampación')).toBeInTheDocument()
    expect(screen.getByText('Operativo')).toBeInTheDocument()
    expect(screen.getByText('Crítica: 1')).toBeInTheDocument()
    expect(screen.getByText('7 l')).toBeInTheDocument()
    expect(screen.getByText('Motivo: Duplicada por error')).toBeInTheDocument()
    expect(api.historico).toHaveBeenCalledWith('1', { tipo: '', desde: undefined, hasta: undefined, pagina: 0, tamano: 10 })
  })

  it('HU-07-CA5: un activo de baja muestra la marca y su fecha de baja, con el histórico completo', async () => {
    vi.mocked(api.historico).mockResolvedValue(
      historico({ activo: { ...ACTIVO, estado: 'DE_BAJA', fechaBaja: '2026-08-14T00:00:00' } }),
    )
    pagina()
    expect(await screen.findByText('De baja')).toBeInTheDocument()
    expect(screen.getByText('14/08/2026')).toBeInTheDocument()
    expect(screen.getByText('Motivo: Duplicada por error')).toBeInTheDocument()
  })

  it('HU-07-CA20: muestra las averías abiertas del activo con su gravedad y el estado de su orden', async () => {
    vi.mocked(api.historico).mockResolvedValue(
      historico({
        averiasAbiertas: [
          {
            id: 5,
            descripcion: 'El compresor se detiene por sobretemperatura',
            gravedad: 'CRITICA',
            fechaDeteccion: '2026-11-12T07:00:00',
            estado: 'ABIERTA',
            ordenCorrectiva: { id: 9, estado: 'PENDIENTE', prioridad: 'CRITICA' },
          },
        ],
      }),
    )
    pagina()
    expect(await screen.findByText('Averías abiertas (1)')).toBeInTheDocument()
    expect(screen.getByText('El compresor se detiene por sobretemperatura')).toBeInTheDocument()
    expect(screen.getByText('Orden pendiente')).toBeInTheDocument()
  })

  it('HU-07-CA8 y CA11: el filtro «Correctivas» pide la lista y el resumen solo de correctivas', async () => {
    pagina()
    await screen.findByText('PRN-01 · Prensa hidráulica 250 t')
    vi.mocked(api.resumen).mockResolvedValue({ ...RESUMEN, numPreventivas: 0 })
    await userEvent.click(screen.getByText('Correctivas'))
    await waitFor(() =>
      expect(api.historico).toHaveBeenLastCalledWith('1', expect.objectContaining({ tipo: 'CORRECTIVA', pagina: 0 })),
    )
    expect(api.resumen).toHaveBeenLastCalledWith('1', expect.objectContaining({ tipo: 'CORRECTIVA' }))
    await waitFor(() =>
      expect(screen.getByText('Preventivas completadas').closest('.ant-statistic')).toHaveTextContent('Preventivas completadas0'),
    )
  })

  it('HU-07-CA10: si el servidor rechaza el rango, muestra el motivo', async () => {
    vi.mocked(api.historico).mockRejectedValue(
      new ErrorApi({
        estado: 400,
        codigo: 'VALIDACION',
        mensaje: 'El rango de fechas no es válido: la fecha de inicio es posterior a la de fin.',
        campos: { desde: '…' },
      }),
    )
    pagina()
    expect(await screen.findByText(/El rango de fechas no es válido/)).toBeInTheDocument()
    expect(screen.getByText('Revise los filtros.')).toBeInTheDocument()
  })

  it('HU-07-CA18: un activo inexistente muestra que no existe', async () => {
    vi.mocked(api.historico).mockRejectedValue(new ErrorApi({ estado: 404, codigo: 'NO_ENCONTRADO', mensaje: 'El activo no existe.' }))
    pagina('/historico?activo=999')
    expect(await screen.findByText('El activo no existe.')).toBeInTheDocument()
    expect(screen.queryByText('Intervenciones')).not.toBeInTheDocument()
  })
})
