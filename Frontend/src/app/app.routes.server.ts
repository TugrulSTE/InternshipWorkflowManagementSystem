import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  {
    path: '**',
    // Dynamic routes (e.g. /edit/:id) are handled at request-time on server mode.
    renderMode: RenderMode.Server,
  },
];
