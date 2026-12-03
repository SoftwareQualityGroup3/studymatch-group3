import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'

// cabeçalhos de segurança do servidor do frontend (S3-37, scan do ZAP)
// valem para o npm run dev e para o npm run preview
const baseHeaders = {
  // o browser não "adivinha" o tipo dos ficheiros
  'X-Content-Type-Options': 'nosniff',
  // a página não pode ser posta dentro de uma frame de outro site (clickjacking)
  'X-Frame-Options': 'DENY',
  // não envia o endereço de origem aos outros sites
  'Referrer-Policy': 'no-referrer',
}

// só o preview (a aplicação já compilada) leva as políticas estritas:
// no npm run dev a política de conteúdo impediria o recarregamento automático, que usa scripts inline
const previewHeaders = {
  ...baseHeaders,
  'Content-Security-Policy':
    "default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; " +
    "connect-src 'self'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'",
  // a aplicação não usa câmara, microfone nem localização
  'Permissions-Policy': 'camera=(), microphone=(), geolocation=()',
  // isolamento do site contra ataques de canal lateral (Spectre): a aplicação
  // não carrega nada de outras origens, por isso estes três cabeçalhos não a afetam
  'Cross-Origin-Opener-Policy': 'same-origin',
  'Cross-Origin-Embedder-Policy': 'require-corp',
  'Cross-Origin-Resource-Policy': 'same-origin',
}

export default defineConfig({
  plugins: [react()],

  server: {
    headers: baseHeaders,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },

  preview: {
    headers: previewHeaders,
    // o ZAP, dentro do Docker, chama este servidor por host.docker.internal
    allowedHosts: ['host.docker.internal'],
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },

  test: {
    environment: 'jsdom',
  },
})
