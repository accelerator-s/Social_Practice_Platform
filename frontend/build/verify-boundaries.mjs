// 安全边界静态检查（零依赖）。
// 计划第 10 节：
//   - portal 不得引用 workspace / review-console
//   - workspace 不得引用 review-console
//   - 任一 app 不得跨引用其他 app 的 src
//   - shared/ 内部不得引用任意 apps/
// 通过递归扫描每个 app 的 src/** 与 shared/**，正则提取 import / dynamic import / export from
// 的来源路径，解析相对路径与 @shared / @app 别名，断言无跨界引用。
//
// 这是静态扫描；真正的产物隔离由"四个独立入口 + tree-shaking"天然保证。本脚本用于
// 尽早拦截误引用。违规即 exit(1) 并打印 文件:行。

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const frontendRoot = path.resolve(here, "..");
const appsDir = path.resolve(frontendRoot, "apps");
const sharedDir = path.resolve(frontendRoot, "shared");

// app → 禁止出现在其 import 解析结果中的其他 app 目录名。
const FORBIDDEN = {
  portal: ["workspace", "review-console"],
  workspace: ["review-console"],
  "review-console": ["portal", "workspace"],
  showcase: [], // showcase 仅本地，可引用任意 app 的展示组件，不参与正式构建。
};

const SOURCE_EXT = new Set([".js", ".mjs", ".vue"]);
const IMPORT_RE =
  /(?:import|export)\s+(?:[\s\S]*?\s+from\s+)?["']([^"']+)["']|import\s*\(\s*["']([^"']+)["']\s*\)/g;

/** 递归收集源文件。 */
function collect(dir) {
  const out = [];
  if (!fs.existsSync(dir)) return out;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      if (entry.name === "node_modules") continue;
      out.push(...collect(full));
    } else if (SOURCE_EXT.has(path.extname(entry.name))) {
      out.push(full);
    }
  }
  return out;
}

/** 把一个 import 说明符解析成绝对路径（仅处理本仓库内的相对/别名引用）。 */
function resolveSpecifier(spec, fromFile) {
  if (spec.startsWith("@shared")) {
    return path.resolve(sharedDir, "." + spec.slice("@shared".length));
  }
  if (spec.startsWith("@app")) {
    // @app 指向"当前应用自己的 src"，天然不跨界，无需解析具体路径。
    return null;
  }
  if (spec.startsWith(".")) {
    return path.resolve(path.dirname(fromFile), spec);
  }
  // 裸模块（vue、three、gsap…）—— 第三方依赖，忽略。
  return null;
}

/** 找出 import 行号（用于报错定位）。 */
function lineOf(content, index) {
  return content.slice(0, index).split("\n").length;
}

const violations = [];

function scan(files, classify) {
  for (const file of files) {
    const content = fs.readFileSync(file, "utf8");
    IMPORT_RE.lastIndex = 0;
    let m;
    while ((m = IMPORT_RE.exec(content))) {
      const spec = m[1] || m[2];
      if (!spec) continue;
      const resolved = resolveSpecifier(spec, file);
      if (!resolved) continue;
      const problem = classify(resolved);
      if (problem) {
        violations.push(
          `${path.relative(frontendRoot, file)}:${lineOf(content, m.index)}  →  ${spec}  (${problem})`
        );
      }
    }
  }
}

// 1) 各 app：禁止解析到其他 app 的 src，且禁止解析到禁用清单中的 app。
for (const appName of Object.keys(FORBIDDEN)) {
  const appSrc = path.resolve(appsDir, appName, "src");
  const files = collect(appSrc);
  scan(files, (resolved) => {
    // 落在 apps/<other>/ 内？
    const rel = path.relative(appsDir, resolved);
    if (rel.startsWith("..") || path.isAbsolute(rel) === false) {
      const seg = rel.split(path.sep)[0];
      if (seg && seg !== appName && seg !== "..") {
        if (FORBIDDEN[appName].includes(seg)) {
          return `${appName} 不得引用 ${seg}`;
        }
        // 引用了其他 app（即便不在禁用清单，也属跨 app src 引用）。
        if (Object.keys(FORBIDDEN).includes(seg) && appName !== "showcase") {
          return `${appName} 跨引用了其他应用 ${seg} 的 src`;
        }
      }
    }
    return null;
  });
}

// 2) shared/ 内部禁止引用任意 apps/。
{
  const files = collect(sharedDir);
  scan(files, (resolved) => {
    const rel = path.relative(appsDir, resolved);
    const insideApps = !rel.startsWith("..") && !path.isAbsolute(rel);
    return insideApps ? "shared 不得引用 apps/" : null;
  });
}

if (violations.length) {
  console.error("✗ 跨边界引用检查未通过：\n");
  for (const v of violations) console.error("  " + v);
  console.error(`\n共 ${violations.length} 处违规。`);
  process.exit(1);
}

console.log("✓ 边界检查通过：portal / workspace / review-console / shared 无跨界引用。");
