import { render, screen, within } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { vi } from 'vitest'
import Layout from './Layout.jsx'
import { useAuth } from '../auth/AuthContext.jsx'

vi.mock('../auth/AuthContext.jsx', () => ({ useAuth: vi.fn() }))

const ESPERADO = {
  TECNICO: ['Activos', 'Mis órdenes', 'Reportar avería', 'Mis averías'],
  PLANIFICADOR: ['Activos', 'Planes', 'Checklists', 'Órdenes y carga', 'Reportar avería', 'Avisos', 'Histórico', 'Indicadores'],
  RESPONSABLE_FIABILIDAD: ['Activos', 'Histórico', 'Indicadores'],
  ADMIN_DATOS_MAESTROS: ['Activos', 'Tipos de activo', 'Repuestos'],
}

describe('Menú por rol', () => {
  it.each(Object.entries(ESPERADO))('Q8/Q9: el rol %s ve exactamente sus opciones', (rol, opciones) => {
    vi.mocked(useAuth).mockReturnValue({
      usuario: { id: 1, username: 'prueba', nombreCompleto: 'Persona de Prueba', rol },
      salir: vi.fn(),
    })
    render(
      <MemoryRouter>
        <Layout />
      </MemoryRouter>,
    )
    const menu = screen.getByRole('menu')
    const visibles = within(menu).getAllByRole('menuitem').map((elemento) => elemento.textContent)
    expect(visibles).toEqual(opciones)
  })
})
