import './entornoPruebas.js'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import { useState } from 'react'
import ListaIntervenciones from './ListaIntervenciones.jsx'
import { INTERVENCIONES, pagina } from './datosPrueba.js'

function Lista({ contenido = INTERVENCIONES, conFiltros = false, alAbrir = vi.fn() }) {
  const [vista, setVista] = useState('linea')
  return (
    <ListaIntervenciones
      pagina={pagina(contenido)}
      vista={vista}
      alCambiarVista={setVista}
      alCambiarPagina={vi.fn()}
      alAbrir={alAbrir}
      conFiltros={conFiltros}
    />
  )
}

describe('Lista de intervenciones del histórico', () => {
  it('HU-07-CA1: muestra las intervenciones en el orden recibido con tipo, fecha, técnico y tiempo', () => {
    render(<Lista />)
    const fechas = screen.getAllByText(/\d{2}\/\d{2}\/2026 \d{2}:\d{2}/).map((n) => n.textContent)
    expect(fechas).toEqual(['23/10/2026 13:00', '13/10/2026 10:00', '16/09/2026 11:00'])
    expect(screen.getByText(/Ana López · 5 h/)).toBeInTheDocument()
    expect(screen.getByText(/David Pérez · 1 h 50 min/)).toBeInTheDocument()
    expect(screen.getAllByText('Correctiva')).toHaveLength(1)
  })

  it('HU-07-CA2: la cancelada se marca con su motivo, «Sin técnico» y sin tiempo', () => {
    render(<Lista />)
    expect(screen.getByText('Cancelada')).toBeInTheDocument()
    expect(screen.getByText('Motivo: Duplicada por error')).toBeInTheDocument()
    expect(screen.getByText(/Sin técnico · —/)).toBeInTheDocument()
  })

  it('HU-07-CA4: sin intervenciones muestra un mensaje claro (y otro distinto con filtros)', () => {
    const { rerender } = render(<Lista contenido={[]} />)
    expect(screen.getByText('No hay intervenciones')).toBeInTheDocument()
    rerender(<Lista contenido={[]} conFiltros />)
    expect(screen.getByText('No hay intervenciones en ese periodo')).toBeInTheDocument()
  })

  it('HU-07-CA1: la vista de tabla tiene las mismas intervenciones y al pulsar una se abre su detalle', async () => {
    const alAbrir = vi.fn()
    render(<Lista alAbrir={alAbrir} />)
    await userEvent.click(screen.getByText('Tabla'))
    expect(await screen.findByRole('columnheader', { name: 'Técnico' })).toBeInTheDocument()
    expect(screen.getAllByRole('row')).toHaveLength(4)
    await userEvent.click(screen.getByText('Ana López'))
    expect(alAbrir).toHaveBeenCalledWith(30)
  })
})
