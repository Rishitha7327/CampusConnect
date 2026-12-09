import { ArrowUpRight, Check, LockKeyhole, Network, Route } from 'lucide-react'

const foundationItems = [
  {
    icon: Route,
    title: 'Routing foundation',
    description: 'A clear route structure is ready for future app areas.',
  },
  {
    icon: Network,
    title: 'API connection',
    description: 'The shared HTTP client is configured for backend requests.',
  },
  {
    icon: LockKeyhole,
    title: 'Authentication state',
    description: 'A lightweight context is ready to hold a future session.',
  },
]

export default function HomePage() {
  return (
    <div className="home-page">
      <section className="welcome-card" aria-labelledby="welcome-heading">
        <div className="welcome-card__content">
          <div className="eyebrow">
            <span className="eyebrow__dot" aria-hidden="true" />
            CAMPUSCONNECT V2
          </div>
          <h1 id="welcome-heading">A better-connected campus starts here.</h1>
          <p>
            Your university workspace is taking shape. The core frontend
            foundation is ready for the next features.
          </p>
          <div className="welcome-card__ready">
            <span className="ready-icon" aria-hidden="true">
              <Check size={15} strokeWidth={2.8} />
            </span>
            Frontend foundation ready
          </div>
        </div>
        <div className="welcome-card__art" aria-hidden="true">
          <div className="orbit orbit--outer" />
          <div className="orbit orbit--inner" />
          <div className="campus-symbol">
            <span className="campus-symbol__roof" />
            <span className="campus-symbol__building">
              <i />
              <i />
              <i />
            </span>
            <span className="campus-symbol__base" />
          </div>
        </div>
        <div className="welcome-card__corner" aria-hidden="true">
          <ArrowUpRight size={20} />
        </div>
      </section>

      <section className="foundation-section" aria-labelledby="foundation-heading">
        <div className="section-heading">
          <div>
            <span className="section-heading__overline">THE STARTING POINT</span>
            <h2 id="foundation-heading">A solid foundation</h2>
          </div>
          <span className="section-heading__count">01 / 03</span>
        </div>

        <div className="foundation-grid">
          {foundationItems.map(({ icon: Icon, title, description }, index) => (
            <article className="foundation-card" key={title}>
              <div className={`foundation-card__icon foundation-card__icon--${index + 1}`}>
                <Icon aria-hidden="true" size={20} strokeWidth={1.9} />
              </div>
              <h3>{title}</h3>
              <p>{description}</p>
              <span className="foundation-card__status">
                <span aria-hidden="true" />
                Ready
              </span>
            </article>
          ))}
        </div>
      </section>
    </div>
  )
}
