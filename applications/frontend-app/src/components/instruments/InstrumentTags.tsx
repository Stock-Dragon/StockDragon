import { Tag } from '@/components/common/Tag'
import type { FinancialInstrument } from '@/services/instrumentService'

/** Readable names of XTB instrument type slugs; unknown slugs are shown as they are. */
const TYPE_LABELS: Record<string, string> = {
  cashstocks: 'Stock',
  etf: 'ETF',
}

/** Market, country, currency and type of an instrument as small pills. */
export function InstrumentTags({ instrument }: { instrument: FinancialInstrument }) {
  const { stockMarket, countrySymbol, currencyCode, typeSlug } = instrument

  return (
    <div className="flex flex-wrap gap-1.5">
      {stockMarket && <Tag>{stockMarket}</Tag>}
      {countrySymbol && <Tag>{countrySymbol}</Tag>}
      <Tag className="border-cyan/35 text-cyan">{currencyCode}</Tag>
      <Tag>{TYPE_LABELS[typeSlug] ?? typeSlug}</Tag>
    </div>
  )
}
