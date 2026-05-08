import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  {
    path: '**',
    // Auth-protected routes must resolve in the browser so refresh cookies are available.
    renderMode: RenderMode.Client,
  },
];
