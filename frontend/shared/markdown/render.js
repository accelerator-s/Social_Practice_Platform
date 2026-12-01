// 项目正文 Markdown 渲染单例。
//
// html:false 是唯一的 XSS 防线：原文中的任何 HTML 都会被当作字面文本转义输出，
// 后端按原文存取、不做清洗，因此这里绝对不能改成 html:true，也不要绕过
// markdown-it 直接拼 HTML。链接协议沿用 markdown-it 默认 validateLink，
// 已拦截 javascript:/vbscript:/file: 等危险协议。
import MarkdownIt from "markdown-it";

const md = new MarkdownIt({
  html: false,
  linkify: true,
  breaks: true,
});

// 正文里的链接一律新窗口打开，并断开 opener 引用。
const defaultLinkOpen =
  md.renderer.rules.link_open ||
  ((tokens, idx, options, env, self) => self.renderToken(tokens, idx, options));

md.renderer.rules.link_open = (tokens, idx, options, env, self) => {
  tokens[idx].attrSet("target", "_blank");
  tokens[idx].attrSet("rel", "noopener");
  return defaultLinkOpen(tokens, idx, options, env, self);
};

/**
 * @param {string} src Markdown 原文
 * @returns {string} 渲染后的 HTML（原文 HTML 已全部转义）
 */
export function renderMarkdown(src) {
  return md.render(typeof src === "string" ? src : "");
}

/**
 * 卡片摘要用的纯文本：只取解析后的文本节点，不经过 HTML 渲染。
 * @param {string} src Markdown 原文
 * @param {number} [max]
 */
export function markdownPlainText(src, max = 140) {
  const parts = [];
  md.parse(typeof src === "string" ? src : "", {}).forEach((token) => {
    if (token.type !== "inline") return;
    const text = (token.children || [])
      .filter((child) => child.type === "text" || child.type === "code_inline")
      .map((child) => child.content)
      .join("");
    if (text.trim()) parts.push(text.trim());
  });
  return parts.join(" ").slice(0, max);
}
