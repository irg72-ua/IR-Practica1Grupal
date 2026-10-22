import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { vi } from 'vitest'
import { AuthProvider } from './AuthContext.jsx'
import LoginPage from './LoginPage.jsx'
import { ErrorApi } from '../api/cliente.js'
import * as auth from '../api/auth.js'

vi.mock('../api/auth.js', () => ({
  entrar: vi.fn(),
  salir: vi.fn(),
  yo: vi.fn(),
}))

function pintar() {
  return render(
    <MemoryRouter>
      <AuthProvider>
        <LoginPage />
      </AuthProvider>
    </MemoryRouter>,
  )
}

describe('Inicio de sesión', () => {
  beforeEach(() => {
    vi.mocked(auth.yo).mockRejectedValue(new ErrorApi({ estado: 401, codigo: 'NO_AUTENTICADO', mensaje: 'Debe iniciar sesión' }))
  })

  it('Q7: muestra el formulario en español', async () => {
    pintar()
    expect(await screen.findByLabelText('Usuario')).toBeInTheDocument()
    expect(screen.getByLabelText('Contraseña')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: /entrar/i })).toBeInTheDocument()
  })

  it('Q7: muestra el mensaje del servidor ante 401', async () => {
    vi.mocked(auth.entrar).mockRejectedValue(
      new ErrorApi({ estado: 401, codigo: 'NO_AUTENTICADO', mensaje: 'Usuario o contraseña incorrectos.' }),
    )
    pintar()
    const usuario = userEvent.setup()
    await usuario.type(await screen.findByLabelText('Usuario'), 'tecnico1')
    await usuario.type(screen.getByLabelText('Contraseña'), 'mala')
    await usuario.click(screen.getByRole('button', { name: /entrar/i }))
    expect(await screen.findByText('Usuario o contraseña incorrectos.')).toBeInTheDocument()
  })
})
