// Resource URLs are restricted to our media routes; external links must be HTTP(S).
export function safeOutcomeUrl(value) {
  if (typeof value !== "string" || /[\u0000-\u0020\\]/.test(value)) return "";
  if (/^\/api\/outcomes\/\d+\/(?:versions\/\d+\/)?(resource|cover)$/.test(value)) return value;
  try {
    const url = new URL(value);
    return ["https:", "http:"].includes(url.protocol) && !url.username && !url.password ? url.href : "";
  } catch { return ""; }
}
import { markdownPlainText } from "../markdown/render.js";

// 成果类型对应的图标名，无封面卡片、上传面板共用。
export const OUTCOME_TYPE_ICONS = { image: "image", video: "video", article: "article", text: "text", link: "link" };

// 无封面卡片的摘要：说明优先，其次文档正文，文字成果去掉 Markdown 标记。
export function outcomeSummary(item, max = 140) {
  if (item.description) return String(item.description).slice(0, max);
  if (item.documentText) return String(item.documentText).slice(0, max);
  return markdownPlainText(item.content || "", max);
}

export function groupOutcomes(items) {
  const groups = new Map();
  items.forEach(item => {
    const key = item.category ? item.category.id : "uncategorized";
    if (!groups.has(key)) groups.set(key, { id: key, category: item.category, items: [] });
    groups.get(key).items.push(item);
  });
  return [...groups.values()];
}
