const APP_BASES = {
  portal: "/",
  unauth: "/unauth/",
  review: "/review/",
};

function cleanPath(path = "/") {
  return path.startsWith("/") ? path : `/${path}`;
}

function joinUrl(base, path) {
  const normalizedBase = String(base || "/").replace(/\/+$/, "");
  const normalizedPath = cleanPath(path);
  if (!normalizedBase) return normalizedPath;
  return `${normalizedBase}${normalizedPath}`;
}

export function appUrl(appName, path = "/") {
  return joinUrl(APP_BASES[appName], path);
}

export function goToApp(appName, path = "/") {
  window.location.assign(appUrl(appName, path));
}
