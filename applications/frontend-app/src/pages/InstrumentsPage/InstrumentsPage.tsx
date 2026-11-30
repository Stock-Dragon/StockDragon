import { useState } from 'react'
import { ChartCandlestick, Search, SearchX } from 'lucide-react'
import { Alert } from '@/components/common/Alert'
import { Button } from '@/components/common/Button'
import { EmptyState } from '@/components/common/EmptyState'
import { PageHeader } from '@/components/common/PageHeader'
import { Pagination } from '@/components/common/Pagination'
import { TextField } from '@/components/common/TextField'
import { useInstrumentSearch } from '@/components/instruments/useInstrumentSearch'
import { AddPositionDialog } from '@/components/wallet/AddPositionDialog'
import { useWallet } from '@/components/wallet/useWallet'
import type { FinancialInstrument } from '@/services/instrumentService'
import { cn } from '@/utils/cn'
import { formatCount } from '@/utils/format'
import { InstrumentCard, InstrumentCardSkeleton } from './InstrumentCard'

const PAGE_SIZE = 24

export function InstrumentsPage() {
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [adding, setAdding] = useState<FinancialInstrument | null>(null)
  const search = useInstrumentSearch(query, page, PAGE_SIZE)
  const wallet = useWallet()

  const changePage = (next: number) => {
    setPage(next)
    window.scrollTo({ top: 0, behavior: 'smooth' })
  }

  const data = search.data
  const total = data?.totalElements ?? 0

  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Instruments" subtitle="Catalogue of instruments available in Stock Dragon." />

      <div className="flex flex-col gap-3 desktop:flex-row desktop:items-end desktop:justify-between">
        <div className="w-full max-w-xl">
          <TextField
            label="Search"
            type="search"
            placeholder="Symbol, company name or ISIN…"
            icon={<Search size={18} />}
            value={query}
            onChange={(event) => {
              setQuery(event.target.value)
              setPage(0)
            }}
          />
        </div>
        {data && (
          <p className="text-[0.9rem] text-silver">
            <b className="font-semibold text-ice tabular-nums">{formatCount(total)}</b>{' '}
            {search.debouncedQuery ? `results for “${search.debouncedQuery}”` : 'instruments in catalogue'}
          </p>
        )}
      </div>

      {search.error && (
        <Alert
          action={
            <Button size="sm" variant="ghost" onClick={search.reload}>
              Retry
            </Button>
          }
        >
          {search.error}
        </Alert>
      )}

      {!data && search.loading && (
        <div className="grid grid-cols-[repeat(auto-fill,minmax(min(280px,100%),1fr))] gap-4.5">
          {Array.from({ length: 8 }, (_, index) => (
            <InstrumentCardSkeleton key={index} />
          ))}
        </div>
      )}

      {data && data.content.length === 0 && (
        search.debouncedQuery ? (
          <EmptyState icon={SearchX} title="No matches" description={`No instrument matches “${search.debouncedQuery}”. Try a symbol, a company name or an ISIN.`} />
        ) : (
          <EmptyState
            icon={ChartCandlestick}
            title="The catalogue is empty"
            description="Instruments appear here after an administrator runs the XTB instruments synchronization task."
          />
        )
      )}

      {data && data.content.length > 0 && (
        <>
          <div
            className={cn(
              'grid grid-cols-[repeat(auto-fill,minmax(min(280px,100%),1fr))] gap-4.5 transition-opacity duration-300',
              search.loading && 'opacity-50',
            )}
          >
            {data.content.map((instrument) => (
              <InstrumentCard
                key={instrument.financialInstrumentId}
                instrument={instrument}
                position={wallet.findPosition(instrument.financialInstrumentId)}
                onAdd={() => setAdding(instrument)}
              />
            ))}
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} onChange={changePage} disabled={search.loading} />
        </>
      )}

      <AddPositionDialog
        open={adding !== null}
        onClose={() => setAdding(null)}
        initialInstrument={adding}
        findPosition={wallet.findPosition}
        onSubmit={wallet.addUnits}
      />
    </div>
  )
}
