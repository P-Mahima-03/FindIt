import React from 'react';

const STATUS_LABELS = {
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

export function TypeBadge({ type }) {
  const cls = type === 'LOST' ? 'badge badge-lost' : 'badge badge-found';
  return <span className={cls}>{type === 'LOST' ? 'Lost' : 'Found'}</span>;
}

export function StatusBadge({ status }) {
  const clsMap = {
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
  return <span className={clsMap[status] || 'badge badge-closed'}>{STATUS_LABELS[status] || status}</span>;
}

export function RoleBadge({ role }) {
  const map = {
    ADMIN: { label: 'Admin', cls: 'badge badge-admin' },
    MODERATOR: { label: 'Moderator', cls: 'badge badge-pending' },
    STAFF: { label: 'Staff', cls: 'badge badge-found' },
    STUDENT: { label: 'Student', cls: 'badge badge-user' },
  };
  const info = map[role] || { label: role || 'Student', cls: 'badge badge-user' };
  return <span className={info.cls}>{info.label}</span>;
}
