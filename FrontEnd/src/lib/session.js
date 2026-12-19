const TOKEN_KEY = 'nexus_token';
const USER_KEY = 'nexus_user';

export function saveSession(auth) {
  sessionStorage.setItem(TOKEN_KEY, auth.token);
  sessionStorage.setItem(USER_KEY, JSON.stringify(auth));
}

export function getToken() {
  return sessionStorage.getItem(TOKEN_KEY);
}

export function getSession() {
  try {
    return JSON.parse(sessionStorage.getItem(USER_KEY));
  } catch {
    return null;
  }
}

export function clearSession() {
  sessionStorage.removeItem(TOKEN_KEY);
  sessionStorage.removeItem(USER_KEY);
}
