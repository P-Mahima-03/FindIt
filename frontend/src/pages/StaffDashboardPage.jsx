import React, { useEffect, useState, useRef } from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';
import {
  ClipboardCheck,
  PackageSearch,
  CheckCircle2,
  Handshake,
  Clock,
  Activity,
  X,
  Check,
  Ban,
  BadgeCheck,
} from 'lucide-react';
import { api } from '../api';
import {downloadCsv} from '../lib/csv-export.js';
import {normalizeHandover} from '../lib/handover-input.js';
import {searchRows} from '../lib/queue-search.js';
import { useToast } from '../context/ToastContext';
import { StatusBadge, TypeBadge } from '../components/StatusBadge';

export default function StaffDashboardPage() {
  const toast = useToast();
  const [tab, setTab] = useState('verification');
  const [itemQuery,setItemQuery]=useState('');
  const [itemFilter, setItemFilter] = useState('pending_verification');

  const [stats, setStats] = useState(null);
  const [items, setItems] = useState([]);
  const [claims, setClaims] = useState([]);
  const [handovers, setHandovers] = useState([]);
  const [activity, setActivity] = useState([]);
  const [loading, setLoading] = useState(true);

  // Modals
  const [verifyTarget, setVerifyTarget] = useState(null);
  const [verifyNotes, setVerifyNotes] = useState('');
  const [statusTarget, setStatusTarget] = useState(null);
  const [nextStatus, setNextStatus] = useState('READY_FOR_HANDOVER');
  const [statusNotes, setStatusNotes] = useState('');
  const [handoverTarget, setHandoverTarget] = useState(null); // { mode: 'item'|'claim', target }
  const [handoverForm, setHandoverForm] = useState({
    recipientName: '',
    recipientEmail: '',
    studentIdNumber: '',
    handoverNote: '',
  });
  const [saving, setSaving] = useState(false);

  const loadVersion=useRef(0);
  const loadAll = async (filterOverride) => {
    const version=++loadVersion.current;
    setLoading(true);
    const activeFilter = filterOverride ?? itemFilter;
    try {
      const [s, it, cl, ho, act] = await Promise.all([
        api.getStaffStats(),
        api.getStaffItems(activeFilter),
        api.getStaffClaims(),
        api.getStaffHandovers(),
        api.getStaffActivity(),
      ]);
      if(version!==loadVersion.current)return;
      setStats(s);
      setItems(it || []);
      setClaims(cl || []);
      setHandovers(ho || []);
      setActivity(act || []);
    } catch (err) {
      if(version===loadVersion.current)toast.error(err.message || 'Failed to load staff dashboard.');
    } finally {
      if(version===loadVersion.current)setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
    return()=>{loadVersion.current++;};
  }, [itemFilter]);

  const handleVerify = async (e) => {
    e.preventDefault();
    if (!verifyTarget || saving) return;
    setSaving(true);
    try {
      await api.staffVerifyItem(verifyTarget.id, verifyNotes.trim());
      toast.success('Item verified and logged at helpdesk.');
      setVerifyTarget(null);
      setVerifyNotes('');
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleStatusUpdate = async (e) => {
    e.preventDefault();
    if (!statusTarget || saving) return;
    setSaving(true);
    try {
      await api.staffUpdateItemStatus(statusTarget.id, nextStatus, statusNotes.trim());
      toast.success(`Item status updated to ${nextStatus}.`);
      setStatusTarget(null);
      setStatusNotes('');
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const openHandover = (mode, target) => {
    setHandoverTarget({ mode, target });
    setHandoverForm({
      recipientName: mode === 'claim' ? target.claimantName || '' : '',
      recipientEmail: mode === 'claim' ? target.claimantEmail || '' : '',
      studentIdNumber: '',
      handoverNote: 'Student ID verified in person at campus helpdesk.',
    });
  };

  const handleHandover = async (e) => {
    e.preventDefault();
    if (!handoverTarget || saving) return;
    setSaving(true);
    try {
      const payload=normalizeHandover(handoverForm);
      if (handoverTarget.mode === 'claim') {
        await api.staffHandoverClaim(handoverTarget.target.id, payload);
      } else {
        await api.staffHandoverItem(handoverTarget.target.id, payload);
      }
      toast.success('Handover completed and recorded.');
      setHandoverTarget(null);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleReviewClaim = async (claimId, status) => {
    if(saving)return;
    setSaving(true);
    try {
      await api.staffReviewClaim(
        claimId,
        status,
        status === 'APPROVED'
          ? 'Approved by helpdesk staff. Ready for student ID verification & handover.'
          : 'Ownership details did not match item on file.'
      );
      toast.success(`Claim ${status.toLowerCase()}.`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {setSaving(false);}
  };

  const chartData = stats
    ? [
        { name: 'Pending Verify', value: stats.pendingVerification },
        { name: 'New Found', value: stats.newlyReportedFound },
        { name: 'Verified', value: stats.verifiedItems },
        { name: 'Pending Handover', value: stats.pendingHandovers },
        { name: 'Handed Over', value: stats.completedHandovers },
      ]
    : [];

  return (
    <div className="dashboard-stack">
      <div className="welcome-banner">
        <div>
          <span className="eyebrow eyebrow-light">HELPDESK OPERATIONS</span>
          <h2>Campus Verification & Handover Desk</h2>
          <p>
            Review newly reported found items, verify student identities, process assigned claims,
            and record official item handovers.
          </p>
        </div>
        <div className="welcome-actions">
          <button type="button" className="btn btn-cream btn-sm" onClick={() => setTab('handovers')}>
            Pending Handovers ({stats?.approvedClaimsAwaitingHandover ?? 0})
          </button>
        </div>
      </div>

      {stats && (
        <div className="kpi-grid">
          <div className="kpi-card kpi-amber">
            <div className="kpi-top">
              <span className="kpi-label">Pending Verification</span>
              <div className="kpi-icon"><Clock size={18} /></div>
            </div>
            <div className="kpi-value">{stats.pendingVerification}</div>
            <div className="kpi-sub">Items awaiting staff check</div>
          </div>
          <div className="kpi-card kpi-sage">
            <div className="kpi-top">
              <span className="kpi-label">Newly Found</span>
              <div className="kpi-icon"><PackageSearch size={18} /></div>
            </div>
            <div className="kpi-value">{stats.newlyReportedFound}</div>
            <div className="kpi-sub">Unverified found reports</div>
          </div>
          <div className="kpi-card kpi-forest">
            <div className="kpi-top">
              <span className="kpi-label">Verified Items</span>
              <div className="kpi-icon"><ClipboardCheck size={18} /></div>
            </div>
            <div className="kpi-value">{stats.verifiedItems}</div>
            <div className="kpi-sub">Logged at helpdesk</div>
          </div>
          <div className="kpi-card kpi-terracotta">
            <div className="kpi-top">
              <span className="kpi-label">Pending Handovers</span>
              <div className="kpi-icon"><Handshake size={18} /></div>
            </div>
            <div className="kpi-value">{stats.pendingHandovers}</div>
            <div className="kpi-sub">{stats.approvedClaimsAwaitingHandover} approved claims</div>
          </div>
          <div className="kpi-card kpi-emerald">
            <div className="kpi-top">
              <span className="kpi-label">Completed Handovers</span>
              <div className="kpi-icon"><CheckCircle2 size={18} /></div>
            </div>
            <div className="kpi-value">{stats.completedHandovers}</div>
            <div className="kpi-sub">Successfully returned</div>
          </div>
        </div>
      )}

      {stats && (
        <div className="panel">
          <div className="panel-head">
            <div>
              <h3>Helpdesk Pipeline Overview</h3>
              <p className="muted-xs">Current workload across verification and handover stages</p>
            </div>
          </div>
          <div style={{ width: '100%', height: 220 }}>
            <ResponsiveContainer>
              <BarChart data={chartData} margin={{ top: 8, right: 12, left: -20, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e6e4db" />
                <XAxis dataKey="name" tick={{ fill: '#5f6f67', fontSize: 12 }} />
                <YAxis allowDecimals={false} tick={{ fill: '#5f6f67', fontSize: 12 }} />
                <Tooltip contentStyle={{ borderRadius: 10, border: '1px solid #e0ddd2', fontSize: 12 }} />
                <Bar dataKey="value" name="Items" fill="#1b4d3e" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      <div className="tabs-bar">
        {[
          { key: 'verification', label: 'Items & Verification', icon: ClipboardCheck, count: items.length },
          { key: 'handovers', label: 'Handovers', icon: Handshake, count: handovers.length },
          { key: 'claims', label: 'Claims Queue', icon: Clock, count: claims.length },
          { key: 'activity', label: 'Activity History', icon: Activity, count: activity.length },
        ].map(({ key, label, icon: Icon, count }) => (
          <button
            key={key}
            type="button"
            className={`tab-pill ${tab === key ? 'is-active' : ''}`}
            onClick={() => setTab(key)}
          >
            <Icon size={16} />
            <span>{label}</span>
            <span className="tab-count subtle">{count}</span>
          </button>
        ))}
      </div>

      {loading ? (
        <div className="panel skeleton-card" style={{ height: 280 }} />
      ) : tab === 'verification' ? (
        <div className="panel">
          <div className="panel-head">
            <h3>Submitted Items</h3>
            <input type="search" aria-label="Search staff items" placeholder="Item, location or category" value={itemQuery} onChange={e=>setItemQuery(e.target.value)}/>
            <select
              value={itemFilter}
              onChange={(e) => setItemFilter(e.target.value)}
              aria-label="Filter staff items"
            >
              <option value="pending_verification">Pending Verification</option>
              <option value="newly_found">Newly Reported Found</option>
              <option value="verified">Verified</option>
              <option value="pending_handover">Pending Handover</option>
              <option value="handed_over">Completed Handovers</option>
              <option value="all">All Items</option>
            </select>
          </div>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Item</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Verification</th>
                  <th style={{ textAlign: 'right' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {searchRows(items,itemQuery,['id','title','location','category']).map((item) => (
                  <tr key={item.id}>
                    <td>
                      <div className="table-title">{item.title}</div>
                      <div className="muted-xs">{item.location} · {item.reporterName}</div>
                    </td>
                    <td><TypeBadge type={item.type} /></td>
                    <td><StatusBadge status={item.status} /></td>
                    <td>
                      {item.staffVerified ? (
                        <span className="badge badge-found"><BadgeCheck size={12} /> Verified</span>
                      ) : (
                        <span className="badge badge-pending">Unverified</span>
                      )}
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <div className="row-actions">
                        {!item.staffVerified && item.status !== 'RESTRICTED' && (
                          <button
                            type="button"
                            className="btn btn-primary btn-xs"
                            onClick={() => {
                              setVerifyTarget(item);
                              setVerifyNotes('');
                            }}
                          >
                            Verify
                          </button>
                        )}
                        {item.status !== 'RESTRICTED' && item.status !== 'HANDED_OVER' && (
                          <>
                            <button
                              type="button"
                              className="btn btn-secondary btn-xs"
                              onClick={() => {
                                setStatusTarget(item);
                                setNextStatus(item.status === 'OPEN' ? 'VERIFIED' : 'READY_FOR_HANDOVER');
                                setStatusNotes('');
                              }}
                            >
                              Status
                            </button>
                            <button
                              type="button"
                              className="btn btn-secondary btn-xs"
                              onClick={() => openHandover('item', item)}
                            >
                              Handover
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
                {searchRows(items,itemQuery,['id','title','location','category']).length === 0 && (
                  <tr>
                    <td colSpan={5} style={{ textAlign: 'center', padding: 26 }} className="muted-xs">
                      No items match this queue filter.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      ) : tab === 'handovers' ? (
        <div className="panel">
          <div className="panel-head">
            <h3>Pending & Completed Handovers</h3>
            <button className="btn btn-secondary btn-sm" disabled={!handovers.length} onClick={()=>downloadCsv("handover-summary.csv",["Claim ID","Item","Status","Handover date"],handovers.map(c=>[c.id,c.itemTitle,c.status,c.handoverAt]))}>Export summary</button>
            <span className="muted-xs">Verify student ID before releasing any item</span>
          </div>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Item</th>
                  <th>Claimant</th>
                  <th>Status</th>
                  <th>Student ID / Handover</th>
                  <th style={{ textAlign: 'right' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {handovers.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <div className="table-title">{c.itemTitle}</div>
                      <div className="muted-xs">{c.itemLocation}</div>
                    </td>
                    <td>
                      <div>{c.claimantName}</div>
                      <div className="muted-xs">{c.claimantEmail}</div>
                    </td>
                    <td><StatusBadge status={c.status} /></td>
                    <td className="muted-xs">
                      {c.handoverVerified ? (
                        <div>
                          <strong>{c.handoverStudentId}</strong> · {c.handoverByName}
                          <div>{c.handoverAt ? new Date(c.handoverAt).toLocaleDateString() : ''}</div>
                        </div>
                      ) : (
                        'Awaiting pickup'
                      )}
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      {c.status === 'APPROVED' ? (
                        <button
                          type="button"
                          className="btn btn-primary btn-xs"
                          onClick={() => openHandover('claim', c)}
                        >
                          Verify ID & Handover
                        </button>
                      ) : (
                        <span className="muted-xs">Completed</span>
                      )}
                    </td>
                  </tr>
                ))}
                {handovers.length === 0 && (
                  <tr>
                    <td colSpan={5} style={{ textAlign: 'center', padding: 26 }} className="muted-xs">
                      No approved or completed handovers yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      ) : tab === 'claims' ? (
        <div className="panel">
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Item</th>
                  <th>Claimant</th>
                  <th>Proof</th>
                  <th>Status</th>
                  <th style={{ textAlign: 'right' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {claims.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <div className="table-title">{c.itemTitle}</div>
                      <div className="muted-xs">{c.itemLocation}</div>
                    </td>
                    <td>
                      <div>{c.claimantName}</div>
                      <div className="muted-xs">{c.claimantEmail}</div>
                    </td>
                    <td style={{ maxWidth: 260 }} className="muted-xs">{c.proof}</td>
                    <td><StatusBadge status={c.status} /></td>
                    <td style={{ textAlign: 'right' }}>
                      {c.status === 'PENDING' ? (
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn btn-primary btn-xs"
                            disabled={saving} onClick={() => handleReviewClaim(c.id, 'APPROVED')}
                          >
                            <Check size={13} /> Approve
                          </button>
                          <button
                            type="button"
                            className="btn btn-danger-outline btn-xs"
                            disabled={saving} onClick={() => handleReviewClaim(c.id, 'REJECTED')}
                          >
                            <Ban size={13} /> Reject
                          </button>
                        </div>
                      ) : c.status === 'APPROVED' ? (
                        <button
                          type="button"
                          className="btn btn-secondary btn-xs"
                          onClick={() => openHandover('claim', c)}
                        >
                          Handover
                        </button>
                      ) : (
                        <span className="muted-xs">—</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : (
        <div className="panel">
          <div className="activity-feed">
            {activity.map((entry) => (
              <div key={entry.id} className="activity-item">
                <div className="activity-dot" />
                <div className="activity-body">
                  <p>{entry.details}</p>
                  <span>
                    <strong className="muted-code">{entry.action}</strong> · {entry.actorName} ·{' '}
                    {new Date(entry.createdAt).toLocaleString()}
                  </span>
                </div>
              </div>
            ))}
            {activity.length === 0 && <div className="empty-state-sm">No staff activity recorded yet.</div>}
          </div>
        </div>
      )}

      {/* Verify Modal */}
      {verifyTarget && (
        <div className="modal-overlay" onClick={() => {if(!saving)setVerifyTarget(null);}}>
          <form className="modal modal-sm" onClick={(e) => e.stopPropagation()} onSubmit={handleVerify}>
            <button type="button" className="modal-close" onClick={() => {if(!saving)setVerifyTarget(null);}}><X size={20} /></button>
            <h3 className="modal-heading">Verify Item</h3>
            <p className="muted-sm">Confirm receipt & accuracy of <strong>{verifyTarget.title}</strong>.</p>
            <label className="field" style={{ marginTop: 14 }}>
              <span>Helpdesk storage / verification notes</span>
              <textarea
                rows={3}
                value={verifyNotes}
                onChange={(e) => setVerifyNotes(e.target.value)}
                placeholder="e.g. Logged in Shelf B2, condition matches photo."
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => {if(!saving)setVerifyTarget(null);}}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Verifying...' : 'Confirm Verification'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Status Update Modal */}
      {statusTarget && (
        <div className="modal-overlay" onClick={() => {if(!saving)setStatusTarget(null);}}>
          <form className="modal modal-sm" onClick={(e) => e.stopPropagation()} onSubmit={handleStatusUpdate}>
            <button type="button" className="modal-close" onClick={() => {if(!saving)setStatusTarget(null);}}><X size={20} /></button>
            <h3 className="modal-heading">Update Item Status</h3>
            <p className="muted-sm">Item: <strong>{statusTarget.title}</strong> (current: {statusTarget.status})</p>
            <label className="field" style={{ marginTop: 14 }}>
              <span>New status</span>
              <select value={nextStatus} onChange={(e) => setNextStatus(e.target.value)}>
                <option value="OPEN">Open</option>
                <option value="VERIFIED">Verified</option>
                <option value="READY_FOR_HANDOVER">Ready for Handover</option>
                <option value="CLAIMED">Claimed</option>
                <option value="CLOSED">Closed</option>
              </select>
            </label>
            <label className="field" style={{ marginTop: 10 }}>
              <span>Notes (optional)</span>
              <textarea rows={2} value={statusNotes} onChange={(e) => setStatusNotes(e.target.value)} />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => {if(!saving)setStatusTarget(null);}}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Updating...' : 'Update Status'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Handover Modal */}
      {handoverTarget && (
        <div className="modal-overlay" onClick={() => {if(!saving)setHandoverTarget(null);}}>
          <form className="modal modal-sm" onClick={(e) => e.stopPropagation()} onSubmit={handleHandover}>
            <button type="button" className="modal-close" onClick={() => {if(!saving)setHandoverTarget(null);}}><X size={20} /></button>
            <h3 className="modal-heading">Record Item Handover</h3>
            <p className="muted-sm">
              Item: <strong>{handoverTarget.mode === 'claim' ? handoverTarget.target.itemTitle : handoverTarget.target.title}</strong>
            </p>
            <label className="field" style={{ marginTop: 12 }}>
              <span>Recipient full name *</span>
              <input
                required
                maxLength={120}
                value={handoverForm.recipientName}
                onChange={(e) => setHandoverForm({ ...handoverForm, recipientName: e.target.value })}
              />
            </label>
            <label className="field" style={{ marginTop: 10 }}>
              <span>Recipient email</span>
              <input
                type="email"
                maxLength={180}
                value={handoverForm.recipientEmail}
                onChange={(e) => setHandoverForm({ ...handoverForm, recipientEmail: e.target.value })}
              />
            </label>
            <label className="field" style={{ marginTop: 10 }}>
              <span>Verified Student ID Number *</span>
              <input
                required
                placeholder="e.g. STU-2026-0419"
                maxLength={80}
                value={handoverForm.studentIdNumber}
                onChange={(e) => setHandoverForm({ ...handoverForm, studentIdNumber: e.target.value })}
              />
            </label>
            <label className="field" style={{ marginTop: 10 }}>
              <span>Handover notes</span>
              <textarea
                rows={2}
                maxLength={500}
                value={handoverForm.handoverNote}
                onChange={(e) => setHandoverForm({ ...handoverForm, handoverNote: e.target.value })}
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => {if(!saving)setHandoverTarget(null);}}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Recording...' : 'Complete Handover'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
