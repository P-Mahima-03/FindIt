export const STATUS_LABELS = {
  OPEN: 'Open',
  VERIFIED: 'Verified',
  CLAIM_PENDING: 'Claim Pending',
  CLAIMED: 'Claimed',
  READY_FOR_HANDOVER: 'Ready for Handover',
  HANDED_OVER: 'Handed Over',
  CLOSED: 'Closed',
  RESTRICTED: 'Restricted',
  PENDING: 'Pending',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  DISPUTED: 'Disputed',
  NONE: 'Clear',
  FLAGGED: 'Flagged',
};

const STATUS_CLASSES = {
  OPEN: 'badge badge-open',
  VERIFIED: 'badge badge-found',
  CLAIM_PENDING: 'badge badge-pending',
  CLAIMED: 'badge badge-recovered',
  READY_FOR_HANDOVER: 'badge badge-admin',
  HANDED_OVER: 'badge badge-recovered',
  CLOSED: 'badge badge-closed',
  RESTRICTED: 'badge badge-flagged',
  PENDING: 'badge badge-pending',
  APPROVED: 'badge badge-recovered',
  REJECTED: 'badge badge-lost',
  DISPUTED: 'badge badge-flagged',
  FLAGGED: 'badge badge-flagged',
  NONE: 'badge badge-closed',
};

export function getStatusBadgeInfo(status) {
  const key = typeof status === 'string' ? status.trim() : '';
  if (key && Object.hasOwn(STATUS_LABELS, key) && Object.hasOwn(STATUS_CLASSES, key)) {
    return { label: STATUS_LABELS[key], className: STATUS_CLASSES[key] };
  }
  return { label: 'Unknown', className: 'badge badge-closed' };
}
