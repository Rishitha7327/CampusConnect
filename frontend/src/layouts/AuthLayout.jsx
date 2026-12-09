import { Link } from 'react-router-dom'
import BrandMark from '../components/BrandMark.jsx'
import campusPhoto from '../assets/campus-building.jpg'

export default function AuthLayout({ children }) {
  return (
    <div className="auth-page">
      <div className="auth-frame">
        <aside className="auth-visual">
          <img
            className="auth-visual__image"
            src={campusPhoto}
            alt="University campus building surrounded by green lawns"
          />
          <div className="auth-visual__overlay" />
          <div className="auth-visual__content">
            <span className="auth-visual__eyebrow">YOUR CAMPUS, CONNECTED</span>
            <h2>Find your place. Shape what&apos;s next.</h2>
            <p>
              One welcoming space for learning, community and everything that
              makes campus life yours.
            </p>
            <div className="auth-visual__caption">
              <span className="auth-visual__caption-line" />
              A community that moves forward together
            </div>
          </div>
        </aside>

        <section className="auth-panel">
          <div className="auth-panel__inner">
            <Link aria-label="CampusConnect home" className="auth-brand" to="/">
              <BrandMark />
            </Link>
            {children}
          </div>
          <footer className="auth-panel__footer">
            <span>CampusConnect</span>
            <span>University workspace</span>
          </footer>
        </section>
      </div>
    </div>
  )
}
