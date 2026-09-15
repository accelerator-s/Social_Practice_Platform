// 建针前预载针顶标签字体：等待上限 900ms，超时回退系统字体也可接受。
export async function ensureMapLabelFont() {
  if (
    typeof document === "undefined" ||
    !document.fonts ||
    !document.fonts.load
  ) {
    return;
  }
  try {
    await Promise.race([
      document.fonts.load("400 46px 'DunHuangFeiTianXingKai'"),
      new Promise((resolve) => setTimeout(resolve, 900)),
    ]);
  } catch (e) {
    /* font fallback is acceptable */
  }
}
