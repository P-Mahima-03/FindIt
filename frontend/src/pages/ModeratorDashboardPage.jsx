import React, { useEffect, useState, useRef } from 'react';
import {
  ResponsiveContainer,
  PieChart,
  Pie,
  Cell,
  Tooltip,
  Legend,
} from 'recharts';
import {
  Flag,
  ShieldAlert,
  Copy,
  Scale,
  Users,
  History,
  CheckCircle2,
  Ban,
  Lock,
  X,
} from 'lucide-react';
import { api } from '../api';
import {downloadCsv} from '../lib/csv-export.js';
import {searchRows} from '../lib/queue-search.js';
import { useToast } from '../context/ToastContext';
import { RoleBadge, StatusBadge, TypeBadge } from '../components/StatusBadge';

const PIE_COLORS = ['#c96f4a', '#9c2f2f', '#1b4d3e', '#d4a359'];

export default function ModeratorDashboardPage() {
  const toast = useToast();
  const [tab, setTab] = useState('flagged');
  const [queueQuery,setQueueQuery]=useState('');
  const [filter, setFilter] = useState('flagged');

  const [stats, setStats] = useState(null);
  const [items, setItems] = useState([]);
  const [duplicates, setDuplicates] = useState([]);
  const [disputes, setDisputes] = useState([]);
  const [users, setUsers] = useState([]);
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(true);

  const [modTarget, setModTarget] = useState(null); // { item, decision }
  const [modReason, setModReason] = useState('');
  const [disputeTarget, setDisputeTarget] = useState(null); // { claim, status }
  const [disputeNote, setDisputeNote] = useState('');
  const [saving, setSaving] = useState(false);

  const loadVersion=useRef(0);
  const loadAll = async (filterOverride) => {
    const version=++loadVersion.current;
    setLoading(true);
    const activeFilter = filterOverride ?? filter;
    try {
      const [s, it, dup, dis, usr, hist] = await Promise.all([
        api.getModeratorStats(),
        api.getModeratorItems(activeFilter),
        api.getModeratorDuplicates(),
        api.getDisputedClaims(),
        api.getModeratorUsers(),
        api.getModeratorActivity(),
      ]);
      if(version!==loadVersion.current)return;
      setStats(s);
      setItems(it || []);
      setDuplicates(dup || []);
      setDisputes(dis || []);
      setUsers(usr || []);
      setHistory(hist || []);
    } catch (err) {
      if(version===loadVersion.current)toast.error(err.message || 'Failed to load moderation desk.');
    } finally {
      if(version===loadVersion.current)setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
    return()=>{loadVersion.current++;};
  }, [filter]);

  const submitModeration = async (e) => {
    e.preventDefault();
    if(saving)return;
    if (!modTarget || modReason.trim().length < 5) {
      toast.error('Please provide at least 5 characters of moderation feedback.');
      return;
    }
    setSaving(true);
    try {
      await api.moderatorReviewItem(modTarget.item.id, modTarget.decision, modReason.trim());
      toast.success(`Report marked as ${modTarget.decision}.`);
      setModTarget(null);
      setModReason('');
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const submitDisputeResolution = async (e) => {
    e.preventDefault();
    if(saving)return;
    if (!disputeTarget || disputeNote.trim().length < 5) {
      toast.error('Please provide moderation feedback for this resolution.');
      return;
    }
    setSaving(true);
    try {
      await api.resolveDisputedClaim(disputeTarget.claim.id, disputeTarget.status, disputeNote.trim());
      toast.success(`Disputed claim resolved as ${disputeTarget.status}.`);
      setDisputeTarget(null);
      setDisputeNote('');
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const pieData = stats
    ? [
        { name: 'Flagged', value: stats.flaggedItems },
        { name: 'Restricted', value: stats.restrictedItems },
        { name: 'Approved', value: stats.approvedModerations },
        { name: 'Rejected', value: stats.rejectedModerations },
      ].filter((d) => d.value > 0)
    : [];

  return (
    <div className="dashboard-stack">
      <div className="welcome-banner">
        <div>
          <span className="eyebrow eyebrow-light">TRUST & MODERATION</span>
          <h2>Content Review & Dispute Desk</h2>
          <p>
            Review flagged listings, detect duplicate submissions, resolve disputed ownership claims,
            and keep the campus platform safe.
          </p>
        </div>
        <div className="welcome-actions">
          <button type="button" className="btn btn-cream btn-sm" onClick={() => setTab('disputes')}>
            Disputed Claims ({stats?.disputedClaims ?? 0})
          </button>
        </div>
      </div>

      {stats && (
        <div className="kpi-grid">
          <div className="kpi-card kpi-terracotta">
            <div className="kpi-top">
              <span className="kpi-label">Flagged Reports</span>
              <div className="kpi-icon"><Flag size={18} /></div>
            </div>
            <div className="kpi-value">{stats.flaggedItems}</div>
            <div className="kpi-sub">Awaiting review</div>
          </div>
          <div className="kpi-card kpi-amber">
            <div className="kpi-top">
              <span className="kpi-label">Duplicate Alerts</span>
              <div className="kpi-icon"><Copy size={18} /></div>
            </div>
            <div className="kpi-value">{stats.potentialDuplicates}</div>
            <div className="kpi-sub">Matched groups</div>
          </div>
          <div className="kpi-card kpi-terracotta">
            <div className="kpi-top">
              <span className="kpi-label">Disputed Claims</span>
              <div className="kpi-icon"><Scale size={18} /></div>
            </div>
            <div className="kpi-value">{stats.disputedClaims}</div>
            <div className="kpi-sub">Escalated conflicts</div>
          </div>
          <div className="kpi-card kpi-forest">
            <div className="kpi-top">
              <span className="kpi-label">Restricted Items</span>
              <div className="kpi-icon"><Lock size={18} /></div>
            </div>
            <div className="kpi-value">{stats.restrictedItems}</div>
            <div className="kpi-sub">Hidden/locked reports</div>
          </div>
          <div className="kpi-card kpi-sage">
            <div className="kpi-top">
              <span className="kpi-label">Users w/ Flags</span>
              <div className="kpi-icon"><Users size={18} /></div>
            </div>
            <div className="kpi-value">{stats.usersWithFlags}</div>
            <div className="kpi-sub">Monitor activity</div>
          </div>
        </div>
      )}

      {pieData.length > 0 && (
        <div className="panel">
          <div className="panel-head">
            <div>
              <h3>Moderation Breakdown</h3>
              <p className="muted-xs">Current distribution of moderation decisions</p>
            </div>
          </div>
          <div style={{ width: '100%', height: 220 }}>
            <ResponsiveContainer>
              <PieChart>
                <Pie data={pieData} dataKey="value" nameKey="name" cx="50%" cy="50%" innerRadius={52} outerRadius={82} paddingAngle={3}>
                  {pieData.map((_, idx) => (
                    <Cell key={idx} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip contentStyle={{ borderRadius: 10, border: '1px solid #e0ddd2', fontSize: 12 }} />
                <Legend wrapperStyle={{ fontSize: 12 }} />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>
      )}

      <div className="tabs-bar">
        {[
          { key: 'flagged', label: 'Flagged Queue', icon: ShieldAlert, count: items.length },
          { key: 'duplicates', label: 'Duplicates', icon: Copy, count: duplicates.length },
          { key: 'disputes', label: 'Disputed Claims', icon: Scale, count: disputes.length },
          { key: 'users', label: 'User Activity Watch', icon: Users, count: users.length },
          { key: 'history', label: 'Moderation History', icon: History, count: history.length },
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
      ) : tab === 'flagged' ? (
        <div className="panel">
          <div className="panel-head">
            <h3>Content Moderation Queue</h3>
            <button type="button" className="btn btn-secondary btn-sm" disabled={loading||saving} onClick={()=>loadAll()}>Refresh queue</button>
            <button type="button" className="btn btn-secondary btn-sm" onClick={()=>downloadCsv("moderation-queue.csv",["Report ID","Title","Type","Status"],searchRows(items,queueQuery,['id','title','location','flagReason']).map(i=>[i.id,i.title,i.type,i.status]))} disabled={!searchRows(items,queueQuery,['id','title','location','flagReason']).length}>Export queue</button>
            <input type="search" aria-label="Search moderation queue" placeholder="Report title or reason" value={queueQuery} onChange={e=>setQueueQuery(e.target.value)}/>
            <select value={filter} onChange={(e) => setFilter(e.target.value)} aria-label="Filter moderation queue">
              <option value="flagged">Flagged Items</option>
              <option value="restricted">Restricted Items</option>
              <option value="reviewed">Reviewed Items</option>
              <option value="all">All Listings</option>
            </select>
          </div>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Report</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Flag / Feedback</th>
                  <th style={{ textAlign: 'right' }}>Decision</th>
                </tr>
              </thead>
              <tbody>
                {searchRows(items,queueQuery,['id','title','location','flagReason']).map((item) => (
                  <tr key={item.id}>
                    <td>
                      <div className="table-title">{item.title}</div>
                      <div className="muted-xs">{item.reporterName} · {item.location}</div>
                    </td>
                    <td><TypeBadge type={item.type} /></td>
                    <td><StatusBadge status={item.status} /></td>
                    <td style={{ maxWidth: 260 }}>
                      {item.flagReason ? (
                        <span className="badge badge-flagged">{item.flagReason}</span>
                      ) : item.moderationNote ? (
                        <span className="muted-xs">{item.moderationNote}</span>
                      ) : (
                        <span className="muted-xs">—</span>
                      )}
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <div className="row-actions">
                        <button
                          type="button"
                          className="btn btn-primary btn-xs"
                          onClick={() => {
                            setModTarget({ item, decision: 'APPROVE' });
                            setModReason('Reviewed listing details and confirmed content complies with campus guidelines.');
                          }}
                        >
                          <CheckCircle2 size={13} /> Approve
                        </button>
                        <button
                          type="button"
                          className="btn btn-secondary btn-xs"
                          onClick={() => {
                            setModTarget({ item, decision: 'REJECT' });
                            setModReason('');
                          }}
                        >
                          <Ban size={13} /> Reject
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger-outline btn-xs"
                          onClick={() => {
                            setModTarget({ item, decision: 'RESTRICT' });
                            setModReason('');
                          }}
                        >
                          <Lock size={13} /> Restrict
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
                {searchRows(items,queueQuery,['id','title','location','flagReason']).length === 0 && (
                  <tr>
                    <td colSpan={5} style={{ textAlign: 'center', padding: 26 }} className="muted-xs">
                      No items in this moderation view.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      ) : tab === 'duplicates' ? (
        <div className="dashboard-stack">
          {duplicates.length === 0 ? (
            <div className="panel empty-state">
              <Copy size={28} className="muted-icon" />
              <h3>No duplicate groups detected</h3>
              <p>Potential duplicates sharing type, category, and similar titles will appear here automatically.</p>
            </div>
          ) : (
            duplicates.map((group) => (
              <div key={group.key} className="dup-group-card">
                <div className="dup-group-head">
                  <div>
                    <strong>Possible Duplicate Group</strong>
                    <div className="muted-xs">{group.reason}</div>
                  </div>
                  <span className="badge badge-pending">{group.items.length} reports</span>
                </div>
                <div className="dup-items-grid">
                  {group.items.map((item) => (
                    <div key={item.id} className="dup-mini-card">
                      <div className="badge-row">
                        <TypeBadge type={item.type} />
                        <StatusBadge status={item.status} />
                      </div>
                      <strong>{item.title}</strong>
                      <div className="muted-xs">{item.location} · {item.eventDate}</div>
                      <div className="muted-xs">By {item.reporterName}</div>
                      <div style={{ marginTop: 6 }}>
                        <button
                          type="button"
                          className="btn btn-danger-outline btn-xs"
                          onClick={() => {
                            setModTarget({ item, decision: 'RESTRICT' });
                            setModReason('Duplicate report consolidated by moderation team.');
                          }}
                        >
                          Restrict Duplicate
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>
            ))
          )}
        </div>
      ) : tab === 'disputes' ? (
        <div className="panel">
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Item</th>
                  <th>Claimant</th>
                  <th>Dispute Reason</th>
                  <th>Status</th>
                  <th style={{ textAlign: 'right' }}>Resolve</th>
                </tr>
              </thead>
              <tbody>
                {disputes.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <div className="table-title">{c.itemTitle}</div>
                      <div className="muted-xs">Reporter: {c.itemReporterName}</div>
                    </td>
                    <td>
                      <div>{c.claimantName}</div>
                      <div className="muted-xs">{c.claimantEmail}</div>
                    </td>
                    <td style={{ maxWidth: 260 }}>
                      <div className="muted-xs">{c.disputeReason || c.proof}</div>
                    </td>
                    <td><StatusBadge status={c.status} /></td>
                    <td style={{ textAlign: 'right' }}>
                      <div className="row-actions">
                        <button
                          type="button"
                          className="btn btn-primary btn-xs"
                          onClick={() => {
                            setDisputeTarget({ claim: c, status: 'APPROVED' });
                            setDisputeNote('');
                          }}
                        >
                          Approve
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger-outline btn-xs"
                          onClick={() => {
                            setDisputeTarget({ claim: c, status: 'REJECTED' });
                            setDisputeNote('');
                          }}
                        >
                          Reject
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
                {disputes.length === 0 && (
                  <tr>
                    <td colSpan={5} style={{ textAlign: 'center', padding: 26 }} className="muted-xs">
                      No disputed claims awaiting resolution.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </div>
      ) : tab === 'users' ? (
        <div className="panel">
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>User</th>
                  <th>Role</th>
                  <th>Reports</th>
                  <th>Flagged / Restricted</th>
                  <th>Rejected Claims</th>
                  <th>Risk</th>
                </tr>
              </thead>
              <tbody>
                {users.map((u) => (
                  <tr key={u.id}>
                    <td>
                      <div className="table-title">{u.fullName}</div>
                      <div className="muted-xs">{u.email}</div>
                    </td>
                    <td><RoleBadge role={u.role} /></td>
                    <td>{u.totalReports}</td>
                    <td>{u.flaggedReports} / {u.restrictedReports}</td>
                    <td>{u.rejectedClaims}</td>
                    <td>
                      <span
                        className={`badge ${
                          u.riskLevel === 'HIGH'
                            ? 'badge-lost'
                            : u.riskLevel === 'MEDIUM'
                            ? 'badge-pending'
                            : 'badge-recovered'
                        }`}
                      >
                        {u.riskLevel}
                      </span>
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
            {history.map((entry) => (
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
            {history.length === 0 && <div className="empty-state-sm">No moderation actions recorded yet.</div>}
          </div>
        </div>
      )}

      {/* Moderation Decision Modal */}
      {modTarget && (
        <div className="modal-overlay" onClick={() => {if(!saving)setModTarget(null);}}>
          <form className="modal modal-sm" onClick={(e) => e.stopPropagation()} onSubmit={submitModeration}>
            <button type="button" className="modal-close" onClick={() => {if(!saving)setModTarget(null);}}><X size={20} /></button>
            <h3 className="modal-heading">Moderation: {modTarget.decision}</h3>
            <p className="muted-sm">Listing: <strong>{modTarget.item.title}</strong></p>
            <label className="field" style={{ marginTop: 14 }}>
              <span>Reason / feedback (required) *</span>
              <textarea
                rows={3}
                required
                minLength={5}
                value={modReason}
                onChange={(e) => setModReason(e.target.value)}
                placeholder="Explain the moderation decision clearly..."
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => {if(!saving)setModTarget(null);}}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Saving...' : `Confirm ${modTarget.decision}`}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Dispute Resolution Modal */}
      {disputeTarget && (
        <div className="modal-overlay" onClick={() => {if(!saving)setDisputeTarget(null);}}>
          <form className="modal modal-sm" onClick={(e) => e.stopPropagation()} onSubmit={submitDisputeResolution}>
            <button type="button" className="modal-close" onClick={() => {if(!saving)setDisputeTarget(null);}}><X size={20} /></button>
            <h3 className="modal-heading">Resolve Dispute: {disputeTarget.status}</h3>
            <p className="muted-sm">
              Claim #{disputeTarget.claim.id} for <strong>{disputeTarget.claim.itemTitle}</strong>
            </p>
            <label className="field" style={{ marginTop: 14 }}>
              <span>Moderation feedback *</span>
              <textarea
                rows={3}
                required
                minLength={5}
                value={disputeNote}
                onChange={(e) => setDisputeNote(e.target.value)}
                placeholder="Document why this claim was upheld or rejected..."
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => {if(!saving)setDisputeTarget(null);}}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Saving...' : 'Confirm Resolution'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
