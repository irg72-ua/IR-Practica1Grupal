import { cerrarMensajes } from './entornoPruebas.js'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import ArbolActivosPagina from './ArbolActivosPagina.jsx'
import FichaActivo from './FichaActivo.jsx'
import { useAuth } from '../../auth/AuthContext.jsx'
import * as api from '../../api/activos.js'

vi.mock('../../auth/AuthContext.jsx', () => ({ useAuth: vi.fn() }))
vi.mock('../../api/activos.js')

const tipo = { id: 1, nombre: 'Prensa hidráulica' }
const ARBOL = [
  {
    planta: { id: 1, nombre: 'Planta Alicante' },
    lineas: [
      {
        linea: { id: 1, nombre: 'Estampación' },
        activos: [
          { id: 1, codigo: 'PRN-01', nombre: 'Prensa 250 t', tipo, estado: 'OPERATIVO', ubicacion: 'Nave 1' },
          { id: 3, codigo: 'PRN-03', nombre: 'Prensa antigua', tipo, estado: 'DE_BAJA', ubicacion: 'Nave A' },
        ],
      },
    ],
  },
]

const detalle = (estado) => ({
  ...ARBOL[0].lineas[0].activos[estado === 'DE_BAJA' ? 1 : 0],
  planta: { id: 1, nombre: 'Planta Alicante' },
  linea: { id: 1, nombre: 'Estampación' },
  horasUso: 100,
  fechaAlta: '2024-10-29T08:00:00',
  fechaBaja: estado === 'DE_BAJA' ? '2026-07-31T08:00:00' : null,
  repuestos: [{ id: 5, codigo: 'RD-6204', nombre: 'Rodamiento 6204', unidadMedida: 'ud' }],
})

const comoRol = (rol) => vi.mocked(useAuth).mockReturnValue({ usuario: { id: 1, username: 'x', rol } })

// Cierra los avisos de antd antes de que acabe cada prueba (ver entornoPruebas.js).
afterEach(cerrarMensajes)

describe('Árbol de activos', () => {
  beforeEach(() => {
    vi.mocked(api.arbol).mockResolvedValue(ARBOL)
    vi.mocked(api.repuestos).mockResolvedValue([])
  })

  it('HU-01-CA1: muestra planta › línea › activo con tipo y oculta los de baja hasta activar el interruptor', async () => {
    comoRol('ADMIN_DATOS_MAESTROS')
    render(<ArbolActivosPagina />)
    expect(await screen.findByText('Planta Alicante')).toBeInTheDocument()
    expect(screen.getByText('Estampación')).toBeInTheDocument()
    expect(screen.getByText('PRN-01 · Prensa 250 t')).toBeInTheDocument()
    expect(screen.getAllByText('Prensa hidráulica').length).toBeGreaterThan(0)
    expect(screen.queryByText('PRN-03 · Prensa antigua')).not.toBeInTheDocument()

    await userEvent.click(screen.getByRole('switch', { name: 'Mostrar dados de baja' }))
    expect(screen.getByText('PRN-03 · Prensa antigua')).toBeInTheDocument()
    expect(screen.getByText('De baja')).toBeInTheDocument()
  })

  it('HU-01-CA13/CA14: un planificador consulta el árbol sin botones de edición', async () => {
    comoRol('PLANIFICADOR')
    render(<ArbolActivosPagina />)
    expect(await screen.findByText('PRN-01 · Prensa 250 t')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /nuevo activo/i })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: /nueva planta/i })).not.toBeInTheDocument()
  })

  it('FR-001: el administrador renombra una planta y una línea desde el árbol', async () => {
    comoRol('ADMIN_DATOS_MAESTROS')
    vi.mocked(api.renombrarPlanta).mockResolvedValue({ id: 1, nombre: 'Planta Alicante Norte' })
    vi.mocked(api.renombrarLinea).mockResolvedValue({ id: 1, nombre: 'Estampación 2', plantaId: 1 })
    render(<ArbolActivosPagina />)
    await screen.findByText('Planta Alicante')
    await userEvent.click(screen.getAllByRole('button', { name: 'Renombrar' })[0])
    const nombre = await screen.findByDisplayValue('Planta Alicante')
    await userEvent.clear(nombre)
    await userEvent.type(nombre, 'Planta Alicante Norte')
    await userEvent.click(screen.getByRole('button', { name: /guardar/i }))
    await waitFor(() => expect(api.renombrarPlanta).toHaveBeenCalledWith(1, 'Planta Alicante Norte'))

    await userEvent.click(screen.getAllByRole('button', { name: 'Renombrar' })[1])
    const linea = await screen.findByDisplayValue('Estampación')
    await userEvent.clear(linea)
    await userEvent.type(linea, 'Estampación 2')
    const guardar = screen.getAllByRole('button', { name: /guardar/i })
    await userEvent.click(guardar[guardar.length - 1])
    await waitFor(() => expect(api.renombrarLinea).toHaveBeenCalledWith(1, 'Estampación 2'))
    expect(api.crearPlanta).not.toHaveBeenCalled()
  })

  it('FR-001: un planificador no ve «Renombrar»', async () => {
    comoRol('PLANIFICADOR')
    render(<ArbolActivosPagina />)
    await screen.findByText('Planta Alicante')
    expect(screen.queryByRole('button', { name: 'Renombrar' })).not.toBeInTheDocument()
  })

  it('HU-01-CA13: el administrador ve las acciones de alta', async () => {
    comoRol('ADMIN_DATOS_MAESTROS')
    render(<ArbolActivosPagina />)
    expect(await screen.findByRole('button', { name: /nuevo activo/i })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /nueva planta/i })).toBeInTheDocument()
  })
})

describe('Ficha del activo', () => {
  beforeEach(() => {
    vi.mocked(api.repuestos).mockResolvedValue([])
  })

  it('HU-01-CA15/CA16: con un activo de baja solo se ofrece «Reactivar»', async () => {
    vi.mocked(api.detalleActivo).mockResolvedValue(detalle('DE_BAJA'))
    render(<FichaActivo activoId={3} esAdmin alCerrar={vi.fn()} alCambiar={vi.fn()} />)
    expect(await screen.findByRole('button', { name: 'Reactivar' })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Editar' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Retirar' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Quitar' })).not.toBeInTheDocument()
  })

  it('HU-01-CA6: al retirar muestra el resultado y los avisos de órdenes abiertas', async () => {
    vi.mocked(api.detalleActivo).mockResolvedValue(detalle('OPERATIVO'))
    vi.mocked(api.retirarActivo).mockResolvedValue({
      resultado: 'DADO_DE_BAJA',
      avisos: ['El activo queda dado de baja con 2 orden(es) abierta(s), que siguen su curso hasta cerrarse.'],
    })
    const alCambiar = vi.fn()
    render(<FichaActivo activoId={1} esAdmin alCerrar={vi.fn()} alCambiar={alCambiar} />)
    const cargas = vi.mocked(api.detalleActivo).mock.calls.length
    await userEvent.click(await screen.findByRole('button', { name: 'Retirar' }))
    const botones = await screen.findAllByRole('button', { name: 'Retirar' })
    await userEvent.click(botones[botones.length - 1])
    expect(await screen.findByText(/2 orden\(es\) abierta\(s\)/)).toBeInTheDocument()
    expect(api.retirarActivo).toHaveBeenCalledWith(1)
    expect(alCambiar).toHaveBeenCalled()
    // Espera al aviso de éxito y a la recarga de la ficha (última actualización de la prueba).
    expect(await screen.findByText('Activo dado de baja.')).toBeInTheDocument()
    await waitFor(() => expect(api.detalleActivo).toHaveBeenCalledTimes(cargas + 1))
  })

  it('HU-01-CA14: un usuario que no es administrador ve la ficha sin acciones', async () => {
    vi.mocked(api.detalleActivo).mockResolvedValue(detalle('OPERATIVO'))
    render(<FichaActivo activoId={1} esAdmin={false} alCerrar={vi.fn()} alCambiar={vi.fn()} />)
    expect(await screen.findByText('Rodamiento 6204', { exact: false })).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Editar' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Quitar' })).not.toBeInTheDocument()
  })
})
