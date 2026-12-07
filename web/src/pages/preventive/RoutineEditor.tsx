import {
  DndContext,
  KeyboardSensor,
  PointerSensor,
  closestCenter,
  useSensor,
  useSensors,
  type DragEndEvent,
} from '@dnd-kit/core'
import {
  SortableContext,
  sortableKeyboardCoordinates,
  useSortable,
  verticalListSortingStrategy,
} from '@dnd-kit/sortable'
import { CSS } from '@dnd-kit/utilities'
import { ArrowDown, ArrowUp, GripVertical, Plus, Trash2 } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { NativeSelect } from '@/components/ui/native-select'
import { uuidV7 } from '@/lib/uuid'
import { moveItem, type PlanFormErrors, type RoutineStep } from '@/lib/preventive'
import { TASK_TYPES, type TaskType } from '@/lib/types'
import { cn } from '@/lib/utils'

interface RoutineEditorProps {
  steps: RoutineStep[]
  onChange: (steps: RoutineStep[]) => void
  errors: PlanFormErrors
}

/**
 * Éditeur de gamme opératoire (EF-23) : étapes à cocher, mesures avec seuils, photos. L'ordre se
 * change au glisser-déposer (souris, tactile, clavier : Espace puis flèches) ou avec les boutons
 * monter / descendre ; la position envoyée à l'API est l'ordre de la liste.
 */
export function RoutineEditor({ steps, onChange, errors }: RoutineEditorProps) {
  const { t } = useTranslation()
  const sensors = useSensors(
    useSensor(PointerSensor, { activationConstraint: { distance: 6 } }),
    useSensor(KeyboardSensor, { coordinateGetter: sortableKeyboardCoordinates }),
  )

  const update = (index: number, patch: Partial<RoutineStep>) =>
    onChange(steps.map((step, i) => (i === index ? { ...step, ...patch } : step)))
  const add = (type: TaskType) =>
    onChange([...steps, { key: uuidV7(), type, label: '', unit: '', minValue: '', maxValue: '' }])
  const onDragEnd = ({ active, over }: DragEndEvent) => {
    if (!over || active.id === over.id) return
    const from = steps.findIndex((s) => s.key === active.id)
    const to = steps.findIndex((s) => s.key === over.id)
    onChange(moveItem(steps, from, to))
  }

  return (
    <div className="flex flex-col gap-3">
      {steps.length === 0 && <p className="text-sm text-muted-foreground">{t('preventive.routine.empty')}</p>}
      <DndContext
        sensors={sensors}
        collisionDetection={closestCenter}
        onDragEnd={onDragEnd}
        accessibility={{
          screenReaderInstructions: { draggable: t('preventive.routine.dragInstructions') },
          announcements: {
            onDragStart: ({ active }) => t('preventive.routine.dragStart', { position: indexOf(steps, active.id) + 1 }),
            onDragOver: ({ over }) =>
              over ? t('preventive.routine.dragOver', { position: indexOf(steps, over.id) + 1 }) : undefined,
            onDragEnd: ({ over }) =>
              over ? t('preventive.routine.dragEnd', { position: indexOf(steps, over.id) + 1 }) : undefined,
            onDragCancel: () => t('preventive.routine.dragCancel'),
          },
        }}
      >
        <SortableContext items={steps.map((s) => s.key)} strategy={verticalListSortingStrategy}>
          <ol className="flex flex-col gap-2" aria-label={t('preventive.sections.routine')}>
            {steps.map((step, index) => (
              <SortableStep
                key={step.key}
                step={step}
                index={index}
                count={steps.length}
                errors={errors}
                onChange={(patch) => update(index, patch)}
                onMove={(to) => onChange(moveItem(steps, index, to))}
                onRemove={() => onChange(steps.filter((_, i) => i !== index))}
              />
            ))}
          </ol>
        </SortableContext>
      </DndContext>
      <div className="flex flex-wrap gap-2">
        {TASK_TYPES.map((type) => (
          <Button key={type} type="button" variant="outline" size="sm" onClick={() => add(type)}>
            <Plus className="size-4" aria-hidden />
            {t(`preventive.routine.add.${type}`)}
          </Button>
        ))}
      </div>
    </div>
  )
}

function indexOf(steps: RoutineStep[], id: string | number) {
  return steps.findIndex((s) => s.key === id)
}

interface SortableStepProps {
  step: RoutineStep
  index: number
  count: number
  errors: PlanFormErrors
  onChange: (patch: Partial<RoutineStep>) => void
  onMove: (to: number) => void
  onRemove: () => void
}

function SortableStep({ step, index, count, errors, onChange, onMove, onRemove }: SortableStepProps) {
  const { t } = useTranslation()
  const { attributes, listeners, setNodeRef, setActivatorNodeRef, transform, transition, isDragging } = useSortable({
    id: step.key,
  })
  const position = index + 1
  const fieldError = (field: string) => errors[`tasks.${index}.${field}`]
  const errorText = (field: string) => {
    const key = fieldError(field)
    return key ? (
      <p id={`step-${step.key}-${field}-error`} className="text-xs text-destructive">
        {t(key)}
      </p>
    ) : null
  }

  return (
    <li
      ref={setNodeRef}
      style={{ transform: CSS.Transform.toString(transform), transition }}
      className={cn('flex gap-2 rounded-md border bg-card p-3', isDragging && 'relative z-10 shadow-lg')}
    >
      <div className="flex flex-col items-center gap-1">
        <button
          type="button"
          ref={setActivatorNodeRef}
          className="cursor-grab rounded p-1 text-muted-foreground hover:bg-muted focus-visible:ring-2 focus-visible:ring-ring active:cursor-grabbing"
          aria-label={t('preventive.routine.drag', { position })}
          {...attributes}
          {...listeners}
        >
          <GripVertical className="size-4" aria-hidden />
        </button>
        <span className="text-xs font-medium text-muted-foreground">{position}</span>
      </div>
      <div className="grid flex-1 gap-2 sm:grid-cols-[10rem_1fr]">
        <NativeSelect
          aria-label={t('preventive.routine.type', { position })}
          value={step.type}
          onChange={(event) => {
            const type = event.target.value as TaskType
            onChange(type === 'MEASURE' ? { type } : { type, unit: '', minValue: '', maxValue: '' })
          }}
        >
          {TASK_TYPES.map((type) => (
            <option key={type} value={type}>
              {t(`preventive.taskType.${type}`)}
            </option>
          ))}
        </NativeSelect>
        <div className="flex flex-col gap-1">
          <Input
            aria-label={t('preventive.routine.label', { position })}
            placeholder={t(`preventive.routine.placeholder.${step.type}`)}
            maxLength={300}
            value={step.label}
            aria-invalid={fieldError('label') ? true : undefined}
            aria-describedby={fieldError('label') ? `step-${step.key}-label-error` : undefined}
            onChange={(event) => onChange({ label: event.target.value })}
          />
          {errorText('label')}
        </div>
        {step.type === 'MEASURE' && (
          <div className="grid grid-cols-3 gap-2 sm:col-start-2">
            {(['minValue', 'maxValue'] as const).map((field) => (
              <div key={field} className="flex flex-col gap-1">
                <Input
                  aria-label={t(`preventive.routine.${field}`, { position })}
                  placeholder={t(`preventive.routine.${field}Short`)}
                  inputMode="decimal"
                  dir="ltr"
                  value={step[field]}
                  aria-invalid={fieldError(field) ? true : undefined}
                  aria-describedby={fieldError(field) ? `step-${step.key}-${field}-error` : undefined}
                  onChange={(event) => onChange({ [field]: event.target.value })}
                />
                {errorText(field)}
              </div>
            ))}
            <Input
              aria-label={t('preventive.routine.unit', { position })}
              placeholder={t('preventive.routine.unitShort')}
              maxLength={16}
              dir="ltr"
              value={step.unit}
              onChange={(event) => onChange({ unit: event.target.value })}
            />
          </div>
        )}
      </div>
      <div className="flex items-start gap-1">
        <Button type="button" variant="ghost" size="sm" disabled={index === 0}
          aria-label={t('preventive.routine.moveUp', { position })} onClick={() => onMove(index - 1)}>
          <ArrowUp className="size-4" aria-hidden />
        </Button>
        <Button type="button" variant="ghost" size="sm" disabled={index === count - 1}
          aria-label={t('preventive.routine.moveDown', { position })} onClick={() => onMove(index + 1)}>
          <ArrowDown className="size-4" aria-hidden />
        </Button>
        <Button type="button" variant="ghost" size="sm" aria-label={t('preventive.routine.remove', { position })}
          onClick={onRemove}>
          <Trash2 className="size-4 text-destructive" aria-hidden />
        </Button>
      </div>
    </li>
  )
}
