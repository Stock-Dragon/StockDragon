import { request, type PageResponse } from '@/services/httpClient'

/** Mirrors the backend `FinancialInstrumentDto`. Logos are base64-encoded file contents. */
export interface FinancialInstrument {
  financialInstrumentId: string
  symbol: string
  name: string
  isin: string | null
  typeSlug: string
  countrySymbol: string | null
  stockMarket: string | null
  currencyCode: string
  logoSvg: string | null
  logoPng: string | null
}

export interface InstrumentSearchParams {
  /** Matches symbol, name or ISIN (case-insensitive). */
  query?: string
  page?: number
  /** 1–100, backend default 20. */
  size?: number
}

export const instrumentService = {
  search: ({ query, page, size }: InstrumentSearchParams) =>
    request<PageResponse<FinancialInstrument>>('/instruments', { query: { query, page, size } }),
  get: (id: string) => request<FinancialInstrument>(`/instruments/${encodeURIComponent(id)}`),
}
