import { useEffect, useRef, useState } from 'react'
import { Eraser } from 'lucide-react'
import { useTranslation } from 'react-i18next'
import { Button } from '@/components/ui/button'

interface SignaturePadProps {
  /** Appelé avec l'image PNG de la signature (null si effacée). */
  onChange: (png: Blob | null) => void
  height?: number
}

/** Zone de signature au doigt ou à la souris (pointer events), exportée en PNG. */
export function SignaturePad({ onChange, height = 160 }: SignaturePadProps) {
  const { t } = useTranslation()
  const canvasRef = useRef<HTMLCanvasElement>(null)
  const drawing = useRef(false)
  const [empty, setEmpty] = useState(true)

  useEffect(() => {
    const canvas = canvasRef.current
    const ctx = canvas?.getContext('2d')
    if (!canvas || !ctx) return
    const ratio = window.devicePixelRatio || 1
    canvas.width = canvas.offsetWidth * ratio
    canvas.height = height * ratio
    ctx.scale(ratio, ratio)
    ctx.lineWidth = 2.5
    ctx.lineCap = 'round'
    ctx.strokeStyle = '#0F2A3D'
  }, [height])

  const point = (event: React.PointerEvent<HTMLCanvasElement>) => {
    const rect = event.currentTarget.getBoundingClientRect()
    return { x: event.clientX - rect.left, y: event.clientY - rect.top }
  }

  const exportPng = () => canvasRef.current?.toBlob((blob) => onChange(blob), 'image/png')

  const clear = () => {
    const canvas = canvasRef.current
    canvas?.getContext('2d')?.clearRect(0, 0, canvas.width, canvas.height)
    setEmpty(true)
    onChange(null)
  }

  return (
    <div className="flex flex-col gap-2">
      <canvas
        ref={canvasRef}
        role="img"
        aria-label={t('workOrders.signature.area')}
        style={{ height, touchAction: 'none' }}
        className="w-full rounded-md border-2 border-dashed bg-white"
        onPointerDown={(event) => {
          const ctx = canvasRef.current?.getContext('2d')
          if (!ctx) return
          drawing.current = true
          event.currentTarget.setPointerCapture?.(event.pointerId)
          const { x, y } = point(event)
          ctx.beginPath()
          ctx.moveTo(x, y)
        }}
        onPointerMove={(event) => {
          const ctx = canvasRef.current?.getContext('2d')
          if (!drawing.current || !ctx) return
          const { x, y } = point(event)
          ctx.lineTo(x, y)
          ctx.stroke()
          setEmpty(false)
        }}
        onPointerUp={() => {
          if (!drawing.current) return
          drawing.current = false
          exportPng()
        }}
      />
      <div>
        <Button type="button" variant="outline" size="sm" onClick={clear} disabled={empty}>
          <Eraser className="size-4" aria-hidden />
          {t('workOrders.signature.clear')}
        </Button>
      </div>
    </div>
  )
}
