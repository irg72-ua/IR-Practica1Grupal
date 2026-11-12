import './entornoPruebas.js'
import { render, screen, waitFor } from '@testing-library/react'
import { vi } from 'vitest'
import FichaActivo from './FichaActivo.jsx'
import * as api from '../../api/activos.js'
import * as apiPlanes from '../../api/planes.js'

vi.mock('../../api/activos.js')
vi.mock('../../api/planes.js')

// Enlace «Ver histórico» de la ficha del activo (spec-007, HU-07-CA19). Fichero propio para no
// chocar con ArbolActivosPagina.test.jsx, que cambia en la PR #3 (analyze I1 de spec-007).

const DETALLE = {
  id: 1,
  codigo: 'PRN-01',
  nombre: 'Prensa 250 t',
  tipo: { id: 1, nombre: 'Prensa hidráulica' },
  estado: 'OPERATIVO',
  ubicacion: 'Nave 1',
  planta: { id: 1, nombre: 'Planta Alicante' },
  linea: { id: 1, nombre: 'Estampación' },
  horasUso: 100,
  fechaAlta: '2024-10-29T08:00:00',
  fechaBaja: null,
  repuestos: [],
}

async function abrirFicha(rol) {
  render(<FichaActivo activoId={1} esAdmin={rol === 'ADMIN_DATOS_MAESTROS'} rol={rol} alCerrar={vi.fn()} alCambiar={vi.fn()} />)
  await screen.findByText('Nave 1')
  // Espera a las cargas que lanza la ficha (repuestos del administrador y lecturas de planificador y técnico).
  if (rol === 'ADMIN_DATOS_MAESTROS') await waitFor(() => expect(api.repuestos).toHaveBeenCalled())
  if (rol === 'PLANIFICADOR' || rol === 'TECNICO') expect(await screen.findByText('Sin lecturas registradas')).toBeInTheDocument()
}

describe('Ficha del activo: enlace al histórico', () => {
  beforeEach(() => {
    vi.mocked(api.detalleActivo).mockResolvedValue(DETALLE)
    vi.mocked(api.repuestos).mockResolvedValue([])
    vi.mocked(apiPlanes.lecturas).mockResolvedValue([])
  })

  it.each(['PLANIFICADOR', 'RESPONSABLE_FIABILIDAD'])('HU-07-CA19: el rol %s ve «Ver histórico» con el enlace al activo', async (rol) => {
    await abrirFicha(rol)
    expect(screen.getByRole('link', { name: /ver histórico/i })).toHaveAttribute('href', '/historico?activo=1')
  })

  it.each(['TECNICO', 'ADMIN_DATOS_MAESTROS'])('HU-07-CA19: el rol %s no ve el enlace al histórico', async (rol) => {
    await abrirFicha(rol)
    expect(screen.queryByRole('link', { name: /ver histórico/i })).not.toBeInTheDocument()
  })
})
