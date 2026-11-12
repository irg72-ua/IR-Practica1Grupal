import './entornoPruebas.js'
import { render, screen } from '@testing-library/react'
import { vi } from 'vitest'
import DetalleIntervencion from './DetalleIntervencion.jsx'
import * as api from '../../api/historico.js'

vi.mock('../../api/historico.js')

const BASE = {
  ordenId: 10,
  tipo: 'PREVENTIVA',
  estado: 'COMPLETADA',
  fechaIntervencion: '2026-10-16T09:45:00',
  tecnicoNombre: 'Ana López',
  minutosEmpleados: 95,
  origen: { planId: 1, descripcionPlan: 'Revisión mensual' },
  motivoCancelacion: null,
  descripcion: 'Revisión mensual',
  inicio: '2026-10-16T08:00:00',
  fin: '2026-10-16T09:45:00',
  observaciones: 'Presión de trabajo correcta.',
  puntos: [
    { posicion: 1, texto: 'Revisar nivel de aceite', critico: false, resultado: 'HECHO', observacion: null },
    { posicion: 2, texto: 'Comprobar presión', critico: true, resultado: 'HECHO', observacion: null },
    { posicion: 3, texto: 'Limpiar la zona', critico: false, resultado: 'NO_APLICA', observacion: 'Zona ya limpia' },
  ],
  consumos: [{ id: 5, repuesto: { id: 2, codigo: 'FLT-ACE', nombre: 'Filtro de aceite', unidadMedida: 'ud' }, cantidad: 1 }],
  averia: null,
}

describe('Detalle de una intervención', () => {
  it('HU-07-CA6: muestra el resultado de cada punto, los consumos, las observaciones y las horas', async () => {
    vi.mocked(api.detalle).mockResolvedValue(BASE)
    render(<DetalleIntervencion ordenId={10} alCerrar={vi.fn()} />)
    expect(await screen.findByText('Presión de trabajo correcta.')).toBeInTheDocument()
    expect(screen.getAllByText('Hecho')).toHaveLength(2)
    expect(screen.getByText('No aplica')).toBeInTheDocument()
    expect(screen.getByText('Zona ya limpia')).toBeInTheDocument()
    expect(screen.getByLabelText('Punto crítico')).toBeInTheDocument()
    expect(screen.getByText('FLT-ACE')).toBeInTheDocument()
    expect(screen.getByText('1 ud')).toBeInTheDocument()
    expect(screen.getByText('16/10/2026 08:00')).toBeInTheDocument()
    expect(screen.getByText('1 h 35 min')).toBeInTheDocument()
    expect(api.detalle).toHaveBeenCalledWith(10)
  })

  it('HU-07-CA7: una correctiva muestra la avería de origen con gravedad, descripción, detección y resolución', async () => {
    vi.mocked(api.detalle).mockResolvedValue({
      ...BASE,
      ordenId: 30,
      tipo: 'CORRECTIVA',
      origen: { averiaId: 3, gravedad: 'CRITICA' },
      averia: {
        descripcion: 'La prensa no alcanza la presión',
        gravedad: 'CRITICA',
        fechaDeteccion: '2026-10-23T07:00:00',
        fechaResolucion: '2026-10-23T13:00:00',
      },
    })
    render(<DetalleIntervencion ordenId={30} alCerrar={vi.fn()} />)
    expect(await screen.findByText('Avería de origen')).toBeInTheDocument()
    expect(screen.getByText('Gravedad Crítica')).toBeInTheDocument()
    expect(screen.getByText('La prensa no alcanza la presión')).toBeInTheDocument()
    expect(screen.getByText('Detectada: 23/10/2026 07:00')).toBeInTheDocument()
    expect(screen.getByText('Resuelta: 23/10/2026 13:00')).toBeInTheDocument()
  })

  it('HU-07-CA21: una cancelada muestra fecha y motivo de la cancelación, sin checklist ni consumos', async () => {
    vi.mocked(api.detalle).mockResolvedValue({
      ...BASE,
      ordenId: 20,
      estado: 'CANCELADA',
      tecnicoNombre: null,
      minutosEmpleados: null,
      motivoCancelacion: 'Duplicada por error',
      inicio: null,
      fin: null,
      observaciones: null,
      puntos: [],
      consumos: [],
    })
    render(<DetalleIntervencion ordenId={20} alCerrar={vi.fn()} />)
    expect(await screen.findByText('Duplicada por error')).toBeInTheDocument()
    expect(screen.getByText('Cancelada el')).toBeInTheDocument()
    expect(screen.getByText('Sin técnico')).toBeInTheDocument()
    expect(screen.queryByText('Checklist')).not.toBeInTheDocument()
    expect(screen.queryByText('Repuestos consumidos')).not.toBeInTheDocument()
  })
})
