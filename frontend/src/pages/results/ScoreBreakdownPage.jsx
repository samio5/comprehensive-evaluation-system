import { Link, useParams, useSearchParams } from 'react-router-dom'

import DataTableCard from '@/components/DataTableCard'
import PageHeader from '@/components/PageHeader'
import ScopeSelect from '@/components/ScopeSelect'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatDateTime, formatPoints } from '@/lib/format'

import ReportDownload from './ReportDownload'

const TYPE_LABELS = { BASE: 'Base', BONUS: 'Bonus', DEDUCTION: 'Deduction' }
const SCORE_COLUMNS = ['Item', 'Type', 'Raw points', 'Effective points']

export default function ScoreBreakdownPage() {
  const { studentId } = useParams()
  const [search, setSearch] = useSearchParams()
  const options = useApi(() => api.get('/score-results/options'))
  const periods = options.data?.periods ?? []
  const periodId = search.get('periodId') ?? String(options.data?.activePeriodId ?? periods[0]?.id ?? '')
  const path = studentId ? `/score-results/students/${studentId}` : '/score-results/mine'
  const result = useApi(() => periodId ? api.get(path, { params: { periodId } }) : null, [path, periodId])
  const score = result.data
  const error = options.error ?? result.error
  const weighted = score?.scoreMode === 'WEIGHTED'

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title={studentId ? 'Score Breakdown' : 'My Score'}
        description={score ? `${score.studentName} · ${score.className}` : 'Calculated evaluation results for the selected period.'}>
        {studentId && <div className="flex flex-wrap gap-2">
          <Button variant="outline" asChild><Link to="/rankings">Back to rankings</Link></Button>
          <ReportDownload path={`/reports/students/${studentId}.xlsx`} params={{ periodId }}
            filename={`student-${studentId}-period-${periodId}.xlsx`} disabled={!score || Boolean(error)}>
            Download student report
          </ReportDownload>
        </div>}
      </PageHeader>
      <div className="max-w-sm">
        <ScopeSelect id="breakdown-period" label="Period" value={periodId} options={periods}
          onChange={(id) => setSearch({ periodId: id })} />
      </div>
      {(options.loading || (periodId && result.loading)) &&
        <p role="status" className="text-sm text-muted-foreground">Loading score breakdown…</p>}
      {error && <Alert variant="destructive"><AlertDescription>{error.message}</AlertDescription></Alert>}
      {!error && !options.loading && !result.loading && !score && (
        <Alert><AlertDescription>
          {periodId ? 'No results have been calculated for this period.' : 'No evaluation periods exist.'}
        </AlertDescription></Alert>
      )}
      {score && (
        <>
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            {[
              ['Total score', Number(score.totalScore).toFixed(2)],
              ['Class rank', score.classRank],
              ...(score.majorRank == null ? [] : [['Major rank', score.majorRank]]),
              ['Score mode', weighted ? 'Weighted' : 'Sum'],
            ].map(([label, value]) => (
              <Card key={label}>
                <CardHeader><CardTitle className="text-sm font-medium text-muted-foreground">{label}</CardTitle></CardHeader>
                <CardContent><p className="text-2xl font-semibold tabular-nums">{value}</p></CardContent>
              </Card>
            ))}
          </div>
          <p className="text-sm text-muted-foreground">Calculated {formatDateTime(score.calculatedAt)}</p>
          <DataTableCard columns={weighted ? [...SCORE_COLUMNS, 'Weight', 'Contribution'] : SCORE_COLUMNS}
            items={score.items} renderRow={(item) => (
              <TableRow key={`${item.type}-${item.name}`}>
                <TableCell className="font-medium">{item.name}</TableCell>
                <TableCell>{TYPE_LABELS[item.type]}</TableCell>
                <TableCell className="tabular-nums">
                  {item.type === 'BONUS' ? (item.rawPoints == null ? 'Unavailable' : formatPoints(item.rawPoints)) : '–'}
                </TableCell>
                <TableCell className="tabular-nums">{item.type === 'DEDUCTION' && '−'}{formatPoints(item.points)}</TableCell>
                {weighted && <>
                  <TableCell className="tabular-nums">{item.weight == null ? '–' : formatPoints(item.weight)}</TableCell>
                  <TableCell className="tabular-nums">{item.contribution}</TableCell>
                </>}
              </TableRow>
            )} />
        </>
      )}
    </div>
  )
}
