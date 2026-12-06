import { act, render, screen } from '@testing-library/react'
import { afterEach, expect, it } from 'vitest'
import i18n from '@/i18n'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { AppDirection } from './AppDirection'

afterEach(async () => {
  await act(() => i18n.changeLanguage('fr'))
})

// Échoue aussi si @radix-ui/react-direction est installé en deux versions (contexte dupliqué).
it('transmet le sens RTL aux onglets Radix en arabe', async () => {
  render(
    <AppDirection>
      <Tabs defaultValue="a">
        <TabsList aria-label="onglets">
          <TabsTrigger value="a">A</TabsTrigger>
        </TabsList>
        <TabsContent value="a">contenu</TabsContent>
      </Tabs>
    </AppDirection>,
  )
  const root = () => screen.getByRole('tablist').closest('[dir]')
  expect(root()).toHaveAttribute('dir', 'ltr')

  await act(() => i18n.changeLanguage('ar'))
  expect(root()).toHaveAttribute('dir', 'rtl')
})
