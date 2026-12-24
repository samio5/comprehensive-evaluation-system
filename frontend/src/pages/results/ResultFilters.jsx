import ScopeSelect from '@/components/ScopeSelect'
import { Alert, AlertDescription } from '@/components/ui/alert'

const SCOPES = [{ id: 'class', name: 'Class' }, { id: 'major', name: 'Major' }]
const ALL_SCOPES = [{ id: 'all', name: 'All available classes' }, ...SCOPES]

export default function ResultFilters({ id, filters, staff = true, disabled = false }) {
  const { allowAll, all, byMajor, groups, options, periodId, periods, ready,
    scope, selection, setPeriod, setScope, setGroup } = filters

  return (
    <>
      <div className="grid gap-4 sm:max-w-4xl sm:grid-cols-3">
        <ScopeSelect id={id + '-period'} label="Period" value={periodId} options={periods} onChange={setPeriod}
          disabled={disabled} />
        {staff && (
          <>
            <ScopeSelect id={id + '-scope'} label="Scope" value={scope} options={allowAll ? ALL_SCOPES : SCOPES}
              onChange={setScope} disabled={disabled} />
            {!all && (
              <ScopeSelect id={id + '-group'} label={byMajor ? 'Major' : 'Class'} value={String(selection ?? '')}
                options={groups} onChange={setGroup} disabled={disabled} />
            )}
          </>
        )}
      </div>
      {options.loading && <p role="status" className="text-sm text-muted-foreground">Loading filters…</p>}
      {options.error && <Alert variant="destructive"><AlertDescription>{options.error.message}</AlertDescription></Alert>}
      {options.data && !ready && (
        <Alert><AlertDescription>{periodId ? 'No classes are available to your account.' : 'No evaluation periods exist.'}</AlertDescription></Alert>
      )}
    </>
  )
}
