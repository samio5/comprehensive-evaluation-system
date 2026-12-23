import { Eye, Pencil, Plus, Send, Trash2 } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router-dom'

import ConfirmDialog from '@/components/ConfirmDialog'
import DataTableCard from '@/components/DataTableCard'
import PageHeader from '@/components/PageHeader'
import StatusBadge from '@/components/StatusBadge'
import { APPLICATION_REFRESH_MS, isEditable, STATUS_LABELS } from '@/lib/status'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectGroup, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { TableCell, TableRow } from '@/components/ui/table'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatDateTime, formatPoints } from '@/lib/format'
import { runAction } from '@/lib/notify'

const ALL = 'all'

/** Student: own applications with filters and the actions allowed in each status. */
export default function MyApplicationsPage() {
  const [filters, setFilters] = useState({ status: ALL, categoryId: ALL, keyword: '' })
  const { data: catalog } = useApi(() => api.get('/catalog'))
  const { data: applications, loading, error, reload } = useApi(
    () =>
      api.get('/applications/mine', {
        params: {
          status: filters.status === ALL ? undefined : filters.status,
          categoryId: filters.categoryId === ALL ? undefined : filters.categoryId,
          keyword: filters.keyword || undefined,
        },
      }),
    [filters.status, filters.categoryId, filters.keyword],
    APPLICATION_REFRESH_MS,
  )
  const [confirm, setConfirm] = useState(null) // { action: 'submit' | 'delete', item }

  function searchByTitle(event) {
    const keyword = event.currentTarget.value.trim()
    setFilters((previous) => ({ ...previous, keyword }))
  }

  async function run({ action, item }) {
    setConfirm(null)
    const done = action === 'submit'
      ? await runAction(() => api.post(`/applications/${item.id}/submit`), 'Submitted for review')
      : await runAction(() => api.delete(`/applications/${item.id}`), 'Draft deleted')
    if (done) reload()
  }

  const bonusCategories = (catalog?.categories ?? []).filter((c) => c.type === 'BONUS')

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="My Applications" description="Drafts and returned applications can be edited and submitted.">
        <Button asChild>
          <Link to="/applications/new">
            <Plus data-icon="inline-start" />
            New application
          </Link>
        </Button>
      </PageHeader>

      <div className="flex flex-wrap items-center gap-2">
        <Select value={filters.status} onValueChange={(status) => setFilters((previous) => ({ ...previous, status }))}>
          <SelectTrigger className="w-48" aria-label="Status"><SelectValue /></SelectTrigger>
          <SelectContent>
            <SelectGroup>
              <SelectItem value={ALL}>All statuses</SelectItem>
              {Object.entries(STATUS_LABELS).map(([value, label]) => (
                <SelectItem key={value} value={value}>{label}</SelectItem>
              ))}
            </SelectGroup>
          </SelectContent>
        </Select>
        <Select value={filters.categoryId} onValueChange={(categoryId) => setFilters((previous) => ({ ...previous, categoryId }))}>
          <SelectTrigger className="w-56" aria-label="Category"><SelectValue /></SelectTrigger>
          <SelectContent>
            <SelectGroup>
              <SelectItem value={ALL}>All categories</SelectItem>
              {bonusCategories.map((c) => (
                <SelectItem key={c.id} value={String(c.id)}>{c.name}</SelectItem>
              ))}
            </SelectGroup>
          </SelectContent>
        </Select>
        <Input
          placeholder="Search title"
          className="w-64"
          onKeyDown={(e) => e.key === 'Enter' && searchByTitle(e)}
          onBlur={searchByTitle}
        />
      </div>

      <DataTableCard
        columns={['Title', 'Category', 'Points', 'Files', 'Status', 'Updated', '']}
        items={applications}
        loading={loading}
        error={error}
        empty="No applications yet. Use “New application” to apply for bonus points."
        renderRow={(a) => (
          <TableRow key={a.id}>
            <TableCell className="max-w-72 truncate font-medium">
              <Link to={`/applications/${a.id}`} className="hover:underline">{a.title}</Link>
            </TableCell>
            <TableCell>{a.categoryName}</TableCell>
            <TableCell>
              {formatPoints(a.claimedPoints)}
              {a.finalPoints != null && ` / ${formatPoints(a.finalPoints)}`}
            </TableCell>
            <TableCell>{a.attachmentCount}</TableCell>
            <TableCell><StatusBadge status={a.status} /></TableCell>
            <TableCell className="text-muted-foreground">{formatDateTime(a.updatedAt)}</TableCell>
            <TableCell className="text-right">
              <Button variant="ghost" size="icon" asChild aria-label={`View ${a.title}`}>
                <Link to={`/applications/${a.id}`}><Eye /></Link>
              </Button>
              {isEditable(a.status) && (
                <>
                  <Button variant="ghost" size="icon" asChild aria-label={`Edit ${a.title}`}>
                    <Link to={`/applications/${a.id}/edit`}><Pencil /></Link>
                  </Button>
                  <Button variant="ghost" size="icon" aria-label={`Submit ${a.title}`}
                    onClick={() => setConfirm({ action: 'submit', item: a })}>
                    <Send />
                  </Button>
                </>
              )}
              {a.status === 'DRAFT' && (
                <Button variant="ghost" size="icon" aria-label={`Delete ${a.title}`}
                  onClick={() => setConfirm({ action: 'delete', item: a })}>
                  <Trash2 />
                </Button>
              )}
            </TableCell>
          </TableRow>
        )}
      />

      <ConfirmDialog
        target={confirm}
        onClose={() => setConfirm(null)}
        title={confirm?.action === 'submit' ? 'Submit for review?' : 'Delete draft?'}
        description={confirm?.action === 'submit'
          ? `"${confirm?.item.title}" goes to your class representative. You cannot change it while it is under review.`
          : `"${confirm?.item.title}" and its files will be removed. This cannot be undone.`}
        confirmLabel={confirm?.action === 'submit' ? 'Submit' : 'Delete'}
        destructive={confirm?.action !== 'submit'}
        onConfirm={run}
      />
    </div>
  )
}
