import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import AuthLayout from '../layouts/AuthLayout.jsx'
import apiClient from '../services/apiClient.js'
import { getApiErrorMessage } from '../services/authErrors.js'

export default function ResetPasswordPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') || ''
  const [password, setPassword] = useState('')
  const [confirmation, setConfirmation] = useState('')
  const [errorMessage, setErrorMessage] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [isComplete, setIsComplete] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    if (!token) {
      setErrorMessage('This password reset link is missing its token. Request a new link.')
      return
    }
    if (password.length < 12 || !password.trim()) {
      setErrorMessage('Use a password with at least 12 characters.')
      return
    }
    if (password !== confirmation) {
      setErrorMessage('Passwords do not match.')
      return
    }

    setErrorMessage('')
    setIsSubmitting(true)
    try {
      await apiClient.post('/auth/password-resets', { token, newPassword: password })
      setIsComplete(true)
      setPassword('')
      setConfirmation('')
    } catch (error) {
      setErrorMessage(getApiErrorMessage(error, 'This link is invalid or expired. Request a new one.'))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <AuthLayout>
      <div className="auth-heading">
        <span className="auth-heading__eyebrow">ACCOUNT RECOVERY</span>
        <h1>{isComplete ? 'Password updated' : 'Choose a new password'}</h1>
        <p>
          {isComplete
            ? 'Your CampusConnect password has been changed.'
            : 'Password reset links expire after one hour and can only be used once.'}
        </p>
      </div>

      {!token && !errorMessage && (
        <div className="form-alert form-alert--error" role="alert">
          This reset link is missing its token. Request a new link to continue.
        </div>
      )}
      {errorMessage && (
        <div className="form-alert form-alert--error" role="alert">
          {errorMessage}
        </div>
      )}
      {isComplete ? (
        <Link className="auth-submit auth-submit--link" to="/login">
          Return to sign in
        </Link>
      ) : (
        <form className="auth-form" noValidate onSubmit={handleSubmit}>
          <div className="form-field">
            <label htmlFor="reset-password">New password</label>
            <input
              autoComplete="new-password"
              id="reset-password"
              minLength={12}
              onChange={(event) => setPassword(event.target.value)}
              required
              type="password"
              value={password}
            />
          </div>
          <div className="form-field">
            <label htmlFor="reset-password-confirmation">Confirm new password</label>
            <input
              autoComplete="new-password"
              id="reset-password-confirmation"
              onChange={(event) => setConfirmation(event.target.value)}
              required
              type="password"
              value={confirmation}
            />
          </div>
          <button className="auth-submit" disabled={isSubmitting || !token} type="submit">
            {isSubmitting ? 'Updating password...' : 'Set new password'}
          </button>
        </form>
      )}
      {!isComplete && (
        <p className="auth-switch">
          <Link to="/forgot-password">Request another reset link</Link>
        </p>
      )}
    </AuthLayout>
  )
}
