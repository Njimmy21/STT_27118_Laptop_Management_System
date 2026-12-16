const BASE = 'http://localhost:8080/api';

export function getSession() {
  try {
    return JSON.parse(localStorage.getItem('session'));
  } catch {
    return null;
  }
}
export function saveSession(session) {
  localStorage.setItem('session', JSON.stringify(session));
}
export function clearSession() {
  localStorage.removeItem('session');
}

async function request(path, options = {}) {
  const session = getSession();
  const headers = { 'Content-Type': 'application/json' };
  if (session && session.token) {
    headers.Authorization = `Bearer ${session.token}`;
  }
  const res = await fetch(BASE + path, { ...options, headers });
  const text = await res.text();
  let data = text;
  try {
    data = JSON.parse(text);
  } catch {
    // the backend sometimes answers with plain text
  }
  if (res.status === 401 && session && path !== '/auth/login') {
    clearSession();
    window.location.reload();
  }
  if (!res.ok) {
    const message =
      typeof data === 'string' ? data : data.message || data.error || 'Request failed';
    throw new Error(message || `Error ${res.status}`);
  }
  return data;
}

export const api = {
  get: (path) => request(path),
  post: (path, body) => request(path, { method: 'POST', body: JSON.stringify(body) }),
  put: (path, body) => request(path, { method: 'PUT', body: JSON.stringify(body) }),
  patch: (path) => request(path, { method: 'PATCH' }),
  del: (path) => request(path, { method: 'DELETE' }),
};