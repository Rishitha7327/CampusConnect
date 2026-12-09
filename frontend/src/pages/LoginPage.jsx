import { useState } from 'react'
import { Eye, EyeOff, LoaderCircle } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import AuthLayout from '../layouts/AuthLayout.jsx'
import { useAuth } from '../context/AuthContext.jsx'
import { ROLE_HOME_PATHS } from '../routes/roleRoutes.js'
import apiClient from '../services/apiClient.js'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+$/

export default function LoginPage() {
  const navigate = useNavigate()
  const { establishSession } = useAuth()
  const [form, setForm] = useState({ email: '', password: '' })
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [isSubmitting, setIsSubmitting] = useState(false)

  function updateField(field, value) {
    setForm((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: '' }))
    setServerError('')
  }

  function validate() {
    const nextErrors = {}
    if (!form.email.trim()) {
      nextErrors.email = 'Enter your email address.'
    } else if (form.email.length > 255 || !EMAIL_PATTERN.test(form.email.trim())) {
      nextErrors.email = 'Enter a valid email address.'
    }
    if (!form.password) {
      nextErrors.password = 'Enter your password.'
    } else if (!form.password.trim()) {
      nextErrors.password = 'Password cannot contain only whitespace.'
    }
    return nextErrors
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const nextErrors = validate()
    setErrors(nextErrors)
    setServerError('')
    if (Object.keys(nextErrors).length > 0) {
      return
    }

    setIsSubmitting(true)
    try {
      const response = await apiClient.post('/auth/login', {
        email: form.email.trim(),
        password: form.password,
      })
      const loginResponse = response.data?.data
      const destination = ROLE_HOME_PATHS[loginResponse?.role]
      if (!destination) {
        setServerError('Your account role could not be verified. Please contact support.')
        return
      }

      establishSession(loginResponse)
      navigate(destination, { replace: true })
    } catch (error) {
      setServerError(
        getApiErrorMessage(error, 'We could not sign you in. Please try again.'),
      )
      setErrors((current) => ({ ...current, ...getApiFieldErrors(error) }))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <AuthLayout>
      <div className="auth-heading">
        <span className="auth-heading__eyebrow">WELCOME BACK</span>
        <h1>Sign in to your account</h1>
        <p>Continue to your CampusConnect university workspace.</p>
      </div>

      {serverError && (
        <div className="form-alert form-alert--error" role="alert">
          {serverError}
        </div>
      )}

      <form className="auth-form" noValidate onSubmit={handleSubmit}>
        <div className="form-field">
          <label htmlFor="login-email">Email address</label>
          <input
            autoComplete="email"
            aria-describedby={errors.email ? 'login-email-error' : undefined}
            aria-invalid={Boolean(errors.email)}
            id="login-email"
            maxLength={255}
            name="email"
            onChange={(event) => updateField('email', event.target.value)}
            placeholder="you@university.edu"
            type="email"
            value={form.email}
          />
          {errors.email && (
            <span className="field-error" id="login-email-error">
              {errors.email}
            </span>
          )}
        </div>

        <div className="form-field">
          <label htmlFor="login-password">Password</label>
          <div className="password-input">
            <input
              autoComplete="current-password"
              aria-describedby={errors.password ? 'login-password-error' : undefined}
              aria-invalid={Boolean(errors.password)}
              id="login-password"
              name="password"
              onChange={(event) => updateField('password', event.target.value)}
              placeholder="Enter your password"
              type={showPassword ? 'text' : 'password'}
              value={form.password}
            />
            <button
              aria-label={showPassword ? 'Hide password' : 'Show password'}
              aria-pressed={showPassword}
              className="password-toggle"
              onClick={() => setShowPassword((visible) => !visible)}
              type="button"
            >
              {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
          {errors.password && (
            <span className="field-error" id="login-password-error">
              {errors.password}
            </span>
          )}
        </div>

        <p className="auth-switch">
          <Link to="/forgot-password">Forgot your password?</Link>
        </p>

        <button className="auth-submit" disabled={isSubmitting} type="submit">
          {isSubmitting ? (
            <>
              <LoaderCircle aria-hidden="true" className="spinner" size={18} />
              Signing in...
            </>
          ) : (
            'Sign in'
          )}
        </button>
      </form>

      <p className="auth-switch">
        New to CampusConnect? <Link to="/register">Create an account</Link>
      </p>
    </AuthLayout>
  )
}
