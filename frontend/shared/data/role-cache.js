const ROLE_KEY = "social-practice-role";
const COOKIE_MAX_AGE = 60 * 60 * 24 * 30;

export function getCachedRole() {
  try {
    const prefix = `${encodeURIComponent(ROLE_KEY)}=`;
    const hit = document.cookie.split("; ").find((cookie) => cookie.startsWith(prefix));
    return hit ? decodeURIComponent(hit.slice(prefix.length)) : "";
  } catch (e) {
    return "";
  }
}

export function setCachedRole(role) {
  try {
    if (role) {
      document.cookie = `${encodeURIComponent(ROLE_KEY)}=${encodeURIComponent(
        role
      )}; path=/; max-age=${COOKIE_MAX_AGE}; SameSite=Lax`;
    } else {
      document.cookie = `${encodeURIComponent(ROLE_KEY)}=; path=/; max-age=0; SameSite=Lax`;
    }
  } catch (e) {}
}
