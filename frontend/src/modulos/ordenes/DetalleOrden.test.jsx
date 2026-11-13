import './entornoPruebas.js'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import DetalleOrden from './DetalleOrden.jsx'
import OrdenesPagina from './OrdenesPagina.jsx'
import * as api from '../../api/ordenes.js'
import { HOY, carga, orden, pagina } from './datosPrueba.js'

vi.mock('../../api/ordenes.js')

const detalle = (datos = {}) => ({
  ...orden(),
  planId: 3,
  motivoCancelacion: null,
  checklist: [
    { posicion: 1, texto: 'Comprobar nivel de aceite hidráulico', critico: true },
    { posicion: 2, texto: 'Limpiar zona de trabajo', critico: false },
  ],
  repuestosActivo: [{ id: 1, codigo: 'ACE-HLP46', nombre: 'Aceite hidráulico', unidadMedida: 'l' }],
  averia: null,
  ...datos,
})

describe('Detalle de una orden', () => {
  beforeEach(() => vi.resetAllMocks())

  it('HU-03-CA1: muestra el checklist copiado con los puntos críticos y los repuestos del activo', async () => {
    vi.mocked(api.detalle).mockResolvedValue(detalle())
    render(<DetalleOrden ordenId={1} />)

    const critico = await screen.findByTestId('punto-1')
    expect(critico).toHaveTextContent('Comprobar nivel de aceite hidráulico')
    expect(within(critico).getByText('Crítico')).toBeInTheDocument()
    expect(within(screen.getByTestId('punto-2')).queryByText('Crítico')).toBeNull()
    expect(screen.getByText('ACE-HLP46 · Aceite hidráulico (l)')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /Reajustar/ })).toBeInTheDocument()
  })

  it('HU-03-CA22: con el activo de baja avisa y solo ofrece cancelar; una correctiva muestra su avería', async () => {
    vi.mocked(api.detalle).mockResolvedValue(
      detalle({
        activoDeBaja: true,
        tipo: 'CORRECTIVA',
        checklist: [],
        averia: { id: 5, descripcion: 'Fuga de aceite', gravedad: 'CRITICA', fechaDeteccion: '2026-11-11T08:00:00', estado: 'ABIERTA' },
      }),
    )
    render(<DetalleOrden ordenId={1} />)

    expect(await screen.findByText('El activo está dado de baja: la orden solo se puede cancelar.')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /Reajustar/ })).toBeNull()
    expect(screen.getByRole('button', { name: /Cancelar/ })).toBeInTheDocument()
    expect(screen.getByText('Avería de gravedad crítica')).toBeInTheDocument()
    expect(screen.getByText('Las correctivas no llevan checklist')).toBeInTheDocument()
  })

  it('Se abre desde el número de la orden en la lista', async () => {
    vi.mocked(api.carga).mockResolvedValue([carga(10, 'Ana López', 25)])
    vi.mocked(api.listar).mockResolvedValue(pagina([orden({ id: 7 })]))
    vi.mocked(api.detalle).mockResolvedValue(detalle({ id: 7 }))
    render(<OrdenesPagina hoy={HOY} />)

    await userEvent.click(await screen.findByRole('button', { name: 'OT-7' }))
    expect(api.detalle).toHaveBeenCalledWith(7)
    expect(await screen.findByTestId('punto-1')).toBeInTheDocument()
  })
})
