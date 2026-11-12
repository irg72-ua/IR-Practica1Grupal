import { cerrarMensajes } from './entornoPruebas.js'
import { render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { vi } from 'vitest'
import FormularioActivo from './FormularioActivo.jsx'
import { ErrorApi } from '../../api/cliente.js'
import * as api from '../../api/activos.js'

vi.mock('../../api/activos.js')

const ACTIVO = {
  id: 1,
  codigo: 'PRN-01',
  nombre: 'Prensa 250 t',
  tipo: { id: 1, nombre: 'Prensa hidráulica' },
  linea: { id: 1, nombre: 'Estampación' },
  ubicacion: 'Nave 1',
}

describe('Formulario de activo', () => {
  beforeEach(() => {
    vi.mocked(api.tipos).mockResolvedValue([{ id: 1, nombre: 'Prensa hidráulica', numActivos: 1 }])
    vi.mocked(api.lineas).mockResolvedValue([{ id: 1, nombre: 'Estampación', plantaId: 1 }])
    vi.mocked(api.plantas).mockResolvedValue([{ id: 1, nombre: 'Planta Alicante' }])
  })

  // Cierra los avisos de antd antes de que acabe la prueba (ver entornoPruebas.js).
  afterEach(cerrarMensajes)

  it('HU-01-CA3: sin datos no se envía y marca los campos obligatorios', async () => {
    render(<FormularioActivo abierto activo={null} alCerrar={vi.fn()} alGuardar={vi.fn()} />)
    await userEvent.click(await screen.findByRole('button', { name: /guardar/i }))
    // Espera a que estén los cinco: findAllBy devolvería en cuanto apareciera el primero.
    await waitFor(() => expect(screen.getAllByText(/es obligatori/i)).toHaveLength(5))
    expect(api.crearActivo).not.toHaveBeenCalled()
  })

  it('HU-01-CA4: guarda la edición y muestra el aviso de planes activos', async () => {
    vi.mocked(api.editarActivo).mockResolvedValue({
      ...ACTIVO,
      avisos: ['El activo tiene 2 plan(es) preventivo(s) activo(s): las próximas órdenes usarán el checklist del tipo nuevo.'],
    })
    const alGuardar = vi.fn()
    render(<FormularioActivo abierto activo={ACTIVO} alCerrar={vi.fn()} alGuardar={alGuardar} />)
    const nombre = await screen.findByLabelText('Nombre')
    await userEvent.clear(nombre)
    await userEvent.type(nombre, 'Prensa renovada')
    await userEvent.click(screen.getByRole('button', { name: /guardar/i }))
    expect(await screen.findByText(/2 plan\(es\) preventivo/)).toBeInTheDocument()
    expect(api.editarActivo).toHaveBeenCalledWith(1, expect.objectContaining({ nombre: 'Prensa renovada' }))
    expect(alGuardar).toHaveBeenCalled()
  })

  it('HU-01-CA15: muestra el rechazo del servidor si el activo está de baja', async () => {
    vi.mocked(api.editarActivo).mockRejectedValue(
      new ErrorApi({ estado: 409, codigo: 'CONFLICTO', mensaje: 'El activo está dado de baja: reactívelo antes de modificarlo.' }),
    )
    render(<FormularioActivo abierto activo={ACTIVO} alCerrar={vi.fn()} alGuardar={vi.fn()} />)
    await screen.findByDisplayValue('Prensa 250 t')
    await userEvent.click(screen.getByRole('button', { name: /guardar/i }))
    expect(await screen.findByText(/reactívelo antes de modificarlo/)).toBeInTheDocument()
  })
})
