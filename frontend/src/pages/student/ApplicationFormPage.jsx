import { Upload } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { toast } from 'sonner'

import AttachmentList from '@/components/AttachmentList'
import PageHeader from '@/components/PageHeader'
import StatusBadge from '@/components/StatusBadge'
import { isEditable } from '@/lib/status'
import { Alert, AlertDescription, AlertTitle } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card, CardContent } from '@/components/ui/card'
import { Field, FieldDescription, FieldGroup, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectGroup, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Skeleton } from '@/components/ui/skeleton'
import { Spinner } from '@/components/ui/spinner'
import { Textarea } from '@/components/ui/textarea'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'
import { formatPoints } from '@/lib/format'

const MAX_FILES = 5
const MAX_SIZE = 5 * 1024 * 1024
const ALLOWED = /\.(pdf|jpe?g|png)$/i

/** The latest "returned" comment, shown so the student knows what to fix. */
function returnComment(detail) {
  if (detail?.status !== 'RETURNED') return null
  return [...detail.reviews].reverse().find((r) => r.action === 'RETURN') ?? null
}

/**
 * Student: create a new application or edit a draft / returned one. Files chosen here are uploaded
 * after the application is saved (a new application needs an id first).
 */
export default function ApplicationFormPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const fileInput = useRef(null)
  const { data: catalog, error: catalogError } = useApi(() => api.get('/catalog'))
  const { data: detail, error: detailError } = useApi(() => (id ? api.get(`/applications/${id}`) : Promise.resolve(null)), [id])

  const [form, setForm] = useState({ categoryId: '', ruleId: '', title: '', description: '', claimedPoints: '' })
  const [savedFiles, setSavedFiles] = useState([])
  const [newFiles, setNewFiles] = useState([])
  const [busy, setBusy] = useState(null) // 'draft' | 'submit'

  // Fill the form once the application to edit has loaded.
  const [loadedId, setLoadedId] = useState(null)
  if (detail && detail.id !== loadedId) {
    setLoadedId(detail.id)
    setForm({
      categoryId: String(detail.categoryId),
      ruleId: String(detail.ruleId),
      title: detail.title,
      description: detail.description ?? '',
      claimedPoints: String(detail.claimedPoints),
    })
    setSavedFiles(detail.attachments)
  }

  useEffect(() => {
    if (detailError) toast.error(detailError.message)
  }, [detailError])

  const categories = (catalog?.categories ?? []).filter((c) => c.type === 'BONUS')
  const category = categories.find((c) => String(c.id) === form.categoryId)
  const rule = category?.rules.find((r) => String(r.id) === form.ruleId)
  const returned = returnComment(detail)
  const locked = detail && !isEditable(detail.status)

  function chooseCategory(categoryId) {
    setForm({ ...form, categoryId, ruleId: '' })
  }

  function chooseRule(ruleId) {
    const chosen = category?.rules.find((r) => String(r.id) === ruleId)
    setForm({ ...form, ruleId, claimedPoints: chosen ? String(chosen.defaultPoints) : form.claimedPoints })
  }

  function addFiles(list) {
    const room = MAX_FILES - savedFiles.length - newFiles.length
    const accepted = []
    for (const file of list) {
      if (!ALLOWED.test(file.name)) toast.error(`${file.name}: only PDF, JPG and PNG files are allowed`)
      else if (file.size > MAX_SIZE) toast.error(`${file.name} is larger than 5 MB`)
      else if (accepted.length >= room) toast.error(`An application can have at most ${MAX_FILES} files`)
      else accepted.push({ key: `${file.name}-${file.lastModified}-${Math.random()}`, originalName: file.name, fileSize: file.size, contentType: file.type, file })
    }
    setNewFiles([...newFiles, ...accepted])
  }

  async function removeFile(file) {
    if (!file.id) {
      setNewFiles(newFiles.filter((f) => f !== file))
      return
    }
    try {
      await api.delete(`/attachments/${file.id}`)
      setSavedFiles(savedFiles.filter((f) => f.id !== file.id))
    } catch (e) {
      toast.error(e.message)
    }
  }

  /** Saves the form, uploads new files, and optionally submits. */
  async function save(submit) {
    if (!form.categoryId || !form.ruleId) {
      toast.error('Choose a category and a rule')
      return
    }
    setBusy(submit ? 'submit' : 'draft')
    const body = { ...form, categoryId: Number(form.categoryId), ruleId: Number(form.ruleId), claimedPoints: Number(form.claimedPoints) }
    let saved = null
    try {
      saved = id
        ? await api.put(`/applications/${id}`, { ...body, version: detail.version })
        : await api.post('/applications', body)
      for (const pending of newFiles) {
        const data = new FormData()
        data.append('file', pending.file)
        await api.post(`/applications/${saved.id}/attachments`, data)
      }
      if (submit) {
        await api.post(`/applications/${saved.id}/submit`)
        toast.success('Submitted for review')
        navigate('/applications')
      } else {
        toast.success('Draft saved')
        navigate(`/applications/${saved.id}`)
      }
    } catch (e) {
      toast.error(e.message)
      // The application itself may already be saved; continue editing it instead of creating a copy.
      if (saved && !id) navigate(`/applications/${saved.id}/edit`, { replace: true })
    } finally {
      setBusy(null)
    }
  }

  if (catalogError) {
    return <Alert variant="destructive"><AlertDescription>{catalogError.message}</AlertDescription></Alert>
  }
  if (!catalog || (id && !detail && !detailError)) {
    return <Skeleton className="h-96 w-full max-w-3xl" />
  }

  return (
    <div className="flex max-w-3xl flex-col gap-6">
      <PageHeader
        title={id ? 'Edit application' : 'New application'}
        description={catalog.activePeriod ? `Period: ${catalog.activePeriod.name}` : undefined}
      >
        {detail && <StatusBadge status={detail.status} />}
      </PageHeader>

      {!catalog.activePeriod && !id && (
        <Alert variant="destructive">
          <AlertTitle>No active evaluation period</AlertTitle>
          <AlertDescription>Applications open when the administrator activates a period.</AlertDescription>
        </Alert>
      )}
      {returned && (
        <Alert>
          <AlertTitle>Returned by {returned.reviewerName}</AlertTitle>
          <AlertDescription>{returned.comment}</AlertDescription>
        </Alert>
      )}
      {locked && (
        <Alert>
          <AlertDescription>This application is under review or finished and can no longer be changed.</AlertDescription>
        </Alert>
      )}

      <Card>
        <CardContent>
          <form onSubmit={(e) => { e.preventDefault(); save(false) }}>
            <fieldset disabled={locked || busy != null} className="contents">
              <FieldGroup>
                <div className="grid gap-5 sm:grid-cols-2">
                  <Field>
                    <FieldLabel htmlFor="app-category">Category</FieldLabel>
                    <Select value={form.categoryId} onValueChange={chooseCategory} disabled={locked}>
                      <SelectTrigger id="app-category" className="w-full"><SelectValue placeholder="Choose a category" /></SelectTrigger>
                      <SelectContent>
                        <SelectGroup>
                          {categories.map((c) => (
                            <SelectItem key={c.id} value={String(c.id)}>{c.name}</SelectItem>
                          ))}
                        </SelectGroup>
                      </SelectContent>
                    </Select>
                  </Field>
                  <Field>
                    <FieldLabel htmlFor="app-rule">Rule</FieldLabel>
                    <Select value={form.ruleId} onValueChange={chooseRule} disabled={locked || !category}>
                      <SelectTrigger id="app-rule" className="w-full"><SelectValue placeholder="Choose a rule" /></SelectTrigger>
                      <SelectContent>
                        <SelectGroup>
                          {category?.rules.map((r) => (
                            <SelectItem key={r.id} value={String(r.id)}>{r.name}</SelectItem>
                          ))}
                        </SelectGroup>
                      </SelectContent>
                    </Select>
                    {rule && <FieldDescription>Default {formatPoints(rule.defaultPoints)} points</FieldDescription>}
                  </Field>
                </div>
                <Field>
                  <FieldLabel htmlFor="app-title">Title</FieldLabel>
                  <Input id="app-title" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })}
                    placeholder="e.g. Provincial programming contest, second prize" required maxLength={128} />
                </Field>
                <Field>
                  <FieldLabel htmlFor="app-description">Description</FieldLabel>
                  <Textarea id="app-description" rows={4} value={form.description}
                    onChange={(e) => setForm({ ...form, description: e.target.value })} maxLength={1000}
                    placeholder="What you did, when, and what the proof shows." />
                </Field>
                <Field className="sm:max-w-xs">
                  <FieldLabel htmlFor="app-points">Points</FieldLabel>
                  <Input id="app-points" type="number" step="0.5" min={0.5} max={category?.maxPoints}
                    value={form.claimedPoints} onChange={(e) => setForm({ ...form, claimedPoints: e.target.value })} required />
                  {category && <FieldDescription>Max for this category: {formatPoints(category.maxPoints)}</FieldDescription>}
                </Field>
                <Field>
                  <FieldLabel>Proof files</FieldLabel>
                  <AttachmentList files={[...savedFiles, ...newFiles]} onRemove={locked ? undefined : removeFile} />
                  <div
                    className="flex flex-col items-center gap-2 rounded-md border border-dashed p-6 text-center text-sm text-muted-foreground"
                    onDragOver={(e) => e.preventDefault()}
                    onDrop={(e) => { e.preventDefault(); if (!locked) addFiles(e.dataTransfer.files) }}
                  >
                    <Upload className="size-5" />
                    <span>Drop files here or</span>
                    <Button type="button" variant="outline" size="sm" onClick={() => fileInput.current?.click()}>Browse</Button>
                    <input ref={fileInput} type="file" accept=".pdf,.jpg,.jpeg,.png" multiple hidden
                      onChange={(e) => { addFiles(e.target.files); e.target.value = '' }} />
                    <span>PDF, JPG or PNG, up to 5 MB each, at most {MAX_FILES} files. At least one is needed to submit.</span>
                  </div>
                </Field>
                <div className="flex flex-wrap justify-end gap-2">
                  <Button type="button" variant="ghost" onClick={() => navigate(-1)}>Cancel</Button>
                  <Button type="submit" variant="outline" disabled={locked || busy != null}>
                    {busy === 'draft' && <Spinner data-icon="inline-start" />}
                    Save draft
                  </Button>
                  <Button type="button" disabled={locked || busy != null} onClick={(e) => e.currentTarget.form.reportValidity() && save(true)}>
                    {busy === 'submit' && <Spinner data-icon="inline-start" />}
                    Submit for review
                  </Button>
                </div>
              </FieldGroup>
            </fieldset>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
