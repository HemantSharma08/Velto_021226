import axios from 'axios';
import { API_BASE_URL } from '../utils/formatters';

const SESSION_KEY = 'solecraft_auth';

export function getStoredSession() {
  try {
    const raw = sessionStorage.getItem(SESSION_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function saveStoredSession(session) {
  try {
    if (session) {
      sessionStorage.setItem(SESSION_KEY, JSON.stringify(session));
    } else {
      sessionStorage.removeItem(SESSION_KEY);
    }
  } catch {
    // Ignore storage errors
  }
}

/**
 * Axios client configured for Bearer JWT authentication with the Spring Boot backend.
 * Note: Development flow stores the short-lived JWT in sessionStorage (cleared on tab close/logout);
 * for production deployments, prefer HttpOnly SameSite cookies at the API gateway/backend.
 */
const axiosClient = axios.create({
  baseURL: `${API_BASE_URL}/api/v1`,
  headers: {
    'Content-Type': 'application/json',
  },
  timeout: 15000,
});

let onUnauthorizedCallback = null;

export function registerUnauthorizedHandler(handler) {
  onUnauthorizedCallback = handler;
}

axiosClient.interceptors.request.use(
  (config) => {
    const session = getStoredSession();
    if (session?.accessToken) {
      config.headers.Authorization = `Bearer ${session.accessToken}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

axiosClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const url = error?.config?.url || '';
    const isAuthEndpoint = url.includes('/auth/login') || url.includes('/auth/register');

    if (status === 401 && !isAuthEndpoint) {
      saveStoredSession(null);
      if (onUnauthorizedCallback) {
        onUnauthorizedCallback();
      }
    }
    return Promise.reject(error);
  }
);

export default axiosClient;
