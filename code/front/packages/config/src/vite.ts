import react from '@vitejs/plugin-react';
import { defineConfig, loadEnv, type UserConfig } from 'vite';

import { DEFAULT_BACKEND_URL } from './index.ts';

export function createSpaceFitViteConfig(port: number): ReturnType<typeof defineConfig> {
  return defineConfig(({ mode }): UserConfig => {
    const env = loadEnv(mode, process.cwd(), 'VITE_');
    const backendUrl = env.VITE_BACKEND_URL || DEFAULT_BACKEND_URL;

    return {
      plugins: [react()],
      server: {
        port,
        strictPort: true,
        proxy: {
          '/api': {
            target: backendUrl,
            changeOrigin: true,
          },
        },
      },
    };
  });
}
