import { useState, type FormEvent } from 'react'
import { Hash, LoaderCircle, Plus, Search } from 'lucide-react'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/common/Button'
import { Modal } from '@/components/common/Modal'
import { TextField } from '@/components/common/TextField'
import { InstrumentLogo } from '@/components/instruments/InstrumentLogo'
import { useInstrumentSearch } from '@/components/instruments/useInstrumentSearch'
import type { FinancialInstrument } from '@/services/instrumentService'
import type { Position } from '@/services/walletService'
import { cn } from '@/utils/cn'
import { formatQuantity } from '@/utils/format'
import { addQuantities, validateQuantity } from '@/utils/quantity'

const RESULTS_SIZE = 6

interface AddPositionDialogProps {
  open: boolean
  onClose: () => void
  /** Pre-selected instrument (e.g. opened from the Instruments catalogue). */
  initialInstrument?: FinancialInstrument | null
  findPosition: (instrumentId: string) => Position | null
  onSubmit: (instrument: FinancialInstrument, quantity: string) => Promise<void>
}

export function AddPositionDialog(props: AddPositionDialogProps) {
  // Mounting the form only while open resets its state every time the dialog opens.
  return (
    <Modal open={props.open} onClose={props.onClose} title="Add to wallet">
      {props.open && <AddPositionForm {...props} />}
    </Modal>
  )
}

function AddPositionForm({ onClose, initialInstrument, findPosition, onSubmit }: AddPositionDialogProps) {
  const [query, setQuery] = useState('')
  const [selected, setSelected] = useState<FinancialInstrument | null>(initialInstrument ?? null)
  const [quantity, setQuantity] = useState('')
  const [quantityError, setQuantityError] = useState<string | null>(null)
  const [submitError, setSubmitError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const search = useInstrumentSearch(query, 0, RESULTS_SIZE)

  const existing = selected ? findPosition(selected.financialInstrumentId) : null
  const quantityValid = validateQuantity(quantity) === null

  const handleSubmit = async (event: FormEvent) => {
    event.preventDefault()
    if (!selected) return
    const error = validateQuantity(quantity)
    setQuantityError(error)
    if (error) return

    setSubmitting(true)
    setSubmitError(null)
    try {
      await onSubmit(selected, quantity)
      onClose()
    } catch (e) {
      setSubmitError((e as Error).message)
      setSubmitting(false)
    }
  }

  return (
    <form className="flex flex-col gap-5" onSubmit={handleSubmit} noValidate>
      {/* Step 1 — pick an instrument */}
      <div className="flex flex-col gap-3">
        <TextField
          label="Instrument"
          placeholder="Search by symbol, name or ISIN…"
          icon={<Search size={18} />}
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          autoFocus={!initialInstrument}
        />
        <ul className="flex max-h-72 flex-col gap-1.5 overflow-y-auto pr-1" aria-label="Search results">
          {search.data?.content.map((instrument) => {
            const isSelected = instrument.financialInstrumentId === selected?.financialInstrumentId
            const held = findPosition(instrument.financialInstrumentId)
            return (
              <li key={instrument.financialInstrumentId}>
                <button
                  type="button"
                  onClick={() => setSelected(instrument)}
                  aria-pressed={isSelected}
                  className={cn(
                    'flex w-full cursor-pointer items-center gap-3 rounded-control border px-3 py-2 text-left transition duration-300',
                    isSelected
                      ? 'border-purple/60 bg-purple/15 shadow-[0_0_20px_rgb(176_38_255/20%)]'
                      : 'border-line bg-void/40 hover:border-violet/50 hover:bg-violet/8',
                  )}
                >
                  <InstrumentLogo instrument={instrument} size={34} />
                  <span className="min-w-0 flex-1">
                    <span className="block font-display text-[0.85rem] font-semibold">{instrument.symbol}</span>
                    <span className="block truncate text-[0.8rem] text-silver">{instrument.name}</span>
                  </span>
                  {held && <span className="text-[0.72rem] whitespace-nowrap text-cyan">Held: {formatQuantity(held.quantity)}</span>}
                  <span className="text-[0.75rem] text-silver">{instrument.currencyCode}</span>
                </button>
              </li>
            )
          })}
        </ul>
        {search.loading && !search.data && (
          <p className="flex items-center gap-2 text-[0.85rem] text-silver">
            <LoaderCircle size={16} className="animate-spin" /> Searching…
          </p>
        )}
        {search.data?.content.length === 0 && (
          <p className="text-[0.85rem] text-silver">No instruments match “{search.debouncedQuery}”.</p>
        )}
        {search.error && <Alert>{search.error}</Alert>}
      </div>

      {/* Step 2 — quantity */}
      {selected && (
        <div className="flex flex-col gap-3 rounded-card border border-line bg-void/50 p-4">
          <div className="flex items-center gap-3">
            <InstrumentLogo instrument={selected} size={40} />
            <div className="min-w-0">
              <p className="font-display font-semibold">{selected.symbol}</p>
              <p className="truncate text-[0.85rem] text-silver">{selected.name}</p>
            </div>
          </div>
          <TextField
            label="Units to add"
            inputMode="decimal"
            placeholder="e.g. 10 or 2.5"
            icon={<Hash size={18} />}
            value={quantity}
            onChange={(event) => setQuantity(event.target.value)}
            error={quantityError ?? undefined}
            autoFocus={Boolean(initialInstrument)}
          />
          {existing && (
            <Alert tone="info">
              You already hold <b>{formatQuantity(existing.quantity)}</b> units.{' '}
              {quantityValid
                ? `After adding you will hold ${formatQuantity(addQuantities(existing.quantity, quantity))}.`
                : 'New units will be added to this position.'}
            </Alert>
          )}
        </div>
      )}

      {submitError && <Alert>{submitError}</Alert>}

      <div className="flex flex-wrap justify-end gap-2.5">
        <Button variant="ghost" onClick={onClose}>
          Cancel
        </Button>
        <Button type="submit" disabled={!selected || submitting}>
          <Plus size={17} />
          {submitting ? 'Saving…' : 'Add to wallet'}
        </Button>
      </div>
    </form>
  )
}
