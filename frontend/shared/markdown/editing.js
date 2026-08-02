// Markdown 编辑命令的纯文本变换，供工具栏调用。
// 每个函数接收全文与选区，返回 { text, selStart, selEnd }，由编辑器负责回填与恢复光标。

/**
 * 行内包裹（加粗/斜体/行内代码/链接），已包裹则去包裹。
 * @param {string} text
 * @param {number} start
 * @param {number} end
 * @param {string} before
 * @param {string} [after]
 * @param {string} [placeholder] 无选区时的占位文本，插入后选中便于直接输入
 */
export function wrapSelection(text, start, end, before, after = before, placeholder = "") {
  const selected = text.slice(start, end);

  // 选区本身带着记号，或记号紧贴在选区外侧，都视为已包裹。
  if (
    selected.length >= before.length + after.length &&
    selected.startsWith(before) &&
    selected.endsWith(after)
  ) {
    const inner = selected.slice(before.length, selected.length - after.length);
    return {
      text: text.slice(0, start) + inner + text.slice(end),
      selStart: start,
      selEnd: start + inner.length,
    };
  }
  if (
    text.slice(start - before.length, start) === before &&
    text.slice(end, end + after.length) === after
  ) {
    return {
      text: text.slice(0, start - before.length) + selected + text.slice(end + after.length),
      selStart: start - before.length,
      selEnd: start - before.length + selected.length,
    };
  }

  const content = selected || placeholder;
  return {
    text: text.slice(0, start) + before + content + after + text.slice(end),
    selStart: start + before.length,
    selEnd: start + before.length + content.length,
  };
}

/**
 * 行首前缀切换（标题/引用/无序列表/有序列表）。
 * @param {string} text
 * @param {number} start
 * @param {number} end
 * @param {string|((index: number) => string)} prefix 固定前缀，或按行号生成（有序列表）
 * @param {RegExp} [detect] 识别已有前缀的正则（默认精确匹配 prefix 字符串）
 */
export function prefixLines(text, start, end, prefix, detect) {
  const lineStart = text.lastIndexOf("\n", start - 1) + 1;
  let lineEnd = text.indexOf("\n", end);
  if (lineEnd === -1) lineEnd = text.length;

  const lines = text.slice(lineStart, lineEnd).split("\n");
  const matcher =
    detect ||
    new RegExp("^" + String(prefix).replace(/[.*+?^${}()|[\]\\]/g, "\\$&"));
  const allPrefixed = lines.every((line) => matcher.test(line));

  const next = lines.map((line, index) =>
    allPrefixed
      ? line.replace(matcher, "")
      : (typeof prefix === "function" ? prefix(index) : prefix) + line
  );
  const replaced = next.join("\n");
  return {
    text: text.slice(0, lineStart) + replaced + text.slice(lineEnd),
    selStart: lineStart,
    selEnd: lineStart + replaced.length,
  };
}

/**
 * 插入块级片段（代码块/图片），保证与上下文之间有空行。
 * @param {string} text
 * @param {number} start
 * @param {number} end
 * @param {string} block 插入的片段
 * @param {[number, number]} [innerSelect] 片段内需要选中的相对区间（如图片 alt）
 */
export function insertBlock(text, start, end, block, innerSelect) {
  const before = text.slice(0, start);
  const after = text.slice(end);
  const lead = before === "" || /\n\n$/.test(before) ? "" : /\n$/.test(before) ? "\n" : "\n\n";
  const tail = after === "" || /^\n\n/.test(after) ? "" : /^\n/.test(after) ? "\n" : "\n\n";

  const insertAt = start + lead.length;
  return {
    text: before + lead + block + tail + after,
    selStart: insertAt + (innerSelect ? innerSelect[0] : block.length),
    selEnd: insertAt + (innerSelect ? innerSelect[1] : block.length),
  };
}

/**
 * 代码块：有选区则包成 fence，无选区插入空 fence 并把光标停在中间。
 */
export function codeBlock(text, start, end) {
  const selected = text.slice(start, end);
  const body = "```\n" + (selected || "") + "\n```";
  const result = insertBlock(text, start, end, body, [4, 4 + (selected || "").length]);
  return result;
}
