import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

export default defineConfig({
  plugins: [tailwindcss(), react()],
  base: './',
  build: {
    manifest: 'build.manifest.json',
    outDir: '../../extension/dist/webviews/dmn-rule-page',
    chunkSizeWarningLimit: 5000
  }
});
