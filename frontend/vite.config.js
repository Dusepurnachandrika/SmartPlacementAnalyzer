import { defineConfig, loadEnv } from "vite";
import react from "@vitejs/plugin-react";

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "");
  if (mode === "production") {
    const apiBaseUrl = env.VITE_API_BASE_URL?.trim();
    let parsedApiUrl;
    try {
      parsedApiUrl = new URL(apiBaseUrl);
    } catch {
      throw new Error("VITE_API_BASE_URL must be set to the HTTPS API origin for production builds.");
    }
    if (
      parsedApiUrl.protocol !== "https:" ||
      !parsedApiUrl.host ||
      parsedApiUrl.username ||
      parsedApiUrl.password ||
      parsedApiUrl.search ||
      parsedApiUrl.hash
    ) {
      throw new Error("VITE_API_BASE_URL must be an HTTPS API URL without credentials, query, or fragment.");
    }
  }

  return {
    plugins: [react()],
    server: {
      port: 5174,
      strictPort: true,
      proxy: {
        "/api": {
          target: "http://localhost:8080",
          changeOrigin: true,
        },
      },
    },
  };
});
