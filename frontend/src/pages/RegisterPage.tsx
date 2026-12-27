import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router-dom'
import { readApiError } from '@/api/errors'
import { Alert } from '@/components/common/Alert'
import { Field } from '@/components/common/Field'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Input } from '@/components/ui/input'
import { useAuth } from '@/features/auth/AuthProvider'
import { registerSchema, type RegisterValues } from '@/features/auth/schemas'

export function RegisterPage() {
  const navigate = useNavigate()
  const { register: registerAccount } = useAuth()
  const [formError, setFormError] = useState<string | null>(null)
  const form = useForm<RegisterValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      firstName: '',
      lastName: '',
      email: '',
      password: '',
      confirmPassword: '',
    },
  })

  const onSubmit = form.handleSubmit(async (values) => {
    setFormError(null)
    try {
      await registerAccount({
        firstName: values.firstName,
        lastName: values.lastName,
        email: values.email,
        password: values.password,
      })
      navigate('/app', { replace: true })
    } catch (error) {
      const parsed = readApiError(error)
      for (const [field, message] of Object.entries(parsed.fields)) {
        if (field === 'firstName' || field === 'lastName' || field === 'email' || field === 'password') {
          form.setError(field, { message })
        }
      }
      if (Object.keys(parsed.fields).length === 0) {
        setFormError(parsed.message)
      }
    }
  })

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 p-6">
      <Card className="w-full max-w-lg">
        <CardHeader>
          <CardTitle>Create a customer account</CardTitle>
          <CardDescription>
            Self-registration creates a customer profile. Officer, investigator, and administrator access is assigned separately.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <form className="space-y-4" onSubmit={onSubmit} noValidate>
            {formError ? <Alert>{formError}</Alert> : null}
            <div className="grid gap-4 sm:grid-cols-2">
              <Field label="First name" htmlFor="firstName" error={form.formState.errors.firstName?.message}>
                <Input id="firstName" autoComplete="given-name" {...form.register('firstName')} />
              </Field>
              <Field label="Last name" htmlFor="lastName" error={form.formState.errors.lastName?.message}>
                <Input id="lastName" autoComplete="family-name" {...form.register('lastName')} />
              </Field>
            </div>
            <Field label="Email" htmlFor="email" error={form.formState.errors.email?.message}>
              <Input id="email" type="email" autoComplete="email" {...form.register('email')} />
            </Field>
            <Field label="Password" htmlFor="password" error={form.formState.errors.password?.message}>
              <Input id="password" type="password" autoComplete="new-password" {...form.register('password')} />
            </Field>
            <Field label="Confirm password" htmlFor="confirmPassword" error={form.formState.errors.confirmPassword?.message}>
              <Input id="confirmPassword" type="password" autoComplete="new-password" {...form.register('confirmPassword')} />
            </Field>
            <Button className="w-full" type="submit" disabled={form.formState.isSubmitting}>
              {form.formState.isSubmitting ? 'Creating account' : 'Create account'}
            </Button>
            <p className="text-sm text-slate-600">
              Already registered?{' '}
              <Link className="font-medium text-blue-700 hover:underline" to="/login">
                Sign in
              </Link>
            </p>
          </form>
        </CardContent>
      </Card>
    </div>
  )
}
