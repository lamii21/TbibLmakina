import { useMemo, useRef, useState, type KeyboardEvent, type ReactNode } from 'react'
import { ChevronRight } from 'lucide-react'
import { cn } from '@/lib/utils'

export interface TreeNodeData {
  id: string
  label: ReactNode
  /** Texte brut du nœud (titre au survol). */
  textValue: string
  icon?: ReactNode
  /** Élément affiché en fin de ligne (badge de statut, compteur...). */
  trailing?: ReactNode
  children?: TreeNodeData[]
}

interface TreeViewProps {
  nodes: TreeNodeData[]
  /** Nom accessible de l'arbre. */
  label: string
  selectedId?: string | null
  onSelect?: (id: string) => void
  defaultExpandedIds?: string[]
  className?: string
}

interface VisibleNode {
  node: TreeNodeData
  level: number
  parentId: string | null
}

/**
 * Arbre accessible (motif WAI-ARIA « tree view ») : flèches haut/bas pour se déplacer,
 * droite/gauche pour déplier/replier (inversées en arabe, RTL), Entrée ou Espace pour
 * sélectionner, Début/Fin. Profondeur illimitée.
 */
export function TreeView({ nodes, label, selectedId, onSelect, defaultExpandedIds = [], className }: TreeViewProps) {
  const [expanded, setExpanded] = useState<Set<string>>(() => new Set(defaultExpandedIds))
  const [focusedId, setFocusedId] = useState<string | null>(null)
  const itemRefs = useRef(new Map<string, HTMLDivElement>())

  const visible = useMemo(() => {
    const result: VisibleNode[] = []
    const walk = (list: TreeNodeData[], level: number, parentId: string | null) => {
      for (const node of list) {
        result.push({ node, level, parentId })
        if (node.children?.length && expanded.has(node.id)) {
          walk(node.children, level + 1, node.id)
        }
      }
    }
    walk(nodes, 1, null)
    return result
  }, [nodes, expanded])

  const tabStop = focusedId && visible.some((v) => v.node.id === focusedId)
    ? focusedId
    : (selectedId && visible.some((v) => v.node.id === selectedId) ? selectedId : visible[0]?.node.id)

  const focus = (id: string | undefined) => {
    if (!id) return
    setFocusedId(id)
    itemRefs.current.get(id)?.focus()
  }

  const toggle = (id: string, open?: boolean) => {
    setExpanded((current) => {
      const next = new Set(current)
      if (open ?? !next.has(id)) next.add(id)
      else next.delete(id)
      return next
    })
  }

  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>, index: number) => {
    const { node, parentId } = visible[index]!
    const hasChildren = !!node.children?.length
    const rtl = getComputedStyle(event.currentTarget).direction === 'rtl'
    const key = rtl && event.key === 'ArrowLeft' ? 'ArrowRight' : rtl && event.key === 'ArrowRight' ? 'ArrowLeft' : event.key
    switch (key) {
      case 'ArrowDown':
        focus(visible[index + 1]?.node.id)
        break
      case 'ArrowUp':
        focus(visible[index - 1]?.node.id)
        break
      case 'Home':
        focus(visible[0]?.node.id)
        break
      case 'End':
        focus(visible[visible.length - 1]?.node.id)
        break
      case 'ArrowRight':
        if (hasChildren && !expanded.has(node.id)) toggle(node.id, true)
        else if (hasChildren) focus(node.children![0]!.id)
        break
      case 'ArrowLeft':
        if (hasChildren && expanded.has(node.id)) toggle(node.id, false)
        else if (parentId) focus(parentId)
        break
      case 'Enter':
      case ' ':
        onSelect?.(node.id)
        break
      default:
        return
    }
    event.preventDefault()
  }

  return (
    <div role="tree" aria-label={label} className={cn('flex flex-col text-sm', className)}>
      {visible.map(({ node, level }, index) => {
        const hasChildren = !!node.children?.length
        const isExpanded = expanded.has(node.id)
        const isSelected = node.id === selectedId
        return (
          <div
            key={node.id}
            ref={(element) => {
              if (element) itemRefs.current.set(node.id, element)
              else itemRefs.current.delete(node.id)
            }}
            role="treeitem"
            aria-level={level}
            aria-expanded={hasChildren ? isExpanded : undefined}
            aria-selected={isSelected}
            tabIndex={node.id === tabStop ? 0 : -1}
            title={node.textValue}
            onKeyDown={(event) => onKeyDown(event, index)}
            onFocus={() => setFocusedId(node.id)}
            onClick={() => onSelect?.(node.id)}
            className={cn(
              'flex cursor-pointer items-center gap-1.5 rounded-md py-1.5 pe-2 outline-none',
              'hover:bg-muted focus-visible:ring-2 focus-visible:ring-ring',
              isSelected && 'bg-primary/10 font-medium text-primary',
            )}
            style={{ paddingInlineStart: `${(level - 1) * 1.25 + 0.25}rem` }}
          >
            {hasChildren ? (
              <button
                type="button"
                tabIndex={-1}
                aria-hidden
                className="rounded p-0.5 hover:bg-muted-foreground/10"
                onClick={(event) => {
                  event.stopPropagation()
                  toggle(node.id)
                }}
              >
                <ChevronRight className={cn('size-4 transition-transform rtl:rotate-180', isExpanded && 'rotate-90 rtl:rotate-90')} />
              </button>
            ) : (
              <span className="inline-block w-5" aria-hidden />
            )}
            {node.icon}
            <span className="min-w-0 flex-1 truncate">{node.label}</span>
            {node.trailing}
          </div>
        )
      })}
    </div>
  )
}
