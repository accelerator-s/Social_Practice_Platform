// 表单校验规则 —— 纯函数，无依赖、无副作用。供 BaseForm 与各应用复用。
// 每个工厂返回 (value) => 错误字符串 | null（null 表示通过）。
// 纯前端校验，不触发任何请求；后端鉴权与真实校验是未来后端的职责。

const isEmpty = (v) => v === undefined || v === null || String(v).trim() === "";

export function required(msg = "此项为必填") {
  return (value) => (isEmpty(value) ? msg : null);
}

export function email(msg = "请输入有效的邮箱地址") {
  const re = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
  return (value) => (isEmpty(value) || re.test(String(value)) ? null : msg);
}

export function minLen(n, msg) {
  return (value) =>
    isEmpty(value) || String(value).trim().length >= n
      ? null
      : msg || `至少需要 ${n} 个字符`;
}

export function maxLen(n, msg) {
  return (value) =>
    isEmpty(value) || String(value).length <= n
      ? null
      : msg || `不能超过 ${n} 个字符`;
}

export function pattern(re, msg = "格式不正确") {
  return (value) => (isEmpty(value) || re.test(String(value)) ? null : msg);
}

// 跑一个字段的规则数组，返回首个错误或 null。
export function runRules(rules, value) {
  for (const rule of rules || []) {
    const err = rule(value);
    if (err) return err;
  }
  return null;
}

// 跑整个 model 的规则表，返回 { field: errorString } 仅含出错字段。
export function validateModel(rules, model) {
  const errors = {};
  for (const field of Object.keys(rules || {})) {
    const err = runRules(rules[field], model ? model[field] : undefined);
    if (err) errors[field] = err;
  }
  return errors;
}
