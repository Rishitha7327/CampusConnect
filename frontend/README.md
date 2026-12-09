# CampusConnect Frontend

Initial React and Vite foundation for the CampusConnect university workspace.

## Development

```sh
npm install
npm run dev
```

The Vite development server proxies `/api` requests to `http://localhost:8080`.
Set `VITE_API_BASE_URL` when the API is hosted at a different base URL.

## Build

```sh
npm run build
```

## Source structure

- `src/components` — shared UI components
- `src/context` — application context providers
- `src/layouts` — shared page layouts
- `src/pages` — route-level pages
- `src/routes` — router configuration
- `src/services` — API clients
- `src/styles` — global styles

Login and registration screens connect to the backend. Authenticated role dashboards include a
notification bell, paginated notification history, read/delete actions, and notification preferences.
The frontend uses the authenticated `/api/v1/notifications` API through the shared Axios client.
See `../NOTIFICATION_MANAGEMENT.md` for the API, persistence migration, and preference behavior.

The authentication-page campus photograph is bundled locally from the
[Unsplash image CDN](https://images.unsplash.com/photo-1562774053-701939374585).
