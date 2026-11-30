import { useMemo, useState } from 'react'
import { Clock, Coins, Filter, Landmark, Layers, Plus, Wallet } from 'lucide-react'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/common/Button'
import { Card } from '@/components/common/Card'
import { EmptyState } from '@/components/common/EmptyState'
import { PageHeader } from '@/components/common/PageHeader'
import { SectionTitle } from '@/components/common/SectionTitle'
import { StatTile } from '@/components/common/StatTile'
import { TextField } from '@/components/common/TextField'
import { AddPositionDialog } from '@/components/wallet/AddPositionDialog'
import { useWallet } from '@/components/wallet/useWallet'
import { formatCount, formatDateTime, formatRelative } from '@/utils/format'
import { PositionRow } from './PositionRow'

export function WalletPage() {
  const wallet = useWallet()
  const [dialogOpen, setDialogOpen] = useState(false)
  const [filter, setFilter] = useState('')

  const positions = useMemo(() => wallet.wallet?.positions ?? [], [wallet.wallet])
  const visible = useMemo(() => {
    const text = filter.trim().toLowerCase()
    if (!text) return positions
    return positions.filter(({ financialInstrument: i }) =>
      [i.symbol, i.name, i.isin ?? ''].some((value) => value.toLowerCase().includes(text)),
    )
  }, [positions, filter])

  const currencies = new Set(positions.map((p) => p.financialInstrument.currencyCode)).size
  const markets = new Set(positions.map((p) => p.financialInstrument.stockMarket).filter(Boolean)).size

  const addButton = (
    <Button onClick={() => setDialogOpen(true)}>
      <Plus size={17} />
      Add instrument
    </Button>
  )

  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Wallet" subtitle="Instruments you hold and how many units of each." actions={addButton} />

      {wallet.error && (
        <Alert
          action={
            <Button size="sm" variant="ghost" onClick={() => void wallet.reload()}>
              Retry
            </Button>
          }
        >
          {wallet.error}
        </Alert>
      )}

      {wallet.wallet && (
        <section className="grid grid-cols-[repeat(auto-fit,minmax(220px,1fr))] gap-4" aria-label="Summary">
          <StatTile icon={Layers} label="Positions" value={formatCount(positions.length)} tone="purple" />
          <StatTile icon={Coins} label="Currencies" value={formatCount(currencies)} tone="cyan" />
          <StatTile icon={Landmark} label="Markets" value={formatCount(markets)} tone="blue" />
          <div title={formatDateTime(wallet.wallet.updatedAt)}>
            <StatTile icon={Clock} label="Last change" value={formatRelative(wallet.wallet.updatedAt)} tone="purple" />
          </div>
        </section>
      )}

      {!wallet.wallet && wallet.loading && (
        <Card className="flex animate-pulse flex-col gap-4">
          {Array.from({ length: 4 }, (_, index) => (
            <span key={index} className="h-14 rounded-control bg-surface" />
          ))}
        </Card>
      )}

      {wallet.wallet && positions.length === 0 && (
        <EmptyState
          icon={Wallet}
          title="Your wallet is empty"
          description="Search the catalogue and add the instruments you hold, with the number of units."
        >
          {addButton}
        </EmptyState>
      )}

      {positions.length > 0 && (
        <div className="flex flex-col gap-4">
          <SectionTitle aside={visible.length !== positions.length && `${visible.length} of ${positions.length} shown`}>
            Positions
          </SectionTitle>
          {positions.length > 5 && (
            <div className="max-w-md">
              <TextField
                label="Filter"
                type="search"
                placeholder="Filter by symbol, name or ISIN…"
                icon={<Filter size={18} />}
                value={filter}
                onChange={(event) => setFilter(event.target.value)}
              />
            </div>
          )}
          <Card interactive={false} className="p-0">
            {visible.length > 0 ? (
              <ul className="divide-y divide-line">
                {visible.map((position) => (
                  <PositionRow
                    key={position.positionId}
                    position={position}
                    onSave={(quantity) => wallet.setQuantity(position.positionId, quantity)}
                    onRemove={() => wallet.removePosition(position.positionId)}
                  />
                ))}
              </ul>
            ) : (
              <p className="p-6 text-center text-silver">No positions match “{filter.trim()}”.</p>
            )}
          </Card>
        </div>
      )}

      <AddPositionDialog
        open={dialogOpen}
        onClose={() => setDialogOpen(false)}
        findPosition={wallet.findPosition}
        onSubmit={wallet.addUnits}
      />
    </div>
  )
}
