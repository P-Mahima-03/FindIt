import test from 'node:test';
import assert from 'node:assert/strict';
import { getStatusBadgeInfo } from '../src/lib/status-badge.js';

test('maps every ItemStatus value to its existing label and badge class', () => {
  assert.deepEqual(getStatusBadgeInfo('OPEN'), { label: 'Open', className: 'badge badge-open' });
  assert.deepEqual(getStatusBadgeInfo('VERIFIED'), { label: 'Verified', className: 'badge badge-found' });
  assert.deepEqual(getStatusBadgeInfo('CLAIM_PENDING'), { label: 'Claim Pending', className: 'badge badge-pending' });
  assert.deepEqual(getStatusBadgeInfo('CLAIMED'), { label: 'Claimed', className: 'badge badge-recovered' });
  assert.deepEqual(getStatusBadgeInfo('READY_FOR_HANDOVER'), { label: 'Ready for Handover', className: 'badge badge-admin' });
  assert.deepEqual(getStatusBadgeInfo('HANDED_OVER'), { label: 'Handed Over', className: 'badge badge-recovered' });
  assert.deepEqual(getStatusBadgeInfo('CLOSED'), { label: 'Closed', className: 'badge badge-closed' });
  assert.deepEqual(getStatusBadgeInfo('RESTRICTED'), { label: 'Restricted', className: 'badge badge-flagged' });
});

test('preserves claim and moderation status badge mappings', () => {
  assert.deepEqual(getStatusBadgeInfo('PENDING'), { label: 'Pending', className: 'badge badge-pending' });
  assert.deepEqual(getStatusBadgeInfo('APPROVED'), { label: 'Approved', className: 'badge badge-recovered' });
  assert.deepEqual(getStatusBadgeInfo('REJECTED'), { label: 'Rejected', className: 'badge badge-lost' });
  assert.deepEqual(getStatusBadgeInfo('DISPUTED'), { label: 'Disputed', className: 'badge badge-flagged' });
  assert.deepEqual(getStatusBadgeInfo('FLAGGED'), { label: 'Flagged', className: 'badge badge-flagged' });
  assert.deepEqual(getStatusBadgeInfo('NONE'), { label: 'Clear', className: 'badge badge-closed' });
});

test('handles missing, blank, unknown, and prototype-key statuses safely', () => {
  for (const value of [null, undefined, '', '   ', 'UNKNOWN_STATUS', 'toString', 'constructor']) {
    assert.deepEqual(getStatusBadgeInfo(value), { label: 'Unknown', className: 'badge badge-closed' });
  }
});
