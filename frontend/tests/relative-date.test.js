import test from 'node:test';
import assert from 'node:assert/strict';
import { formatRelativeDate, formatItemAge, formatAbsoluteDate } from '../src/lib/relative-date.js';

const NOW = new Date(2026, 11, 31, 14, 0, 0);

test('formats today, yesterday, and days up to 7 days ago', () => {
  assert.equal(formatRelativeDate('2026-12-31', NOW), 'Today');
  assert.equal(formatRelativeDate('2026-12-30', NOW), 'Yesterday');
  assert.equal(formatRelativeDate('2026-12-29', NOW), '2 days ago');
  assert.equal(formatRelativeDate('2026-12-28', NOW), '3 days ago');
  assert.equal(formatRelativeDate('2026-12-24', NOW), '7 days ago');
});

test('retains absolute date for dates older than 7 days and future dates', () => {
  assert.equal(formatRelativeDate('2026-12-23', NOW), '2026-12-23');
  assert.equal(formatRelativeDate('2025-01-05', NOW), '2025-01-05');
  assert.equal(formatRelativeDate('2027-01-02', NOW), '2027-01-02');
});

test('handles missing, blank, and invalid dates safely', () => {
  assert.equal(formatRelativeDate(null, NOW), '');
  assert.equal(formatRelativeDate(undefined, NOW), '');
  assert.equal(formatRelativeDate('', NOW), '');
  assert.equal(formatRelativeDate('   ', NOW), '');
  assert.equal(formatRelativeDate('not-a-date', NOW), 'not-a-date');
  assert.equal(formatRelativeDate('2026-02-30', NOW), '2026-02-30');
});

test('handles ISO timestamp strings consistently by local calendar day', () => {
  const localYesterday = new Date(2026, 11, 30, 9, 30, 0).toISOString();
  assert.equal(formatRelativeDate(localYesterday, NOW), 'Yesterday');
});

test('formats item age across days, weeks, months, and years', () => {
  assert.equal(formatItemAge('2026-12-31T08:00:00', NOW), 'Today');
  assert.equal(formatItemAge('2026-12-30T23:00:00', NOW), 'Yesterday');
  assert.equal(formatItemAge('2026-12-28T10:00:00', NOW), '3 days ago');
  assert.equal(formatItemAge('2026-12-17T10:00:00', NOW), '2 weeks ago');
  assert.equal(formatItemAge('2026-11-30T10:00:00', NOW), '1 month ago');
  assert.equal(formatItemAge('2026-10-01T10:00:00', NOW), '3 months ago');
  assert.equal(formatItemAge('2025-12-31T10:00:00', NOW), '1 year ago');
  assert.equal(formatItemAge('2024-06-01T10:00:00', NOW), '2 years ago');
});

test('handles future, missing, and invalid item age values safely', () => {
  assert.equal(formatItemAge('2027-01-05T10:00:00', NOW), '2027-01-05');
  assert.equal(formatItemAge(null, NOW), '');
  assert.equal(formatItemAge(undefined, NOW), '');
  assert.equal(formatItemAge('', NOW), '');
  assert.equal(formatItemAge('invalid-date', NOW), '');
  assert.equal(formatItemAge('2026-02-30', NOW), '');
  assert.equal(formatAbsoluteDate('2026-12-28T10:00:00'), '2026-12-28');
  assert.equal(formatAbsoluteDate('invalid-date'), '');
  assert.equal(formatAbsoluteDate(null), '');
});
