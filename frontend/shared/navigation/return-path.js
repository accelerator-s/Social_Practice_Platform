export function safeReturnPath(value) {
  if (typeof value !== "string" || value.length > 2048 || /[\\\r\n]/.test(value)) return null;
  if (!/^\/(?:zh|en|admin\/(?:zh|en)|superadmin\/(?:zh|en))(?:\/|\?|$)/.test(value)) return null;
  const url = new URL(value, "https://local.invalid");
  return url.origin === "https://local.invalid" ? url.pathname + url.search + url.hash : null;
}
