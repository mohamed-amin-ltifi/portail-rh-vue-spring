import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': process.env.API_URL || 'http://localhost:8080',
      // Swagger UI and OpenAPI spec served by Spring Boot
      '/swagger-ui': process.env.API_URL || 'http://localhost:8080',
      '/v3/api-docs': process.env.API_URL || 'http://localhost:8080'
    }
  }
})
