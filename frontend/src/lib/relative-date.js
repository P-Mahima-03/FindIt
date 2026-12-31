const MS_PER_DAY = 86400000;
const ISO_DATE_RE = /^(\d{4})-(\d{2})-(\d{2})$/;

function toLocalDateParts(trimmed) {
  const match = ISO_DATE_RE.exec(trimmed);
  if (match) {
    const year = Number(match[1]);
    const month = Number(match[2]);
    const day = Number(match[3]);
    const check = new Date(year, month - 1, day);
    if (
      check.getFullYear() !== year ||
      check.getMonth() !== month - 1 ||
      check.getDate() !== day
    ) {
      return null;
    }
    return { year, month: month - 1, day, absolute: trimmed };
  }

  const parsed = new Date(trimmed);
  if (Number.isNaN(parsed.getTime())) return null;

  const year = parsed.getFullYear();
  const month = parsed.getMonth();
  const day = parsed.getDate();
  const absolute = `${year}-${String(month + 1).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
  return { year, month, day, absolute };
}

export function formatRelativeDate(value, now = new Date()) {
  if (value === null || value === undefined) return '';
  const trimmed = String(value).trim();
  if (!trimmed) return '';

  const parts = toLocalDateParts(trimmed);
  if (!parts) return trimmed;

  const targetUtc = Date.UTC(parts.year, parts.month, parts.day);
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const diffDays = Math.round((todayUtc - targetUtc) / MS_PER_DAY);

  if (diffDays < 0) return parts.absolute;
  if (diffDays === 0) return 'Today';
  if (diffDays === 1) return 'Yesterday';
  if (diffDays <= 7) return `${diffDays} days ago`;
  return parts.absolute;
}

export function formatAbsoluteDate(value) {
  if (value === null || value === undefined) return '';
  const trimmed = String(value).trim();
  if (!trimmed) return '';
  const parts = toLocalDateParts(trimmed);
  return parts ? parts.absolute : '';
}

export function formatItemAge(value, now = new Date()) {
  if (value === null || value === undefined) return '';
  const trimmed = String(value).trim();
  if (!trimmed) return '';

  const parts = toLocalDateParts(trimmed);
  if (!parts) return '';

  const targetUtc = Date.UTC(parts.year, parts.month, parts.day);
  const todayUtc = Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
  const diffDays = Math.round((todayUtc - targetUtc) / MS_PER_DAY);

  if (diffDays < 0) return parts.absolute;
  if (diffDays === 0) return 'Today';
  if (diffDays === 1) return 'Yesterday';
  if (diffDays < 14) return `${diffDays} days ago`;
  if (diffDays < 30) {
    const weeks = Math.floor(diffDays / 7);
    return `${weeks} week${weeks === 1 ? '' : 's'} ago`;
  }
  if (diffDays < 365) {
    const months = Math.floor(diffDays / 30);
    return `${months} month${months === 1 ? '' : 's'} ago`;
  }
  const years = Math.floor(diffDays / 365);
  return `${years} year${years === 1 ? '' : 's'} ago`;
}
