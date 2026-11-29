// Lance Vitest depuis le chemin canonique du projet.
// Sous Windows, un terminal ouvert sur « c:\... » (minuscule, cas de VS Code)
// fait charger Vitest deux fois (C:/ et c:/) et tous les tests échouent avec
// « Vitest failed to find the current suite ». realpath.native rétablit la casse.
import { spawnSync } from 'node:child_process'
import { realpathSync } from 'node:fs'
import { join } from 'node:path'

const cwd = realpathSync.native(process.cwd())
const vitestBin = join(cwd, 'node_modules', 'vitest', 'vitest.mjs')
const result = spawnSync(process.execPath, [vitestBin, ...process.argv.slice(2)], { cwd, stdio: 'inherit' })
process.exit(result.status ?? 1)
