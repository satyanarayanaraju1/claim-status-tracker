import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { AdjusterScreen } from './AdjusterScreen';
import { TrackerScreen } from './TrackerScreen';
import './styles.css';

const tracking = window.location.pathname.match(/^\/track\/([^/]+)$/);

createRoot(document.getElementById('root')!).render(
  <StrictMode>{tracking ? <TrackerScreen token={tracking[1]} /> : <AdjusterScreen />}</StrictMode>,
);
