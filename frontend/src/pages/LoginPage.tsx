import { zodResolver } from '@hookform/resolvers/zod'
import { useQuery } from '@tanstack/react-query'
import { ShieldCheck } from 'lucide-react'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { fetchHealth } from '@/api/auth'
import { readApiError } from '@/api/errors'
import { Alert } from '@/components/common/Alert'
import { Field } from '@/components/common/Field'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { useAuth } from '@/features/auth/AuthProvider'
import { loginSchema, type LoginValues } from '@/features/auth/schemas'

const demoAccounts = [
  { label: 'Customer', email: 'customer@claimwise.test' },
  { label: 'Claim officer', email: 'officer@claimwise.test' },
  { label: 'Investigator', email: 'investigator@claimwise.test' },
  { label: 'Administrator', email: 'admin@claimwise.test' },
]

const demoPassword = 'ClaimWise#2026'

export function LoginPage() {
  const navigate = useNavigate()
  const { login } = useAuth()
  const [formError, setFormError] = useState<string | null>(null)
  const health = useQuery({ queryKey: ['health'], queryFn: fetchHealth, retry: false })
  const form = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', password: '' },
  })

  const onSubmit = form.handleSubmit(async (values) => {
    setFormError(null)
    try {
      await login(values)
      navigate('/app', { replace: true })
    } catch (error) {
      const parsed = readApiError(error)
      setFormError(parsed.message)
    }
  })

  return (
    <div className="grid min-h-screen lg:grid-cols-2">
      <section className="hidden flex-col justify-between bg-navy-900 p-12 text-white lg:flex">
        <div className="flex items-center gap-3">
          <span className="flex h-10 w-10 items-center justify-center rounded-lg bg-navy-700">
            <ShieldCheck className="h-5 w-5" aria-hidden="true" />
          </span>
          <span className="text-xl font-semibold">ClaimWise</span>
        </div>
        <div className="max-w-md">
          <h1 className="text-4xl font-semibold tracking-tight">Intelligent claim processing and investigation</h1>
          <p className="mt-4 text-slate-300">
            A controlled workspace for customers, claim officers, investigators, and administrators.
          </p>
        </div>
        <p className="text-sm text-slate-400">Synthetic demonstration accounts are available for local use.</p>
      </section>
      <section className="flex items-center justify-center bg-slate-100 p-6">
        <Card className="w-full max-w-md">
          <CardHeader>
            <CardTitle>Sign in</CardTitle>
            <CardDescription>Use your ClaimWise account to open your workspace.</CardDescription>
          </CardHeader>
          <CardContent className="space-y-5">
            <p className="text-xs text-slate-500">
              API status:{' '}
              <span className={health.data === 'UP' ? 'text-emerald-700' : 'text-slate-700'}>
                {health.isLoading ? 'Checking' : health.data === 'UP' ? 'Available' : 'Unavailable'}
              </span>
            </p>
            {formError ? <Alert>{formError}</Alert> : null}
            <form className="space-y-4" onSubmit={onSubmit} noValidate>
              <Field label="Email" htmlFor="email" error={form.formState.errors.email?.message}>
                <Input id="email" type="email" autoComplete="email" {...form.register('email')} />
              </Field>
              <Field label="Password" htmlFor="password" error={form.formState.errors.password?.message}>
                <Input id="password" type="password" autoComplete="current-password" {...form.register('password')} />
              </Field>
              <Button className="w-full" type="submit" disabled={form.formState.isSubmitting}>
                {form.formState.isSubmitting ? 'Signing in' : 'Sign in'}
              </Button>
            </form>
            <div className="space-y-2">
              <p className="text-xs font-medium uppercase tracking-wide text-slate-500">Demo accounts</p>
              <div className="grid grid-cols-2 gap-2">
                {demoAccounts.map((account) => (
                  <Button
                    key={account.email}
                    type="button"
                    variant="outline"
                    size="sm"
                    onClick={() => {
                      form.setValue('email', account.email)
                      form.setValue('password', demoPassword)
                    }}
                  >
                    {account.label}
                  </Button>
                ))}
              </div>
            </div>
            <p className="text-sm text-slate-600">
              New customer?{' '}
              <Link className="font-medium text-blue-700 hover:underline" to="/register">
                Create an account
              </Link>
            </p>
          </CardContent>
        </Card>
      </section>
    </div>
  )
}
