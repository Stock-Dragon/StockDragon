import { LayoutDashboard } from 'lucide-react'
import { PageHeader } from '@/components/common/PageHeader'
import { PlaceholderCard } from '@/components/common/PlaceholderCard'

export function MainPage() {
  return (
    <div className="flex flex-col gap-7">
      <PageHeader title="Main Page" subtitle="Your Stock Dragon overview." />
      <PlaceholderCard
        icon={LayoutDashboard}
        title="Main Page is coming soon"
        description="This is where the overview of your portfolio and the markets will appear."
      />
    </div>
  )
}
