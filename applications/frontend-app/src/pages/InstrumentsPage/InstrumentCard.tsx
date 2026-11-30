import { Plus } from 'lucide-react'
import { Button } from '@/components/common/Button'
import { Card } from '@/components/common/Card'
import { InstrumentLogo } from '@/components/instruments/InstrumentLogo'
import { InstrumentTags } from '@/components/instruments/InstrumentTags'
import type { FinancialInstrument } from '@/services/instrumentService'
import type { Position } from '@/services/walletService'
import { formatQuantity } from '@/utils/format'

interface InstrumentCardProps {
  instrument: FinancialInstrument
  /** The user's position in this instrument, if any. */
  position: Position | null
  onAdd: () => void
}

export function InstrumentCard({ instrument, position, onAdd }: InstrumentCardProps) {
  return (
    <Card className="flex flex-col gap-4">
      <div className="flex items-start gap-3.5">
        <InstrumentLogo instrument={instrument} size={48} />
        <div className="min-w-0">
          <h3 className="truncate text-base">{instrument.symbol}</h3>
          <p className="line-clamp-2 text-[0.85rem] text-silver" title={instrument.name}>
            {instrument.name}
          </p>
        </div>
      </div>

      <InstrumentTags instrument={instrument} />

      <div className="mt-auto flex items-end justify-between gap-3 border-t border-line pt-3.5">
        {/* ISINs are optional — the XTB sync may run without fetching them */}
        <div className="min-w-0">
          {instrument.isin && (
            <>
              <span className="label-caps block">ISIN</span>
              <span className="block font-mono text-[0.8rem]">{instrument.isin}</span>
            </>
          )}
        </div>
        {position ? (
          <div className="flex items-center gap-2">
            <span className="text-right text-[0.75rem] text-cyan">
              In wallet
              <b className="block text-[0.95rem] text-ice tabular-nums">{formatQuantity(position.quantity)}</b>
            </span>
            <Button size="sm" variant="ghost" onClick={onAdd} aria-label={`Add more ${instrument.symbol}`}>
              <Plus size={15} />
            </Button>
          </div>
        ) : (
          <Button size="sm" variant="ghost" onClick={onAdd}>
            <Plus size={15} />
            Add
          </Button>
        )}
      </div>
    </Card>
  )
}

/** Placeholder card shown while the first page is loading. */
export function InstrumentCardSkeleton() {
  return (
    <Card className="flex animate-pulse flex-col gap-4">
      <div className="flex items-center gap-3.5">
        <span className="size-12 rounded-xl bg-surface" />
        <div className="flex flex-1 flex-col gap-2">
          <span className="h-4 w-1/3 rounded bg-surface" />
          <span className="h-3 w-2/3 rounded bg-surface" />
        </div>
      </div>
      <span className="h-5 w-3/4 rounded bg-surface" />
      <span className="h-9 rounded bg-surface" />
    </Card>
  )
}
