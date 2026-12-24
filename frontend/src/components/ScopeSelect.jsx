import { Field, FieldLabel } from '@/components/ui/field'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'

export default function ScopeSelect({ id, label, value, options, onChange, disabled = false }) {
  return (
    <Field>
      <FieldLabel htmlFor={id}>{label}</FieldLabel>
      <Select value={value} onValueChange={onChange} disabled={disabled || options.length === 0}>
        <SelectTrigger id={id} className="w-full"><SelectValue placeholder={label} /></SelectTrigger>
        <SelectContent>
          {options.map((option) => (
            <SelectItem key={option.id} value={String(option.id)}>{option.name}</SelectItem>
          ))}
        </SelectContent>
      </Select>
    </Field>
  )
}
