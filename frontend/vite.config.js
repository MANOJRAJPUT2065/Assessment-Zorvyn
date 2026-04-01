import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/auth": "http://localhost:8080",
      "/users": "http://localhost:8080",
      "/records": "http://localhost:8080",
      "/dashboard": "http://localhost:8080",
      "/health": "http://localhost:8080",
      "/v3": "http://localhost:8080",
      "/swagger-ui": "http://localhost:8080"
    }
  },
  build: {
    outDir: "../src/main/resources/static",
    emptyOutDir: true
  }
});
