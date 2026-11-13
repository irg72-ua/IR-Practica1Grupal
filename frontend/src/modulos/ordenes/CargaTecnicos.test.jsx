import './entornoPruebas.js'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import CargaTecnicos from './CargaTecnicos.jsx'
import { carga } from './datosPrueba.js'
import { nivelOcupacion } from './utilidades.js'

describe('Carga de los técnicos', () => {
  it('HU-03-CA6: cada técnico aparece con su barra de ocupación y «h / capacidad · n órdenes»', () => {
    render(<CargaTecnicos cargas={[carga(1, 'Ana López', 25, { horasProgramadas: 10, numOrdenes: 3 })]} />)

    const tarjeta = screen.getByTestId('carga-1')
    expect(within(tarjeta).getByText('Ana López')).toBeInTheDocument()
    expect(within(tarjeta).getByText('25 %')).toBeInTheDocument()
    expect(within(tarjeta).getByText('10 h / 40 h · 3 órdenes')).toBeInTheDocument()
  })

  it('HU-03-CA9: verde por debajo del 80 %, naranja de 80 a 100 % y rojo con aviso por encima del 100 %', () => {
    render(
      <CargaTecnicos
        cargas={[carga(1, 'Ana López', 50), carga(2, 'Bruno Martín', 90), carga(3, 'Carla Ruiz', 110)]}
      />,
    )

    expect(screen.getByTestId('carga-1')).toHaveAttribute('data-nivel', 'normal')
    expect(screen.getByTestId('carga-2')).toHaveAttribute('data-nivel', 'alta')
    expect(screen.getByTestId('carga-3')).toHaveAttribute('data-nivel', 'sobrecarga')
    expect(within(screen.getByTestId('carga-3')).getByLabelText('sobrecargado')).toBeInTheDocument()
    expect(within(screen.getByTestId('carga-1')).queryByLabelText('sobrecargado')).toBeNull()
    expect(within(screen.getByTestId('carga-3')).getByText('110 %')).toBeInTheDocument()
    expect([79, 80, 100, 101].map(nivelOcupacion)).toEqual(['normal', 'alta', 'alta', 'sobrecarga'])
  })

  it('Caso límite: la tarjeta «Sin asignar» muestra cuántas hay y al pulsarla activa el filtro', async () => {
    const alFiltrar = vi.fn()
    render(<CargaTecnicos cargas={[]} sinAsignar={2} alFiltrarSinTecnico={alFiltrar} />)

    const tarjeta = screen.getByTestId('carga-sin-asignar')
    expect(within(tarjeta).getByText('2')).toBeInTheDocument()
    await userEvent.click(tarjeta)
    expect(alFiltrar).toHaveBeenCalledWith(true)
    expect(screen.getByText('No hay técnicos activos')).toBeInTheDocument()
  })
})
