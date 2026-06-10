export const DEFAULT_ACTIVITY_IMAGE = "/img/activity-placeholder.svg";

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

export function projectImageCandidates(location = {}) {
  const source = location || {};
  const candidates = [];
  ACTIVITY_IMAGE_FIELDS.forEach((field) => {
    collectImageCandidates(source[field], candidates);
  });
  candidates.push(DEFAULT_ACTIVITY_IMAGE);
  return [...new Set(candidates)];
}

export function activityImageCandidates(activity = {}) {
  return projectImageCandidates(activity);
}

export function hoverImageCandidates(activity = {}) {
  return activityImageCandidates(activity);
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
