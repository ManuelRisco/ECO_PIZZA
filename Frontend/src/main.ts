import { bootstrapApplication } from '@angular/platform-browser';
import { inject as injectVercelAnalytics } from '@vercel/analytics';
import { App } from './app/app';
import { appConfig } from './app/app.config';
import { environment } from './environments/environment';

if (environment.production) {
  injectVercelAnalytics({ mode: 'production' });
}

bootstrapApplication(App, appConfig)
  .catch(err => console.error(err));