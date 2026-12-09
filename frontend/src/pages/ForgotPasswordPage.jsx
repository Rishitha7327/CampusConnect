import { useState } from 'react'
import { Link } from 'react-router-dom'
import AuthLayout from '../layouts/AuthLayout.jsx'
import apiClient from '../services/apiClient.js'
import { getApiErrorMessage } from '../services/authErrors.js'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+$/

export default function ForgotPasswordPage() {
  const [email, setEmail] = useState('')
  const [errorMessage, setErrorMessage] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [submitted, setSubmitted] = useState(false)

  async function handleSubmit(event) {
    event.preventDefault()
    const normalizedEmail = email.trim()
    if (!EMAIL_PATTERN.test(normalizedEmail) || normalizedEmail.length > 255) {
      setErrorMessage('Enter a valid email address.')
      return
    }

    setErrorMessage('')
    setIsSubmitting(true)
    try {
      await apiClient.post('/auth/password-reset-requests', { email: normalizedEmail })
      setSubmitted(true)
    } catch (error) {
      setErrorMessage(getApiErrorMessage(error, 'We could not process your request. Please try again.'))
    } finally {
      setIsSubmitting(false)
    }
  }

  return (
    <AuthLayout>
      <div className="auth-heading">
        <span className="auth-heading__eyebrow">ACCOUNT RECOVERY</span>
        <h1>Forgot your password?</h1>
        <p>Enter the email address associated with your CampusConnect account.</p>
      </div>

      {errorMessage && (
        <div className="form-alert form-alert--error" role="alert">
          {errorMessage}
        </div>
      )}
      {submitted ? (
        <p role="status">
          If an account exists for that email, password reset instructions will be sent.
        </p>
      ) : (
        <form className="auth-form" noValidate onSubmit={handleSubmit}>
          <div className="form-field">
            <label htmlFor="forgot-password-email">Email address</label>
            <input
              autoComplete="email"
              id="forgot-password-email"
              maxLength={255}
              onChange={(event) => setEmail(event.target.value)}
              required
              type="email"
              value={email}
            />
          </div>
          <button className="auth-submit" disabled={isSubmitting} type="submit">
            {isSubmitting ? 'Requesting reset...' : 'Send password reset link'}
          </button>
        </form>
      )}
      <p className="auth-switch">
        <Link to="/login">Return to sign in</Link>
      </p>
    </AuthLayout>
  )
}
