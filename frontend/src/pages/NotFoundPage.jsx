import { Link } from 'react-router-dom'

export default function NotFoundPage() {
  return (
    <section className="not-found" aria-labelledby="not-found-heading">
      <span className="not-found__code">404</span>
      <h1 id="not-found-heading">This page is not here yet.</h1>
      <p>The address may be incorrect, or this part of CampusConnect is still being prepared.</p>
      <Link className="button button--primary" to="/">
        Back to workspace
      </Link>
    </section>
  )
}
