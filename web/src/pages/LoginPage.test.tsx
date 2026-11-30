import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import i18n from '@/i18n'
import { ApiError } from '@/lib/http'
import { renderWithProviders } from '@/test/utils'
import { LoginPage } from './LoginPage'

describe('LoginPage', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  it('valide les champs avant d’appeler l’API', async () => {
    const { auth } = renderWithProviders(<LoginPage />, { route: '/login' })

    await userEvent.click(screen.getByRole('button', { name: 'Se connecter' }))

    expect(await screen.findAllByText('Champ obligatoire')).toHaveLength(2)
    expect(auth.login).not.toHaveBeenCalled()
  })

  it('transmet e-mail et mot de passe à login()', async () => {
    const login = vi.fn().mockResolvedValue(undefined)
    renderWithProviders(<LoginPage />, { route: '/login', auth: { login } })

    await userEvent.type(screen.getByLabelText('Adresse e-mail'), 'hamza.ouazzani@atlas-demo.test')
    await userEvent.type(screen.getByLabelText('Mot de passe'), 'Demo@2026!')
    await userEvent.click(screen.getByRole('button', { name: 'Se connecter' }))

    await waitFor(() => expect(login).toHaveBeenCalledWith('hamza.ouazzani@atlas-demo.test', 'Demo@2026!'))
  })

  it('affiche le message traduit du code d’erreur de l’API', async () => {
    const login = vi.fn().mockRejectedValue(new ApiError(401, 'INVALID_CREDENTIALS', 'Invalid email or password'))
    renderWithProviders(<LoginPage />, { route: '/login', auth: { login } })

    await userEvent.type(screen.getByLabelText('Adresse e-mail'), 'x@atlas-demo.test')
    await userEvent.type(screen.getByLabelText('Mot de passe'), 'mauvais')
    await userEvent.click(screen.getByRole('button', { name: 'Se connecter' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('E-mail ou mot de passe incorrect.')
  })
})
