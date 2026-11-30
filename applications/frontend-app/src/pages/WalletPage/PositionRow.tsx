import { useState, type FormEvent } from 'react'
import { Check, Pencil, Trash2, X } from 'lucide-react'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/common/Button'
import { IconButton } from '@/components/common/IconButton'
import { InstrumentLogo } from '@/components/instruments/InstrumentLogo'
import { InstrumentTags } from '@/components/instruments/InstrumentTags'
import type { Position } from '@/services/walletService'
import { cn } from '@/utils/cn'
import { formatQuantity } from '@/utils/format'
import { validateQuantity } from '@/utils/quantity'

interface PositionRowProps {
  position: Position
  onSave: (quantity: string) => Promise<void>
  onRemove: () => Promise<void>
}

type Mode = 'view' | 'edit' | 'confirm-remove'

export function PositionRow({ position, onSave, onRemove }: PositionRowProps) {
  const { financialInstrument: instrument, quantity } = position
  const [mode, setMode] = useState<Mode>('view')
  const [draft, setDraft] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const run = async (action: () => Promise<void>) => {
    setBusy(true)
    setError(null)
    try {
      await action()
      setMode('view')
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }

  const startEdit = () => {
    setDraft(String(quantity))
    setError(null)
    setMode('edit')
  }

  const save = (event: FormEvent) => {
    event.preventDefault()
    const validation = validateQuantity(draft)
    if (validation) {
      setError(validation)
      return
    }
    void run(() => onSave(draft))
  }

  return (
    <li
      className={cn(
        'flex flex-col gap-3 px-4 py-4 transition-colors duration-300 desktop:px-5',
        mode === 'confirm-remove' ? 'bg-negative/6' : 'hover:bg-violet/6',
      )}
    >
      <div className="flex flex-wrap items-center gap-x-4 gap-y-3">
        <InstrumentLogo instrument={instrument} size={46} />
        <div className="flex min-w-0 flex-1 basis-56 flex-col gap-1.5">
          <div className="flex min-w-0 items-baseline gap-2.5">
            <span className="font-display font-semibold">{instrument.symbol}</span>
            <span className="truncate text-[0.85rem] text-silver" title={instrument.name}>
              {instrument.name}
            </span>
          </div>
          <InstrumentTags instrument={instrument} />
        </div>

        <div className="ml-auto flex items-center gap-3">
          {mode === 'edit' ? (
            <form className="flex items-center gap-2" onSubmit={save} noValidate>
              <input
                aria-label={`New quantity of ${instrument.symbol}`}
                inputMode="decimal"
                autoFocus
                value={draft}
                onChange={(event) => setDraft(event.target.value)}
                onKeyDown={(event) => event.key === 'Escape' && setMode('view')}
                className="w-32 rounded-control border border-cyan bg-void px-3 py-2 text-right font-semibold text-ice tabular-nums shadow-[0_0_0_3px_rgb(0_239_255/12%)] outline-0"
              />
              <IconButton type="submit" label="Save quantity" tone="positive" disabled={busy}>
                <Check size={17} />
              </IconButton>
              <IconButton label="Cancel editing" onClick={() => setMode('view')} disabled={busy}>
                <X size={17} />
              </IconButton>
            </form>
          ) : (
            <div className="text-right">
              <span className="label-caps block">Units</span>
              <span className="block text-lg font-semibold tabular-nums">{formatQuantity(quantity)}</span>
            </div>
          )}

          {mode === 'view' && (
            <div className="flex gap-2">
              <IconButton label={`Edit quantity of ${instrument.symbol}`} onClick={startEdit}>
                <Pencil size={16} />
              </IconButton>
              <IconButton label={`Remove ${instrument.symbol}`} tone="negative" onClick={() => setMode('confirm-remove')}>
                <Trash2 size={16} />
              </IconButton>
            </div>
          )}
        </div>
      </div>

      {mode === 'confirm-remove' && (
        <div className="flex flex-wrap items-center justify-end gap-2.5">
          <span className="mr-auto text-[0.9rem] text-negative">Remove {instrument.symbol} from your wallet?</span>
          <Button size="sm" variant="ghost" onClick={() => setMode('view')} disabled={busy}>
            Keep
          </Button>
          <Button size="sm" variant="danger" onClick={() => void run(onRemove)} disabled={busy}>
            <Trash2 size={14} />
            {busy ? 'Removing…' : 'Remove'}
          </Button>
        </div>
      )}

      {error && <Alert>{error}</Alert>}
    </li>
  )
}
