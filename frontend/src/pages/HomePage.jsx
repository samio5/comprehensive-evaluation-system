import { ArrowRight } from 'lucide-react'
import { Link } from 'react-router-dom'

import { useAuth } from '@/auth/AuthContext'
import { Badge } from '@/components/ui/badge'
import { Card, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { menuFor, ROLE_LABELS } from '@/config/menu'

/** Landing page after login: a greeting and a shortcut card for each page of the role's menu. */
export default function HomePage() {
  const { user } = useAuth()
  const shortcuts = menuFor(user.role).filter((item) => item.path !== '/')

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-col gap-2">
        <h1 className="text-2xl font-semibold">Welcome, {user.realName}</h1>
        <div className="flex items-center gap-2 text-sm text-muted-foreground">
          Signed in as <Badge variant="secondary">{ROLE_LABELS[user.role]}</Badge>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
        {shortcuts.map(({ path, label, icon: Icon, description }) => (
          <Link key={path} to={path} className="group">
            <Card className="h-full transition-colors group-hover:bg-accent">
              <CardHeader>
                <CardTitle className="flex items-center gap-2">
                  <Icon className="size-4 text-muted-foreground" />
                  {label}
                  <ArrowRight className="ml-auto size-4 opacity-0 transition-opacity group-hover:opacity-100" />
                </CardTitle>
                <CardDescription>{description}</CardDescription>
              </CardHeader>
            </Card>
          </Link>
        ))}
      </div>
    </div>
  )
}
