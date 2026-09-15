const filled = (value) => typeof value === "string" && !!value.trim();

export function validScheduleRow(row, locationCount) {
  if (!row || !filled(row.phase)) return false;
  const validDate = (value) => /^\d{4}-\d{2}-\d{2}$/.test(value || "") &&
    Number.isFinite(Date.parse(value)) && new Date(value).toISOString().slice(0, 10) === value;
  return validDate(row.date) && validDate(row.endDate) && row.date <= row.endDate &&
    Array.isArray(row.locations) && row.locations.length > 0 &&
    row.locations.every((seq) => Number.isInteger(seq) && seq >= 0 && seq < locationCount);
}

export function completeSteps(form) {
  const count = (form.locations || []).length;
  return [
    filled(form.name) && (Number(form.category) !== 9 || filled(form.categoryName)) && count > 0,
    filled(form.summary) && filled(form.content),
    (form.outcomesPlan || []).some(filled),
    (form.schedule || []).length > 0 && form.schedule.every((row) => validScheduleRow(row, count)),
  ];
}
