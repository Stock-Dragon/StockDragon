import type { FinancialInstrument } from '@/services/instrumentService'
import { cn } from '@/utils/cn'

interface InstrumentLogoProps {
  instrument: Pick<FinancialInstrument, 'symbol' | 'logoSvg' | 'logoPng'>
  size?: number
  className?: string
}

/** Company logo from the base64 SVG/PNG sent by the API, or the symbol's initials as a fallback. */
export function InstrumentLogo({ instrument, size = 44, className }: InstrumentLogoProps) {
  const { symbol, logoSvg, logoPng } = instrument
  const src = logoSvg ? `data:image/svg+xml;base64,${logoSvg}` : logoPng ? `data:image/png;base64,${logoPng}` : null
  const box = cn('grid flex-none place-items-center overflow-hidden rounded-xl', className)

  if (!src) {
    return (
      <span
        className={cn(box, 'bg-gradient-pulse font-display text-[0.7rem] font-bold text-white shadow-glow-purple')}
        style={{ width: size, height: size }}
        aria-hidden="true"
      >
        {symbol.replace(/\..*$/, '').slice(0, 3)}
      </span>
    )
  }

  // Logos are designed for light backgrounds, so they sit on a white tile.
  return (
    <span className={cn(box, 'bg-white p-1.5 ring-1 ring-white/20')} style={{ width: size, height: size }}>
      <img src={src} alt="" className="size-full object-contain" draggable={false} />
    </span>
  )
}
