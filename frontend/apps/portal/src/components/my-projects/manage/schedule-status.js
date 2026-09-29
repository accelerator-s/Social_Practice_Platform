// Compare calendar dates in the platform's business timezone, including the end day.
export function scheduleToday(now = new Date()) {
  const parts = new Intl.DateTimeFormat("en-US", {
    timeZone: "Asia/Shanghai", year: "numeric", month: "2-digit", day: "2-digit",
  }).formatToParts(now);
  const part = (type) => parts.find((value) => value.type === type).value;
  return `${part("year")}-${part("month")}-${part("day")}`;
}

function validDate(value) {
  if (typeof value !== "string" || !/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const date = new Date(`${value}T00:00:00Z`);
  return Number.isFinite(date.getTime()) && date.toISOString().slice(0, 10) === value;
}

export function scheduleStatus(item, today = scheduleToday()) {
  if (item.done === true) return "completed";
  const end = item.endDate || item.date;
  if (!validDate(item.date) || !validDate(end) || end < item.date) return "unscheduled";
  if (today < item.date) return "upcoming";
  if (today > end) return "ended";
  return "ongoing";
}
