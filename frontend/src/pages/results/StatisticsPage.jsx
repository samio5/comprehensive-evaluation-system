import PageHeader from '@/components/PageHeader'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { STATUS_LABELS } from '@/lib/status'

import ResultFilters from './ResultFilters'
import StatisticsChart from './StatisticsChart'
import useResultFilters from './useResultFilters'

function countLabel(count, singular, plural) {
  return `${count} ${count === 1 ? singular : plural}`
}

export default function StatisticsPage() {
  const filters = useResultFilters(true)
  const { params, periodId, ready, scope, selection } = filters
  const { data, loading, error, reload } = useApi(() => ready ? api.get('/reports/statistics', { params }) : null,
    [periodId, scope, selection, ready])
  const submitted = data?.submittedApplications ?? 0
  const closed = data?.reviewProgress.reduce((sum, { status, count }) =>
    status === 'APPROVED' || status === 'REJECTED' ? sum + count : sum, 0) ?? 0

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="Statistics" description="Published scores and review activity by evaluation period." />
      <ResultFilters id="statistics" filters={filters} />
      {ready && loading && <p role="status" className="text-sm text-muted-foreground">Loading statistics…</p>}
      {error && (
        <Alert variant="destructive">
          <AlertDescription>
            {error.message}
            <Button variant="outline" size="sm" onClick={reload}>Retry</Button>
          </AlertDescription>
        </Alert>
      )}
      {data && (
        <>
          <StatisticsChart title="Score distribution"
            description={`${countLabel(data.publishedStudents, 'published student result', 'published student results')} by total score.`}
            rows={data.scoreDistribution} total={data.publishedStudents} color="#2563eb"
            empty="No published results for this selection." />
          <div className="grid items-start gap-6 xl:grid-cols-2">
            <StatisticsChart title="Applications by category"
              description={`${countLabel(submitted, 'submitted application', 'submitted applications')} across categories.`}
              rows={data.applicationsByCategory.map(({ name, count }) => ({ label: name, count }))}
              total={submitted} color="#0f766e" horizontal rowHeight={50}
              empty="No submitted applications for this selection." />
            <StatisticsChart title="Review progress"
              description={`${closed} of ${countLabel(submitted, 'application', 'applications')} approved or rejected. Returned applications await resubmission.`}
              rows={data.reviewProgress.map(({ status, count }) => ({ label: STATUS_LABELS[status], count }))}
              total={submitted} color="#7c3aed" horizontal empty="No submitted applications to review." />
          </div>
        </>
      )}
    </div>
  )
}
