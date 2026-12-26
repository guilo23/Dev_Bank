import assert from 'node:assert/strict';
import { test } from 'node:test';
import {
  addMonths, formatCard, formatDate, parseMoney, withRunningBalance,
} from '../../main/resources/static/js/format.js';

test('parseMoney reads amounts as typed in Brazil', () => {
  assert.equal(parseMoney('1.234,56'), 1234.56);
  assert.equal(parseMoney('1234,5'), 1234.5);
  assert.equal(parseMoney('R$ 10'), 10);
  assert.equal(parseMoney('1.000'), 1000);
  assert.equal(parseMoney('12.34'), 12.34);
});

test('parseMoney rejects what is not an amount', () => {
  for (const text of ['', 'abc', '-5', '1,234', '10,', '1.23,45']) {
    assert.ok(Number.isNaN(parseMoney(text)), text);
  }
});

test('addMonths crosses the year in both directions', () => {
  assert.equal(addMonths('2026-12', 1), '2027-01');
  assert.equal(addMonths('2026-01', -1), '2025-12');
});

test('dates and card numbers are formatted', () => {
  assert.equal(formatDate('2026-01-31'), '31/01/2026');
  assert.equal(formatCard('9999000000000017'), '9999 0000 0000 0017');
});

test('withRunningBalance walks back from the current balance', () => {
  const lines = [
    { amount: 0.1, destinyAccountNumber: 'other' },
    { amount: 0.2, destinyAccountNumber: 'mine' },
    { amount: 100, destinyAccountNumber: 'mine' },
  ];

  const rows = withRunningBalance(lines, 'mine', 100.1);

  assert.deepEqual(rows.map((row) => row.balance), [100.1, 100.2, 100]);
  assert.deepEqual(rows.map((row) => row.isIncoming), [false, true, true]);
});
