import { useState } from 'react'
import { Eye, EyeOff, Globe, GraduationCap, LoaderCircle, Mail, Users } from 'lucide-react'
import { Link, useNavigate } from 'react-router-dom'
import campusBuilding from '../assets/campus-building.jpg'
import { useAuth } from '../context/AuthContext.jsx'
import { ROLE_HOME_PATHS } from '../routes/roleRoutes.js'
import apiClient from '../services/apiClient.js'
import { getApiErrorMessage, getApiFieldErrors } from '../services/authErrors.js'

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+$/

export default function LoginPage() {
  const navigate = useNavigate()
  const { establishSession } = useAuth()
  const [form, setForm] = useState({ email: '', password: '' })
  const [rememberMe, setRememberMe] = useState(true)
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
    <div
      style={{
        minHeight: '100vh',
        position: 'relative',
        display: 'grid',
        placeItems: 'center',
        padding: '2rem 1.5rem',
        backgroundImage: `linear-gradient(105deg, rgba(15, 23, 42, 0.72) 0%, rgba(15, 23, 42, 0.45) 50%, rgba(15, 23, 42, 0.78) 100%), url(${campusBuilding})`,
        backgroundSize: 'cover',
        backgroundPosition: 'center',
        color: '#ffffff',
      }}
    >
      <div
        style={{
          width: '100%',
          maxWidth: '1080px',
          display: 'grid',
          gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))',
          gap: '3rem',
          alignItems: 'center',
        }}
      >
        {/* Left Hero Column */}
        <section style={{ display: 'grid', gap: '1.1rem' }}>
          <div style={{ display: 'inline-flex', alignItems: 'center', gap: '0.55rem', fontWeight: 700, fontSize: '0.95rem', letterSpacing: '0.03em' }}>
            <span
              style={{
                width: '2.2rem',
                height: '2.2rem',
                borderRadius: '0.65rem',
                background: 'rgba(255,255,255,0.18)',
                backdropFilter: 'blur(6px)',
                display: 'grid',
                placeItems: 'center',
              }}
            >
              <GraduationCap size={20} />
            </span>
            CampusConnect
          </div>
          <h1
            style={{
              margin: 0,
              fontSize: 'clamp(2.6rem, 5vw, 4rem)',
              lineHeight: 1.05,
              fontWeight: 800,
              letterSpacing: '-0.03em',
              color: '#ffffff',
              textShadow: '0 6px 24px rgba(0,0,0,0.35)',
            }}
          >
            Welcome
            <br />
            Back
          </h1>
          <p
            style={{
              margin: 0,
              maxWidth: '420px',
              fontSize: '0.98rem',
              lineHeight: 1.6,
              color: 'rgba(255,255,255,0.88)',
            }}
          >
            Your unified university workspace for smart faculty appointments, AI campus assistance, placement matching, classroom work, and real-time chat.
          </p>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.9rem', marginTop: '0.35rem', color: 'rgba(255,255,255,0.9)' }}>
            <Globe size={18} />
            <Users size={18} />
            <Mail size={18} />
            <GraduationCap size={18} />
          </div>
        </section>

        {/* Right Sign-In Column */}
        <section
          style={{
            background: 'rgba(15, 23, 42, 0.36)',
            backdropFilter: 'blur(10px)',
            border: '1px solid rgba(255, 255, 255, 0.16)',
            borderRadius: '1rem',
            padding: '2.1rem 2rem',
            boxShadow: '0 20px 50px rgba(0, 0, 0, 0.32)',
          }}
        >
          <h2 style={{ margin: '0 0 1.35rem', fontSize: '1.85rem', fontWeight: 700, color: '#ffffff' }}>
            Sign in
          </h2>

          {serverError && (
            <div
              role="alert"
              style={{
                marginBottom: '1rem',
                padding: '0.65rem 0.85rem',
                borderRadius: '0.5rem',
                background: 'rgba(220, 38, 38, 0.88)',
                color: '#ffffff',
                fontSize: '0.86rem',
              }}
            >
              {serverError}
            </div>
          )}

          <form noValidate onSubmit={handleSubmit} style={{ display: 'grid', gap: '1rem' }}>
            <div style={{ display: 'grid', gap: '0.35rem' }}>
              <label htmlFor="login-email" style={{ fontSize: '0.86rem', fontWeight: 600, color: 'rgba(255,255,255,0.92)' }}>
                Email Address
              </label>
              <input
                autoComplete="email"
                aria-invalid={Boolean(errors.email)}
                id="login-email"
                maxLength={255}
                name="email"
                onChange={(event) => updateField('email', event.target.value)}
                placeholder="you@university.edu"
                type="email"
                value={form.email}
                style={{
                  width: '100%',
                  padding: '0.72rem 0.9rem',
                  borderRadius: '0.35rem',
                  border: 'none',
                  background: '#ffffff',
                  color: '#0f172a',
                  fontSize: '0.94rem',
                  boxSizing: 'border-box',
                }}
              />
              {errors.email && (
                <span style={{ fontSize: '0.78rem', color: '#fecaca' }}>{errors.email}</span>
              )}
            </div>

            <div style={{ display: 'grid', gap: '0.35rem' }}>
              <label htmlFor="login-password" style={{ fontSize: '0.86rem', fontWeight: 600, color: 'rgba(255,255,255,0.92)' }}>
                Password
              </label>
              <div style={{ position: 'relative' }}>
                <input
                  autoComplete="current-password"
                  aria-invalid={Boolean(errors.password)}
                  id="login-password"
                  name="password"
                  onChange={(event) => updateField('password', event.target.value)}
                  placeholder="Enter your password"
                  type={showPassword ? 'text' : 'password'}
                  value={form.password}
                  style={{
                    width: '100%',
                    padding: '0.72rem 2.6rem 0.72rem 0.9rem',
                    borderRadius: '0.35rem',
                    border: 'none',
                    background: '#ffffff',
                    color: '#0f172a',
                    fontSize: '0.94rem',
                    boxSizing: 'border-box',
                  }}
                />
                <button
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                  onClick={() => setShowPassword((visible) => !visible)}
                  type="button"
                  style={{
                    position: 'absolute',
                    right: '0.55rem',
                    top: '50%',
                    transform: 'translateY(-50%)',
                    background: 'transparent',
                    border: 'none',
                    color: '#475569',
                    cursor: 'pointer',
                    display: 'grid',
                    placeItems: 'center',
                  }}
                >
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
              {errors.password && (
                <span style={{ fontSize: '0.78rem', color: '#fecaca' }}>{errors.password}</span>
              )}
            </div>

            <label style={{ display: 'inline-flex', alignItems: 'center', gap: '0.45rem', fontSize: '0.84rem', color: 'rgba(255,255,255,0.9)', cursor: 'pointer' }}>
              <input
                type="checkbox"
                checked={rememberMe}
                onChange={(e) => setRememberMe(e.target.checked)}
              />
              Remember Me
            </label>

            <button
              disabled={isSubmitting}
              type="submit"
              style={{
                justifySelf: 'start',
                display: 'inline-flex',
                alignItems: 'center',
                gap: '0.45rem',
                padding: '0.7rem 1.45rem',
                borderRadius: '0.35rem',
                border: 'none',
                background: '#c85a17',
                color: '#ffffff',
                fontWeight: 700,
                fontSize: '0.94rem',
                cursor: 'pointer',
                boxShadow: '0 8px 20px rgba(200, 90, 23, 0.35)',
              }}
            >
              {isSubmitting ? (
                <>
                  <LoaderCircle className="spinner" size={17} />
                  Signing in...
                </>
              ) : (
                'Sign in now'
              )}
            </button>

            <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.75rem 1.25rem', fontSize: '0.84rem', marginTop: '0.15rem' }}>
              <Link to="/forgot-password" style={{ color: '#ffffff', textDecoration: 'underline' }}>
                Lost your password?
              </Link>
              <Link to="/register" style={{ color: '#fde68a', textDecoration: 'underline' }}>
                Create an account
              </Link>
            </div>
          </form>

          <p style={{ margin: '1.5rem 0 0', textAlign: 'center', fontSize: '0.76rem', color: 'rgba(255,255,255,0.78)' }}>
            By clicking &ldquo;Sign in now&rdquo; you agree to our campus{' '}
            <span style={{ textDecoration: 'underline' }}>Terms of Service</span> |{' '}
            <span style={{ textDecoration: 'underline' }}>Privacy Policy</span>
          </p>
        </section>
      </div>
    </div>
  )
}
