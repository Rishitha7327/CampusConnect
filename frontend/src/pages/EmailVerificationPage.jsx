import { useEffect, useRef, useState } from 'react'
import { AlertCircle, CheckCircle2, LoaderCircle } from 'lucide-react'
import { Link, useSearchParams } from 'react-router-dom'
import AuthLayout from '../layouts/AuthLayout.jsx'
import apiClient from '../services/apiClient.js'

const MISSING_TOKEN_MESSAGE =
  'This verification link is missing its token. Please open the complete link from your email.'
const INVALID_TOKEN_MESSAGE =
  'This link is invalid, expired, or has already been used. Contact campus support if you still need help.'
const REQUEST_ERROR_MESSAGE =
  'We could not verify your email right now. Check your connection and try opening the link again.'
const SUCCESS_MESSAGE =
  'Your email is verified. Your account is still pending administrator approval.'

export default function EmailVerificationPage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token')
  const requestRef = useRef({ token: null, promise: null })
  const [result, setResult] = useState(null)
  const currentResult = result?.token === token ? result : null
  const status = currentResult?.status ?? (token ? 'loading' : 'error')
  const errorMessage = currentResult?.errorMessage
    ?? (token ? '' : MISSING_TOKEN_MESSAGE)

  useEffect(() => {
    if (!token) {
      return undefined
    }

    let active = true
    let request = requestRef.current
    if (request.token !== token || !request.promise) {
      request = {
        token,
        promise: apiClient.get('/auth/verify-email', { params: { token } }),
      }
      requestRef.current = request
    }

    request.promise
      .then(() => {
        if (active) {
          setResult({ token, status: 'success', errorMessage: '' })
        }
      })
      .catch((error) => {
        if (active) {
          setResult({
            token,
            status: 'error',
            errorMessage: error.response?.status === 400
              ? INVALID_TOKEN_MESSAGE
              : REQUEST_ERROR_MESSAGE,
          })
        }
      })

    return () => {
      active = false
    }
  }, [token])

  return (
    <AuthLayout>
      <section
        aria-labelledby="verification-heading"
        aria-live="polite"
        className={`verification-state verification-state--${status}`}
      >
        {status === 'loading' && (
          <>
            <span className="verification-state__icon verification-state__icon--loading">
              <LoaderCircle aria-hidden="true" className="spinner" size={26} />
            </span>
            <span className="auth-heading__eyebrow">EMAIL VERIFICATION</span>
            <h1 id="verification-heading">Verifying your email</h1>
            <p role="status">Please wait while we confirm your email address.</p>
          </>
        )}

        {status === 'success' && (
          <>
            <span className="verification-state__icon verification-state__icon--success">
              <CheckCircle2 aria-hidden="true" size={26} />
            </span>
            <span className="auth-heading__eyebrow">EMAIL VERIFIED</span>
            <h1 id="verification-heading">You&apos;re verified.</h1>
            <p>{SUCCESS_MESSAGE}</p>
            <p>You can sign in once an administrator approves your account.</p>
          </>
        )}

        {status === 'error' && (
          <>
            <span className="verification-state__icon verification-state__icon--error">
              <AlertCircle aria-hidden="true" size={26} />
            </span>
            <span className="auth-heading__eyebrow">EMAIL VERIFICATION</span>
            <h1 id="verification-heading">We couldn&apos;t verify your email.</h1>
            <p role="alert">{errorMessage}</p>
          </>
        )}

        <Link className="auth-submit auth-submit--link" to="/login">
          Return to sign in
        </Link>
      </section>
    </AuthLayout>
  )
}
