import { KeyRound, MoreHorizontal, Pencil, Plus, School } from 'lucide-react'
import { useState } from 'react'

import DataTableCard from '@/components/DataTableCard'
import FormDialog from '@/components/FormDialog'
import PageHeader from '@/components/PageHeader'
import { Badge } from '@/components/ui/badge'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuGroup,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Field, FieldDescription, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Select, SelectContent, SelectGroup, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { TableCell, TableRow } from '@/components/ui/table'
import { ROLE_LABELS } from '@/config/menu'
import { useApi } from '@/hooks/useApi'
import { api } from '@/lib/api'

const ROLES = Object.keys(ROLE_LABELS)
const ALL = 'all'

/** Students and class reps belong to one class; advisors and admins have none. */
function needsClass(role) {
  return role === 'STUDENT' || role === 'CLASS_REP'
}

function SimpleSelect({ id, value, onChange, placeholder, options, className = 'w-full' }) {
  return (
    <Select value={value} onValueChange={onChange}>
      <SelectTrigger id={id} className={className}>
        <SelectValue placeholder={placeholder} />
      </SelectTrigger>
      <SelectContent>
        <SelectGroup>
          {options.map((option) => (
            <SelectItem key={option.value} value={option.value}>{option.label}</SelectItem>
          ))}
        </SelectGroup>
      </SelectContent>
    </Select>
  )
}

/** Admin: user accounts, roles, class membership, password reset and advisor class assignment. */
export default function UsersPage() {
  const [filters, setFilters] = useState({ role: ALL, classId: ALL, keyword: '' })
  const { data: classes } = useApi(() => api.get('/admin/classes'))
  const { data: users, loading, error, reload } = useApi(
    () =>
      api.get('/admin/users', {
        params: {
          role: filters.role === ALL ? undefined : filters.role,
          classId: filters.classId === ALL ? undefined : filters.classId,
          keyword: filters.keyword || undefined,
        },
      }),
    [filters.role, filters.classId, filters.keyword],
  )

  const [dialog, setDialog] = useState(null) // { type: 'create' | 'edit' | 'password' | 'classes', user }
  const [form, setForm] = useState({})

  const classOptions = (classes ?? []).map((c) => ({ value: String(c.id), label: c.name }))
  const classNames = Object.fromEntries((classes ?? []).map((c) => [c.id, c.name]))

  function open(type, user) {
    setDialog({ type, user })
    if (type === 'create') setForm({ username: '', password: '', realName: '', role: 'STUDENT', classId: '' })
    if (type === 'edit') {
      setForm({ realName: user.realName, role: user.role, classId: user.classId ? String(user.classId) : '', status: user.status })
    }
    if (type === 'password') setForm({ password: '' })
    if (type === 'classes') setForm({ classIds: user.advisorClassIds ?? [] })
  }

  async function save() {
    const { type, user } = dialog
    const classId = needsClass(form.role) && form.classId ? Number(form.classId) : null
    if (type === 'create') {
      await api.post('/admin/users', { ...form, classId })
    } else if (type === 'edit') {
      await api.put(`/admin/users/${user.id}`, { realName: form.realName, role: form.role, classId, status: form.status })
    } else if (type === 'password') {
      await api.put(`/admin/users/${user.id}/password`, { password: form.password })
    } else {
      await api.put(`/admin/users/${user.id}/classes`, { classIds: form.classIds })
    }
    reload()
  }

  function toggleClass(id, checked) {
    setForm((f) => ({ ...f, classIds: checked ? [...f.classIds, id] : f.classIds.filter((c) => c !== id) }))
  }

  const titles = {
    create: 'Add user',
    edit: `Edit ${dialog?.user?.username ?? ''}`,
    password: `Reset password of ${dialog?.user?.username ?? ''}`,
    classes: `Classes of ${dialog?.user?.realName ?? ''}`,
  }

  return (
    <div className="flex flex-col gap-6">
      <PageHeader title="Users" description="Accounts of all roles. Only advisors can be assigned classes to review.">
        <Button onClick={() => open('create')}>
          <Plus data-icon="inline-start" />
          Add user
        </Button>
      </PageHeader>

      <div className="flex flex-wrap items-center gap-2">
        <SimpleSelect
          value={filters.role}
          onChange={(role) => setFilters({ ...filters, role })}
          options={[{ value: ALL, label: 'All roles' }, ...ROLES.map((r) => ({ value: r, label: ROLE_LABELS[r] }))]}
          className="w-48"
        />
        <SimpleSelect
          value={filters.classId}
          onChange={(classId) => setFilters({ ...filters, classId })}
          options={[{ value: ALL, label: 'All classes' }, ...classOptions]}
          className="w-56"
        />
        <Input
          placeholder="Search username or name"
          className="w-64"
          defaultValue={filters.keyword}
          onKeyDown={(e) => e.key === 'Enter' && setFilters({ ...filters, keyword: e.currentTarget.value.trim() })}
          onBlur={(e) => setFilters({ ...filters, keyword: e.currentTarget.value.trim() })}
        />
      </div>

      <DataTableCard
        columns={['Username', 'Name', 'Role', 'Class / classes', 'Status', '']}
        items={users}
        loading={loading}
        error={error}
        empty="No users match the filters."
        renderRow={(user) => (
          <TableRow key={user.id}>
            <TableCell className="font-medium">{user.username}</TableCell>
            <TableCell>{user.realName}</TableCell>
            <TableCell>
              <Badge variant="secondary">{ROLE_LABELS[user.role]}</Badge>
            </TableCell>
            <TableCell className="text-muted-foreground">
              {user.role === 'ADVISOR'
                ? user.advisorClassIds.map((id) => classNames[id]).filter(Boolean).join(', ') || '–'
                : user.className ?? '–'}
            </TableCell>
            <TableCell>
              {user.status === 1 ? <Badge variant="success">Enabled</Badge> : <Badge variant="outline">Disabled</Badge>}
            </TableCell>
            <TableCell className="text-right">
              <DropdownMenu>
                <DropdownMenuTrigger asChild>
                  <Button variant="ghost" size="icon" aria-label={`Actions for ${user.username}`}>
                    <MoreHorizontal />
                  </Button>
                </DropdownMenuTrigger>
                <DropdownMenuContent align="end">
                  <DropdownMenuGroup>
                    <DropdownMenuItem onSelect={() => open('edit', user)}>
                      <Pencil />
                      Edit
                    </DropdownMenuItem>
                    <DropdownMenuItem onSelect={() => open('password', user)}>
                      <KeyRound />
                      Reset password
                    </DropdownMenuItem>
                    {user.role === 'ADVISOR' && (
                      <DropdownMenuItem onSelect={() => open('classes', user)}>
                        <School />
                        Assign classes
                      </DropdownMenuItem>
                    )}
                  </DropdownMenuGroup>
                </DropdownMenuContent>
              </DropdownMenu>
            </TableCell>
          </TableRow>
        )}
      />

      <FormDialog
        open={dialog != null}
        onOpenChange={(isOpen) => !isOpen && setDialog(null)}
        title={dialog ? titles[dialog.type] : ''}
        onSubmit={save}
      >
        {dialog?.type === 'create' && (
          <>
            <Field>
              <FieldLabel htmlFor="user-username">Username</FieldLabel>
              <Input id="user-username" value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })}
                required minLength={3} maxLength={32} pattern="[A-Za-z0-9_]+" />
              <FieldDescription>Letters, digits and underscores, 3 to 32 characters.</FieldDescription>
            </Field>
            <Field>
              <FieldLabel htmlFor="user-password">Initial password</FieldLabel>
              <Input id="user-password" type="password" value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })} required minLength={6} maxLength={64} />
            </Field>
          </>
        )}
        {(dialog?.type === 'create' || dialog?.type === 'edit') && (
          <>
            <Field>
              <FieldLabel htmlFor="user-name">Real name</FieldLabel>
              <Input id="user-name" value={form.realName} onChange={(e) => setForm({ ...form, realName: e.target.value })}
                required maxLength={32} />
            </Field>
            <Field>
              <FieldLabel htmlFor="user-role">Role</FieldLabel>
              <SimpleSelect id="user-role" value={form.role} onChange={(role) => setForm({ ...form, role })}
                options={ROLES.map((r) => ({ value: r, label: ROLE_LABELS[r] }))} />
            </Field>
            {needsClass(form.role) && (
              <Field>
                <FieldLabel htmlFor="user-class">Class</FieldLabel>
                <SimpleSelect id="user-class" value={form.classId} onChange={(classId) => setForm({ ...form, classId })}
                  placeholder="Choose a class" options={classOptions} />
              </Field>
            )}
          </>
        )}
        {dialog?.type === 'edit' && (
          <Field orientation="horizontal" className="flex-row items-center">
            <Checkbox id="user-enabled" checked={form.status === 1}
              onCheckedChange={(checked) => setForm({ ...form, status: checked ? 1 : 0 })} />
            <Label htmlFor="user-enabled">Account enabled</Label>
          </Field>
        )}
        {dialog?.type === 'password' && (
          <Field>
            <FieldLabel htmlFor="user-new-password">New password</FieldLabel>
            <Input id="user-new-password" type="password" value={form.password}
              onChange={(e) => setForm({ ...form, password: e.target.value })} required minLength={6} maxLength={64} autoFocus />
          </Field>
        )}
        {dialog?.type === 'classes' && (
          <div className="flex flex-col gap-3">
            {(classes ?? []).map((c) => (
              <div key={c.id} className="flex items-center gap-2">
                <Checkbox id={`class-${c.id}`} checked={form.classIds.includes(c.id)}
                  onCheckedChange={(checked) => toggleClass(c.id, checked === true)} />
                <Label htmlFor={`class-${c.id}`}>{c.name}</Label>
              </div>
            ))}
          </div>
        )}
      </FormDialog>
    </div>
  )
}
