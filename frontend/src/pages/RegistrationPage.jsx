import { useState } from 'react'
import { CheckCircle2, Eye, EyeOff, LoaderCircle } from 'lucide-react'
import { Link } from 'react-router-dom'
import AuthLayout from '../layouts/AuthLayout.jsx'
import apiClient from '../services/apiClient.js'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+$/
const INITIAL_FORM = {
  name: '',
  email: '',
  phone: '',
  password: '',
  confirmPassword: '',
  requestedRole: '',
}

function FieldError({ id, children }) {
  if (!children) {
    return null
  }
  return (
    <span className="field-error" id={id}>
      {children}
    </span>
  )
}

export default function RegistrationPage() {
  const [form, setForm] = useState(INITIAL_FORM)
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [showPasswords, setShowPasswords] = useState(false)
  const [registration, setRegistration] = useState(null)
  const [isResending, setIsResending] = useState(false)
  const [resendMessage, setResendMessage] = useState('')

  function updateField(field, value) {
    setForm((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: '' }))
    setServerError('')
  }

  function validate() {
    const nextErrors = {}
    if (!form.name.trim()) {
      nextErrors.name = 'Enter your full name.'
    } else if (form.name.trim().length > 150) {
      nextErrors.name = 'Name must be 150 characters or fewer.'
    }
    if (!form.email.trim()) {
      nextErrors.email = 'Enter your email address.'
    } else if (
      form.email.trim().length > 255 ||
      !EMAIL_PATTERN.test(form.email.trim())
    ) {
      nextErrors.email = 'Enter a valid email address.'
    }
    if (form.phone.length > 20) {
      nextErrors.phone = 'Phone number must be 20 characters or fewer.'
    }
    if (!form.password) {
      nextErrors.password = 'Create a password.'
    } else if (!form.password.trim()) {
      nextErrors.password = 'Password cannot contain only whitespace.'
    } else if (form.password.length < 12) {
      nextErrors.password = 'Password must be at least 12 characters.'
    }
    if (!form.confirmPassword) {
      nextErrors.confirmPassword = 'Confirm your password.'
    } else if (form.confirmPassword !== form.password) {
      nextErrors.confirmPassword = 'Passwords do not match.'
    }
    if (!['STUDENT', 'FACULTY'].includes(form.requestedRole)) {
      nextErrors.requestedRole = 'Choose Student or Faculty.'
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
      const response = await apiClient.post('/auth/register', {
        name: form.name.trim(),
        email: form.email.trim(),
        password: form.password,
        phone: form.phone.trim() || null,
        requestedRole: form.requestedRole,
      })
      const result = response.data?.data
      if (!result || result.accountStatus !== 'PENDING') {
        setServerError('We could not confirm your registration status. Please try again.')
        return
      }
      setRegistration(result)
      setForm(INITIAL_FORM)
    } catch (error) {
      setServerError(
        getApiErrorMessage(error, 'We could not create your account. Please try again.'),
      )
      setErrors((current) => ({ ...current, ...getApiFieldErrors(error) }))
    } finally {
      setIsSubmitting(false)
    }
  }

  async function handleResendVerification() {
    setIsResending(true)
    setResendMessage('')
    setServerError('')
    try {
      const response = await apiClient.post('/auth/resend-verification', {
        email: registration.email,
      })
      setResendMessage(response.data?.data || 'Check your inbox for a verification message.')
    } catch (error) {
      setServerError(
        getApiErrorMessage(error, 'We could not request another verification message.'),
      )
    } finally {
      setIsResending(false)
    }
  }

  if (registration) {
    return (
      <AuthLayout>
        <section aria-labelledby="registration-success-heading" className="registration-success">
          {serverError && (
            <div className="form-alert form-alert--error" role="alert">
              {serverError}
            </div>
          )}
          <span className="registration-success__icon" aria-hidden="true">
            <CheckCircle2 size={26} />
          </span>
          <span className="auth-heading__eyebrow">REGISTRATION RECEIVED</span>
          <h1 id="registration-success-heading">Check your inbox.</h1>
          <p>
            We sent a verification email to <strong>{registration.email}</strong>.
            Please check your inbox and verify your email address.
          </p>
          <p>
            Email verification is required before an administrator can approve
            your {registration.role.toLowerCase()} account. Your account will
            remain pending until an administrator approves it.
          </p>
          <p>
            You are not signed in. You can sign in after your email is verified
            and your account is approved.
          </p>
          <button
            className="auth-submit"
            disabled={isResending}
            onClick={handleResendVerification}
            type="button"
          >
            {isResending ? 'Requesting another email...' : 'Resend verification email'}
          </button>
          {resendMessage && <p role="status">{resendMessage}</p>}
          <Link className="auth-submit auth-submit--link" to="/login">
            Return to sign in
          </Link>
        </section>
      </AuthLayout>
    )
  }

  return (
    <AuthLayout>
      <div className="auth-heading auth-heading--compact">
        <span className="auth-heading__eyebrow">JOIN YOUR CAMPUS</span>
        <h1>Create your account</h1>
        <p>Start by sharing a few details about yourself.</p>
      </div>

      {serverError && (
        <div className="form-alert form-alert--error" role="alert">
          {serverError}
        </div>
      )}

      <form className="auth-form auth-form--registration" noValidate onSubmit={handleSubmit}>
        <div className="form-field">
          <label htmlFor="register-name">Full name</label>
          <input
            autoComplete="name"
            aria-describedby={errors.name ? 'register-name-error' : undefined}
            aria-invalid={Boolean(errors.name)}
            id="register-name"
            maxLength={150}
            name="name"
            onChange={(event) => updateField('name', event.target.value)}
            placeholder="Your full name"
            type="text"
            value={form.name}
          />
          <FieldError id="register-name-error">{errors.name}</FieldError>
        </div>

        <div className="form-field">
          <label htmlFor="register-email">Email address</label>
          <input
            autoComplete="email"
            aria-describedby={errors.email ? 'register-email-error' : undefined}
            aria-invalid={Boolean(errors.email)}
            id="register-email"
            maxLength={255}
            name="email"
            onChange={(event) => updateField('email', event.target.value)}
            placeholder="you@university.edu"
            type="email"
            value={form.email}
          />
          <FieldError id="register-email-error">{errors.email}</FieldError>
        </div>

        <div className="form-field">
          <label htmlFor="register-phone">
            Phone number <span className="optional-label">Optional</span>
          </label>
          <input
            autoComplete="tel"
            aria-describedby={errors.phone ? 'register-phone-error' : undefined}
            aria-invalid={Boolean(errors.phone)}
            id="register-phone"
            maxLength={20}
            name="phone"
            onChange={(event) => updateField('phone', event.target.value)}
            placeholder="Your phone number"
            type="tel"
            value={form.phone}
          />
          <FieldError id="register-phone-error">{errors.phone}</FieldError>
        </div>

        <div className="form-field">
          <label htmlFor="register-role">I am registering as</label>
          <select
            aria-describedby={errors.requestedRole ? 'register-role-error' : undefined}
            aria-invalid={Boolean(errors.requestedRole)}
            id="register-role"
            name="requestedRole"
            onChange={(event) => updateField('requestedRole', event.target.value)}
            value={form.requestedRole}
          >
            <option disabled value="">
              Choose your role
            </option>
            <option value="STUDENT">Student</option>
            <option value="FACULTY">Faculty</option>
          </select>
          <FieldError id="register-role-error">{errors.requestedRole}</FieldError>
        </div>

        <div className="form-field">
          <label htmlFor="register-password">Password</label>
          <div className="password-input">
            <input
              autoComplete="new-password"
              aria-describedby={errors.password ? 'register-password-error' : undefined}
              aria-invalid={Boolean(errors.password)}
              id="register-password"
              name="password"
              onChange={(event) => updateField('password', event.target.value)}
              placeholder="At least 12 characters"
              type={showPasswords ? 'text' : 'password'}
              value={form.password}
            />
            <button
              aria-label={showPasswords ? 'Hide passwords' : 'Show passwords'}
              aria-pressed={showPasswords}
              className="password-toggle"
              onClick={() => setShowPasswords((visible) => !visible)}
              type="button"
            >
              {showPasswords ? <EyeOff size={18} /> : <Eye size={18} />}
            </button>
          </div>
          <FieldError id="register-password-error">{errors.password}</FieldError>
        </div>

        <div className="form-field">
          <label htmlFor="register-confirm-password">Confirm password</label>
          <input
            autoComplete="new-password"
            aria-describedby={
              errors.confirmPassword ? 'register-confirm-password-error' : undefined
            }
            aria-invalid={Boolean(errors.confirmPassword)}
            id="register-confirm-password"
            name="confirmPassword"
            onChange={(event) => updateField('confirmPassword', event.target.value)}
            placeholder="Re-enter your password"
            type={showPasswords ? 'text' : 'password'}
            value={form.confirmPassword}
          />
          <FieldError id="register-confirm-password-error">
            {errors.confirmPassword}
          </FieldError>
        </div>

        <button className="auth-submit" disabled={isSubmitting} type="submit">
          {isSubmitting ? (
            <>
              <LoaderCircle aria-hidden="true" className="spinner" size={18} />
              Creating account...
            </>
          ) : (
            'Create account'
          )}
        </button>
      </form>

      <p className="auth-switch">
        Already have an account? <Link to="/login">Sign in</Link>
      </p>
      <p className="auth-approval-note">
        New accounts remain pending until approved. Email verification is required
        before approval.
      </p>
    </AuthLayout>
  )
}
