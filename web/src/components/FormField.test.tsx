import { render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it } from 'vitest'
import i18n from '@/i18n'
import { Input } from './ui/input'
import { FormField } from './FormField'

describe('FormField', () => {
  beforeEach(async () => {
    await i18n.changeLanguage('fr')
  })

  it('relie le libellé au contrôle', () => {
    render(
      <FormField id="code" label="Code" required>
        <Input />
      </FormField>,
    )
    const input = screen.getByLabelText(/Code/)
    expect(input).toHaveAttribute('id', 'code')
    expect(input).toHaveAttribute('aria-required', 'true')
    expect(input).not.toHaveAttribute('aria-invalid')
  })

  it("traduit l'erreur et la décrit pour les lecteurs d'écran", () => {
    render(
      <FormField id="code" label="Code" hint="Unique" error="validation.required">
        <Input />
      </FormField>,
    )
    const input = screen.getByLabelText('Code')
    expect(input).toHaveAttribute('aria-invalid', 'true')
    expect(input).toHaveAccessibleDescription('Unique Champ obligatoire')
    expect(screen.getByText('Champ obligatoire')).toHaveAttribute('id', 'code-error')
  })
})
