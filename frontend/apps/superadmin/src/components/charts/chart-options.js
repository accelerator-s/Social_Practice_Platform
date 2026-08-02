// 图表 option 构建：纯函数，配色一律取当前 :root 的 CSS 变量，亮暗主题自适应。

export function readChartPalette() {
  const cs = getComputedStyle(document.documentElement);
  const v = (name, fallback) => cs.getPropertyValue(name).trim() || fallback;
  return {
    ink: v("--ink", "#173321"),
    inkSecondary: v("--ink-secondary", "#5f6672"),
    pencil: v("--pencil", "#007b23"),
    danger: v("--danger", "#dc2626"),
    border: v("--border", "#e5e7eb"),
    surface: v("--surface", "#ffffff"),
  };
}

// CSS 变量给的是十六进制色，环图的状态阶梯用透明度衍生。
function withAlpha(hex, alpha) {
  const m = /^#([0-9a-f]{3}|[0-9a-f]{6})$/i.exec(hex);
  if (!m) return hex;
  let raw = m[1];
  if (raw.length === 3) raw = raw.replace(/./g, (c) => c + c);
  const r = parseInt(raw.slice(0, 2), 16);
  const g = parseInt(raw.slice(2, 4), 16);
  const b = parseInt(raw.slice(4, 6), 16);
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

function baseTooltip(palette) {
  return {
    backgroundColor: palette.surface,
    borderColor: palette.border,
    textStyle: { color: palette.ink, fontSize: 12 },
  };
}

function categoryAxis(palette, data) {
  return {
    type: "category",
    data,
    axisLine: { lineStyle: { color: palette.border } },
    axisTick: { show: false },
    axisLabel: { color: palette.inkSecondary, fontSize: 11 },
  };
}

function valueAxis(palette) {
  return {
    type: "value",
    minInterval: 1,
    axisLabel: { color: palette.inkSecondary, fontSize: 11 },
    splitLine: { lineStyle: { color: palette.border } },
  };
}

const TREND_GRID = { left: 8, right: 8, top: 32, bottom: 4, containLabel: true };

export function requestTrendOption({ points, labels, palette }) {
  return {
    tooltip: { trigger: "axis", ...baseTooltip(palette) },
    legend: {
      top: 0,
      right: 0,
      itemWidth: 14,
      itemHeight: 8,
      textStyle: { color: palette.inkSecondary, fontSize: 11 },
    },
    grid: TREND_GRID,
    xAxis: categoryAxis(palette, points.map((p) => p.hour)),
    yAxis: valueAxis(palette),
    series: [
      {
        name: labels.requests,
        type: "line",
        data: points.map((p) => p.requests),
        smooth: true,
        symbol: "none",
        lineStyle: { color: palette.pencil, width: 2 },
        itemStyle: { color: palette.pencil },
        areaStyle: { color: withAlpha(palette.pencil, 0.12) },
      },
      {
        name: labels.errors,
        type: "line",
        data: points.map((p) => p.errors),
        smooth: true,
        symbol: "none",
        lineStyle: { color: palette.danger, width: 2 },
        itemStyle: { color: palette.danger },
      },
    ],
  };
}

export function visitTrendOption({ points, label, palette }) {
  return {
    tooltip: { trigger: "axis", ...baseTooltip(palette) },
    grid: TREND_GRID,
    xAxis: categoryAxis(palette, points.map((p) => p.date.slice(5))),
    yAxis: valueAxis(palette),
    series: [
      {
        name: label,
        type: "bar",
        data: points.map((p) => p.visits),
        barMaxWidth: 14,
        itemStyle: { color: withAlpha(palette.pencil, 0.75), borderRadius: [2, 2, 0, 0] },
      },
    ],
  };
}

export function userTrendOption({ points, label, palette }) {
  return {
    tooltip: { trigger: "axis", ...baseTooltip(palette) },
    grid: TREND_GRID,
    xAxis: categoryAxis(palette, points.map((p) => p.month)),
    yAxis: valueAxis(palette),
    series: [
      {
        name: label,
        type: "bar",
        data: points.map((p) => p.newUsers),
        barMaxWidth: 28,
        itemStyle: { color: withAlpha(palette.pencil, 0.75), borderRadius: [2, 2, 0, 0] },
      },
    ],
  };
}

// items 固定为 [待审, 已通过, 已驳回]，配色按状态阶梯对应。
export function reviewDonutOption({ items, palette }) {
  const colors = [withAlpha(palette.pencil, 0.4), palette.pencil, palette.danger];
  return {
    tooltip: { trigger: "item", ...baseTooltip(palette) },
    legend: {
      bottom: 0,
      itemWidth: 12,
      itemHeight: 8,
      textStyle: { color: palette.inkSecondary, fontSize: 11 },
    },
    series: [
      {
        type: "pie",
        radius: ["52%", "74%"],
        center: ["50%", "44%"],
        data: items.map((item, i) => ({ ...item, itemStyle: { color: colors[i] } })),
        label: { show: false },
        labelLine: { show: false },
        emphasis: { scaleSize: 4 },
      },
    ],
  };
}
