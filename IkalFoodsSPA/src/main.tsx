import { App } from '@app/App';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';

import '@shared/i18n/i18n';
import '@styles/tokens.css';
import '@styles/globals.css';
import '@styles/bidi.css';

const root = document.querySelector<HTMLElement>('#root');
if (!root) throw new Error('Application root element is missing.');

createRoot(root).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
