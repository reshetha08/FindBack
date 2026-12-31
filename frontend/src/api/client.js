import axios from "axios";

const rawBase = (import.meta.env.VITE_API_URL || "http://localhost:8080").replace(/\/+$/, "");

export const TOKEN_KEY = "findback_access_token";

let unauthorizedHandler = null;

export function setUnauthorizedHandler(fn) {
  unauthorizedHandler = fn;
}

const api = axios.create({
  baseURL: `${rawBase}/api/v1`,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const url = error?.config?.url || "";
    const isAuthCall =
      url.startsWith("/auth/login") ||
      url.startsWith("/auth/register") ||
      url.startsWith("/auth/verify");

    if (status === 401 && !isAuthCall && localStorage.getItem(TOKEN_KEY)) {
      if (unauthorizedHandler) {
        unauthorizedHandler();
      }
    }
    return Promise.reject(error);
  }
);

export function extractApiError(error, fallback = "Something went wrong. Please try again.") {
  const response = error?.response;
  if (!response) {
    return {
      message: "Could not reach the server. Check that the backend is running.",
      fieldErrors: {},
      status: 0,
    };
  }

  const data = response.data || {};
  let message = data.detail || data.title || fallback;
  const fieldErrors = data.errors && typeof data.errors === "object" ? data.errors : {};

  if (response.status === 429) {
    const retryAfter = response.headers?.["retry-after"];
    if (retryAfter) {
      message = `${message} (Retry after ${retryAfter}s.)`;
    }
  }

  return { message, fieldErrors, status: response.status };
}

export default api;
