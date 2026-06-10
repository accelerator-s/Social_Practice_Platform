export const LIGHT_ACTIVITY_PLACEHOLDER = "/img/activity-placeholder-light.svg";
export const DARK_ACTIVITY_PLACEHOLDER = "/img/activity-placeholder-dark.svg";
export const DEFAULT_ACTIVITY_IMAGE = LIGHT_ACTIVITY_PLACEHOLDER;

const ACTIVITY_IMAGE_FIELDS = [
  "image",
  "imageUrl",
  "cover",
  "thumbnail",
  "poster",
  "photo",
  "picture",
  "media",
  "mediaUrl",
  "images",
  "gallery",
  "resources",
  "assets",
];

const RESOURCE_URL_FIELDS = [
  "url",
  "src",
  "path",
  "href",
  "image",
  "imageUrl",
  "cover",
  "thumbnail",
  "poster",
];

function isImageResource(src) {
  if (typeof src !== "string" || !src.trim()) return false;
  const clean = src.trim().split("?")[0].split("#")[0];
  return (
    clean.startsWith("/") ||
    clean.startsWith("data:image/") ||
    /^https?:\/\//i.test(clean) ||
    /\.(avif|gif|jpe?g|png|svg|webp)$/i.test(clean)
  );
}

function currentTheme() {
  if (typeof document === "undefined") return "light";
  return document.documentElement.dataset.theme === "dark" ? "dark" : "light";
}

export function activityPlaceholderImage(theme = currentTheme()) {
  return theme === "dark"
    ? DARK_ACTIVITY_PLACEHOLDER
    : LIGHT_ACTIVITY_PLACEHOLDER;
}

export function isActivityPlaceholder(src) {
  const clean = String(src || "").split("?")[0].split("#")[0];
  return (
    clean === LIGHT_ACTIVITY_PLACEHOLDER ||
    clean === DARK_ACTIVITY_PLACEHOLDER
  );
}

export function collectImageCandidates(value, out = [], depth = 0) {
  if (!value || depth > 4) return out;
  if (typeof value === "string") {
    if (isImageResource(value)) out.push(value.trim());
    return out;
  }
  if (Array.isArray(value)) {
    value.forEach((item) => collectImageCandidates(item, out, depth + 1));
    return out;
  }
  if (typeof value === "object") {
    RESOURCE_URL_FIELDS.forEach((field) => {
      collectImageCandidates(value[field], out, depth + 1);
    });
  }
  return out;
}

export function projectImageCandidates(location = {}, theme) {
  const source = location || {};
  const candidates = [];
  ACTIVITY_IMAGE_FIELDS.forEach((field) => {
    collectImageCandidates(source[field], candidates);
  });
  candidates.push(activityPlaceholderImage(theme));
  return [...new Set(candidates)];
}

export function activityImageCandidates(activity = {}, theme) {
  return projectImageCandidates(activity, theme);
}

export function hoverImageCandidates(activity = {}, theme) {
  return activityImageCandidates(activity, theme);
}

function activityDateValue(activity) {
  const value = Date.parse(activity && activity.date);
  return Number.isFinite(value) ? value : Number.POSITIVE_INFINITY;
}

export function selectPreviewActivity(activities = []) {
  const sorted = activities.filter(Boolean).slice().sort((a, b) => {
    const dateDiff = activityDateValue(a) - activityDateValue(b);
    if (dateDiff !== 0) return dateDiff;
    return String(a.title || "").localeCompare(String(b.title || ""), "zh-CN");
  });
  if (!sorted.length) return null;

  const today = new Date();
  today.setHours(0, 0, 0, 0);
  return (
    sorted.find((activity) => activityDateValue(activity) >= today.getTime()) ||
    sorted[0]
  );
}
