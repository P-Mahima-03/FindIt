import React from 'react';
import { getStatusBadgeInfo } from '../lib/status-badge.js';

export function TypeBadge({ type }) {
  const cls = type === 'LOST' ? 'badge badge-lost' : 'badge badge-found';
  return <span className={cls}>{type === 'LOST' ? 'Lost' : 'Found'}</span>;
}

export function StatusBadge({ status }) {
  const { label, className } = getStatusBadgeInfo(status);
  return (
    <span className={className} aria-label={`Status: ${label}`}>
      {label}
    </span>
  );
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
