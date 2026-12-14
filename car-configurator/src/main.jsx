import { createRoot } from 'react-dom/client'
import { resolveModelUrl } from './config/modelSource.js'
import './ui/ui.css'

// App (and the model preload inside it) is imported only after the model URL is resolved.
resolveModelUrl()
  .then(() => import('./App.jsx'))
  .then(({ default: App }) => createRoot(document.getElementById('root')).render(<App />))
