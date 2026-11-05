import '../activos/entornoPruebas.js'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import FormularioPlan from './FormularioPlan.jsx'
import { ErrorApi } from '../../api/cliente.js'
import * as api from '../../api/planes.js'

vi.mock('../../api/planes.js')

const ACTIVO = { id: 1, codigo: 'PRN-01', nombre: 'Prensa', horasUso: 1960 }

function abrir(alGuardar = vi.fn()) {
  render(<FormularioPlan abierto activo={ACTIVO} plan={null} alCerrar={vi.fn()} alGuardar={alGuardar} />)
}

async function rellenarPlanPorHoras() {
  await userEvent.type(screen.getByLabelText('Descripción'), 'Cambio de aceite')
  await userEvent.click(screen.getByText('Por horas de uso'))
  await userEvent.type(await screen.findByLabelText('Intervalo (horas de uso)'), '500')
  await userEvent.type(screen.getByLabelText('Duración estimada'), '3')
  await userEvent.click(screen.getByRole('button', { name: /guardar/i }))
}

describe('Formulario de plan preventivo', () => {
  it('HU-02-CA1/CA4: la fecha de inicio solo se pide en los planes por tiempo; por horas se anuncia la referencia', async () => {
    abrir()
    expect(await screen.findByLabelText('Fecha de inicio')).toBeInTheDocument()
    await userEvent.click(screen.getByText('Por horas de uso'))
    expect(screen.queryByLabelText('Fecha de inicio')).not.toBeInTheDocument()
    expect(screen.getByText('Se tomarán 1960 h del activo como referencia.')).toBeInTheDocument()
  })

  it('HU-02-CA17: los límites que rechaza el servidor aparecen en su campo', async () => {
    vi.mocked(api.crearPlan).mockRejectedValue(
      new ErrorApi({
        estado: 400,
        codigo: 'VALIDACION',
        mensaje: 'Hay campos con errores; revíselos e inténtelo de nuevo.',
        campos: { intervalo: 'El máximo es 100.000 horas', duracionEstimadaHoras: 'El máximo es 40 horas' },
      }),
    )
    abrir()
    await rellenarPlanPorHoras()
    expect(await screen.findByText('El máximo es 100.000 horas')).toBeInTheDocument()
    expect(screen.getByText('El máximo es 40 horas')).toBeInTheDocument()
    expect(api.crearPlan).toHaveBeenCalledWith(
      expect.objectContaining({ activoId: 1, tipoPeriodicidad: 'HORAS', intervalo: 500, fechaInicio: null }),
    )
  })

  it('HU-02-CA1 (casos límite): tras guardar se muestra el aviso de tipo sin checklist', async () => {
    const alGuardar = vi.fn()
    vi.mocked(api.crearPlan).mockResolvedValue({
      id: 9,
      avisos: ['El tipo «Prensa hidráulica» no tiene checklist: las órdenes de este plan no tendrán comprobaciones.'],
    })
    abrir(alGuardar)
    await rellenarPlanPorHoras()
    expect(await screen.findByText(/no tiene checklist/)).toBeInTheDocument()
    expect(alGuardar).toHaveBeenCalled()
  })
})
