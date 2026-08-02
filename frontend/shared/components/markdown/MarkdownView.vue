<!-- Markdown 正文渲染。source 经 renderMarkdown 转义后输出，
     原文中的 HTML 是字面文本，安全性依赖 render.js 的 html:false。 -->
<template>
  <div class="markdown-view" v-html="html"></div>
</template>

<script>
import { renderMarkdown } from "../../markdown/render.js";

export default {
  name: "MarkdownView",
  props: {
    source: { type: String, default: "" },
  },
  computed: {
    html() {
      return renderMarkdown(this.source);
    },
  },
};
</script>

<style scoped>
.markdown-view {
  line-height: 1.8;
  color: var(--ink);
  overflow-wrap: break-word;
}
.markdown-view >>> h1,
.markdown-view >>> h2,
.markdown-view >>> h3,
.markdown-view >>> h4 {
  font-weight: 600;
  color: var(--pencil);
  margin: 1.6rem 0 0.6rem;
  line-height: 1.4;
}
.markdown-view >>> h1 {
  font-size: 1.6rem;
}
.markdown-view >>> h2 {
  font-size: 1.4rem;
}
.markdown-view >>> h3 {
  font-size: 1.2rem;
}
.markdown-view >>> h4 {
  font-size: 1.05rem;
}
.markdown-view >>> p {
  margin: 0 0 0.8rem;
}
.markdown-view >>> ul,
.markdown-view >>> ol {
  margin: 0 0 0.8rem;
  padding-left: 1.5rem;
}
.markdown-view >>> li {
  margin: 0.2rem 0;
}
.markdown-view >>> blockquote {
  font-size: 1.05rem;
  color: var(--pencil);
  margin: 1.6rem 0;
  padding: 0.8rem 1.2rem;
  border-left: 3px solid var(--pencil);
  border-radius: 0 var(--radius-sm) var(--radius-sm) 0;
  background: var(--accent-soft);
}
.markdown-view >>> blockquote p {
  margin: 0;
}
.markdown-view >>> img {
  display: block;
  max-width: 100%;
  margin: 1.6rem 0;
  border-radius: var(--radius-sm);
}
.markdown-view >>> a {
  color: var(--pencil);
  text-decoration: underline;
}
.markdown-view >>> code {
  font-family: "SFMono-Regular", Consolas, "Liberation Mono", monospace;
  font-size: 0.88em;
  padding: 0.1em 0.35em;
  border-radius: 4px;
  background: var(--surface);
  border: 1px solid var(--border);
}
.markdown-view >>> pre {
  margin: 1.2rem 0;
  padding: 0.9rem 1rem;
  border-radius: var(--radius-sm);
  background: var(--surface);
  border: 1px solid var(--border);
  overflow-x: auto;
}
.markdown-view >>> pre code {
  padding: 0;
  border: none;
  background: none;
}
.markdown-view >>> hr {
  margin: 1.6rem 0;
  border: none;
  border-top: 1px solid var(--border);
}
.markdown-view >>> table {
  width: 100%;
  margin: 1.2rem 0;
  border-collapse: collapse;
}
.markdown-view >>> th,
.markdown-view >>> td {
  padding: 0.4rem 0.6rem;
  border: 1px solid var(--border);
  text-align: left;
}
</style>
