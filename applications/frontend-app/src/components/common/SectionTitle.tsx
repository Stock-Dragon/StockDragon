import type { ReactNode } from 'react'

/** Small spaced-out uppercase heading that separates sections of a page. */
export function SectionTitle({ children, aside }: { children: ReactNode; aside?: ReactNode }) {
  return (
    <div className="flex flex-wrap items-baseline justify-between gap-2">
      <h2 className="text-[0.85rem] tracking-[0.25em] text-silver uppercase">{children}</h2>
      {aside && <div className="text-[0.85rem] text-silver">{aside}</div>}
    </div>
  )
}
