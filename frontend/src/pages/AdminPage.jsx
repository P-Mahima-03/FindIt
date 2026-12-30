import React, { useEffect, useState } from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  PieChart,
  Pie,
  Cell,
  Legend,
} from 'recharts';
import {
  Users,
  Layers,
  Flag,
  HandHeart,
  TrendingUp,
  Trash2,
  CheckCircle2,
  ShieldAlert,
  Activity,
  Plus,
  Pencil,
  Tags,
  X,
} from 'lucide-react';
import { api } from '../api';
import {filterUsers,searchRows} from '../lib/queue-search.js';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { RoleBadge, StatusBadge, TypeBadge } from '../components/StatusBadge';
import ConfirmModal from '../components/ConfirmModal';

const PIE_COLORS = ['#1b4d3e', '#c96f4a', '#4f8a73', '#d4a359', '#6e8c81', '#8ea89c', '#3c6b5a'];

export default function AdminPage() {
  const { user: currentUser } = useAuth();
  const toast = useToast();

  const [tab, setTab] = useState('analytics');
  const [flaggedOnly, setFlaggedOnly] = useState(false);
  const [reportQuery,setReportQuery]=useState('');
  const [userQuery,setUserQuery]=useState(''),[roleFilter,setRoleFilter]=useState(''),[enabledFilter,setEnabledFilter]=useState('');

  const [stats, setStats] = useState(null);
  const [users, setUsers] = useState([]);
  const [items, setItems] = useState([]);
  const [claims, setClaims] = useState([]);
  const [categories, setCategories] = useState([]);
  const [logs, setLogs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [deleteTarget, setDeleteTarget] = useState(null);

  // User modal
  const [userModalOpen, setUserModalOpen] = useState(false);
  const [editingUser, setEditingUser] = useState(null);
  const [userForm, setUserForm] = useState({
    fullName: '',
    email: '',
    password: '',
    phone: '',
    department: '',
    role: 'STAFF',
    enabled: true,
  });

  // Category modal
  const [catModalOpen, setCatModalOpen] = useState(false);
  const [editingCat, setEditingCat] = useState(null);
  const [catForm, setCatForm] = useState({ name: '', description: '' });
  const [saving, setSaving] = useState(false);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [s, u, i, c, cat, a] = await Promise.all([
        api.getAdminStats(),
        api.getAdminUsers(),
        api.getAdminItems({ page: 0, size: 100 }),
        api.getAdminClaims(),
        api.getAdminCategories(),
        api.getAdminActivity(),
      ]);
      setStats(s);
      setUsers(u || []);
      setItems(i.content || []);
      setClaims(c || []);
      setCategories(cat || []);
      setLogs(a || []);
    } catch (err) {
      toast.error(err.message || 'Failed to load admin console.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const openCreateUser = () => {
    setEditingUser(null);
    setUserForm({ fullName: '', email: '', password: '', phone: '', department: '', role: 'STAFF', enabled: true });
    setUserModalOpen(true);
  };

  const openEditUser = (u) => {
    setEditingUser(u);
    setUserForm({
      fullName: u.fullName,
      email: u.email,
      password: '',
      phone: u.phone || '',
      department: u.department || '',
      role: u.role,
      enabled: u.enabled,
    });
    setUserModalOpen(true);
  };

  const handleSaveUser = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editingUser) {
        await api.updateAdminUser(editingUser.id, {
          fullName: userForm.fullName.trim(),
          phone: userForm.phone.trim(),
          department: userForm.department.trim(),
          role: userForm.role,
          enabled: userForm.enabled,
        });
        toast.success(`Updated ${userForm.fullName}.`);
      } else {
        await api.createAdminUser({
          fullName: userForm.fullName.trim(),
          email: userForm.email.trim(),
          password: userForm.password,
          phone: userForm.phone.trim(),
          department: userForm.department.trim(),
          role: userForm.role,
        });
        toast.success(`Created ${userForm.role} account for ${userForm.email}.`);
      }
      setUserModalOpen(false);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const handleRoleChange = async (u, nextRole) => {
    try {
      await api.updateUserRole(u.id, nextRole);
      toast.success(`Updated ${u.fullName}'s role to ${nextRole}.`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const toggleUserStatus = async (u) => {
    try {
      await api.updateUserStatus(u.id, !u.enabled);
      toast.success(`${u.fullName} is now ${!u.enabled ? 'active' : 'disabled'}.`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const handleUnflag = async (item) => {
    try {
      await api.unflagItem(item.id);
      toast.success('Flag cleared.');
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const handleDeleteItem = async () => {
    if (!deleteTarget) return;
    try {
      await api.adminDeleteItem(deleteTarget.id);
      toast.success('Report removed by admin.');
      setDeleteTarget(null);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const openCreateCat = () => {
    setEditingCat(null);
    setCatForm({ name: '', description: '' });
    setCatModalOpen(true);
  };

  const openEditCat = (c) => {
    setEditingCat(c);
    setCatForm({ name: c.name, description: c.description || '' });
    setCatModalOpen(true);
  };

  const handleSaveCategory = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editingCat) {
        await api.updateCategory(editingCat.id, catForm);
        toast.success('Category updated.');
      } else {
        await api.createCategory(catForm);
        toast.success('Category created.');
      }
      setCatModalOpen(false);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const toggleCategory = async (c) => {
    try {
      await api.toggleCategoryStatus(c.id, !c.active);
      toast.success(`Category "${c.name}" ${!c.active ? 'activated' : 'deactivated'}.`);
      loadAll();
    } catch (err) {
      toast.error(err.message);
    }
  };

  const roleChartData = stats
    ? [
        { role: 'Students', count: stats.studentUsers },
        { role: 'Staff', count: stats.staffUsers },
        { role: 'Moderators', count: stats.moderatorUsers },
        { role: 'Admins', count: stats.adminUsers },
      ]
    : [];

  const visibleUsers=filterUsers(users,userQuery,roleFilter,enabledFilter);
  const visibleItems = searchRows(flaggedOnly ? items.filter((i) => i.flagged) : items,reportQuery,['id','title','location','category','reporterName']);

  return (
    <div className="dashboard-stack">
      <div className="welcome-banner">
        <div>
          <span className="eyebrow eyebrow-light">PLATFORM ADMINISTRATION</span>
          <h2>Executive Overview & Control Center</h2>
          <p>
            Monitor all campus recovery metrics, manage student/staff/moderator accounts, configure
            categories, and inspect platform-wide audit logs.
          </p>
        </div>
        <div className="welcome-actions">
          <button type="button" className="btn btn-cream btn-sm" onClick={openCreateUser}>
            <Plus size={15} /> Create Staff / Mod
          </button>
        </div>
      </div>

      {stats && (
        <div className="kpi-grid">
          <div className="kpi-card kpi-forest">
            <div className="kpi-top">
              <span className="kpi-label">Total Users</span>
              <div className="kpi-icon"><Users size={18} /></div>
            </div>
            <div className="kpi-value">{stats.totalUsers}</div>
            <div className="kpi-sub">
              {stats.studentUsers} stu · {stats.staffUsers} staff · {stats.moderatorUsers} mod · {stats.adminUsers} admin
            </div>
          </div>
          <div className="kpi-card kpi-sage">
            <div className="kpi-top">
              <span className="kpi-label">Total Reports</span>
              <div className="kpi-icon"><Layers size={18} /></div>
            </div>
            <div className="kpi-value">{stats.totalReports}</div>
            <div className="kpi-sub">{stats.lostItems} lost · {stats.foundItems} found</div>
          </div>
          <div className="kpi-card kpi-terracotta">
            <div className="kpi-top">
              <span className="kpi-label">Flagged / Restricted</span>
              <div className="kpi-icon"><Flag size={18} /></div>
            </div>
            <div className="kpi-value">{stats.flaggedReports}</div>
            <div className="kpi-sub">{stats.restrictedItems} restricted listings</div>
          </div>
          <div className="kpi-card kpi-amber">
            <div className="kpi-top">
              <span className="kpi-label">Claims</span>
              <div className="kpi-icon"><HandHeart size={18} /></div>
            </div>
            <div className="kpi-value">{stats.totalClaims}</div>
            <div className="kpi-sub">{stats.pendingClaims} pending · {stats.disputedClaims} disputed</div>
          </div>
          <div className="kpi-card kpi-emerald">
            <div className="kpi-top">
              <span className="kpi-label">Recovery Rate</span>
              <div className="kpi-icon"><TrendingUp size={18} /></div>
            </div>
            <div className="kpi-value">{stats.recoveryRate}%</div>
            <div className="kpi-sub">{stats.recoveredItems} recovered ({stats.handedOverItems} handed over)</div>
          </div>
        </div>
      )}

      <div className="tabs-bar">
        {[
          { key: 'analytics', label: 'Analytics', icon: TrendingUp },
          { key: 'users', label: 'Users & Roles', icon: Users, count: users.length },
          { key: 'reports', label: 'All Reports', icon: ShieldAlert, count: items.length },
          { key: 'claims', label: 'Claims Monitor', icon: HandHeart, count: claims.length },
          { key: 'categories', label: 'Categories', icon: Tags, count: categories.length },
          { key: 'activity', label: 'Activity Log', icon: Activity, count: logs.length },
        ].map(({ key, label, icon: Icon, count }) => (
          <button
            key={key}
            type="button"
            className={`tab-pill ${tab === key ? 'is-active' : ''}`}
            onClick={() => setTab(key)}
          >
            <Icon size={16} />
            <span>{label}</span>
            {count !== undefined && <span className="tab-count subtle">{count}</span>}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="panel skeleton-card" style={{ height: 300 }} />
      ) : tab === 'analytics' && stats ? (
        <div className="dashboard-stack">
          <div className="chart-grid">
            <div className="panel">
              <div className="panel-head">
                <div>
                  <h3>7-Day Lost vs Found Volume</h3>
                  <p className="muted-xs">Platform-wide report activity</p>
                </div>
              </div>
              <div style={{ width: '100%', height: 260 }}>
                <ResponsiveContainer>
                  <BarChart data={stats.timeline} margin={{ top: 10, right: 12, left: -20, bottom: 0 }}>
                    <CartesianGrid strokeDasharray="3 3" stroke="#e6e4db" />
                    <XAxis dataKey="label" tick={{ fill: '#5f6f67', fontSize: 12 }} />
                    <YAxis allowDecimals={false} tick={{ fill: '#5f6f67', fontSize: 12 }} />
                    <Tooltip contentStyle={{ borderRadius: 10, border: '1px solid #e0ddd2', fontSize: 12 }} />
                    <Legend wrapperStyle={{ fontSize: 12 }} />
                    <Bar dataKey="lost" name="Lost" fill="#c96f4a" radius={[5, 5, 0, 0]} />
                    <Bar dataKey="found" name="Found" fill="#1b4d3e" radius={[5, 5, 0, 0]} />
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>

            <div className="panel">
              <div className="panel-head">
                <div>
                  <h3>Reports by Category</h3>
                  <p className="muted-xs">Item distribution across categories</p>
                </div>
              </div>
              <div style={{ width: '100%', height: 260 }}>
                <ResponsiveContainer>
                  <PieChart>
                    <Pie
                      data={stats.categoryBreakdown}
                      dataKey="count"
                      nameKey="category"
                      cx="50%"
                      cy="50%"
                      innerRadius={54}
                      outerRadius={86}
                      paddingAngle={3}
                    >
                      {stats.categoryBreakdown.map((_, idx) => (
                        <Cell key={idx} fill={PIE_COLORS[idx % PIE_COLORS.length]} />
                      ))}
                    </Pie>
                    <Tooltip contentStyle={{ borderRadius: 10, border: '1px solid #e0ddd2', fontSize: 12 }} />
                    <Legend wrapperStyle={{ fontSize: 12 }} />
                  </PieChart>
                </ResponsiveContainer>
              </div>
            </div>
          </div>

          <div className="panel">
            <div className="panel-head">
              <div>
                <h3>Users by Role</h3>
                <p className="muted-xs">Account distribution across Student, Staff, Moderator, and Admin roles</p>
              </div>
            </div>
            <div style={{ width: '100%', height: 220 }}>
              <ResponsiveContainer>
                <BarChart data={roleChartData} margin={{ top: 10, right: 12, left: -20, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e6e4db" />
                  <XAxis dataKey="role" tick={{ fill: '#5f6f67', fontSize: 12 }} />
                  <YAxis allowDecimals={false} tick={{ fill: '#5f6f67', fontSize: 12 }} />
                  <Tooltip contentStyle={{ borderRadius: 10, border: '1px solid #e0ddd2', fontSize: 12 }} />
                  <Bar dataKey="count" name="Accounts" fill="#4f8a73" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          </div>
        </div>
      ) : tab === 'users' ? (
        <div className="panel">
          <div className="panel-head">
            <h3>Manage Accounts & Roles</h3>
            <div className="filter-controls"><input type="search" aria-label="Search accounts" placeholder="Name, email or department" value={userQuery} onChange={e=>setUserQuery(e.target.value)}/><select aria-label="Account role" value={roleFilter} onChange={e=>setRoleFilter(e.target.value)}><option value="">All roles</option>{['STUDENT','STAFF','MODERATOR','ADMIN'].map(role=><option key={role}>{role}</option>)}</select><select aria-label="Account status" value={enabledFilter} onChange={e=>setEnabledFilter(e.target.value)}><option value="">All statuses</option><option value="true">Enabled</option><option value="false">Disabled</option></select><span>{visibleUsers.length} accounts</span></div>
            <button type="button" className="btn btn-primary btn-xs" onClick={openCreateUser}>
              <Plus size={14} /> Add Account
            </button>
          </div>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>User</th>
                  <th>Department</th>
                  <th>Role</th>
                  <th>Activity</th>
                  <th>Status</th>
                  <th style={{ textAlign: 'right' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {visibleUsers.map((u) => (
                  <tr key={u.id}>
                    <td>
                      <div className="table-title">{u.fullName}</div>
                      <div className="muted-xs">{u.email}</div>
                    </td>
                    <td>{u.department || '—'}</td>
                    <td>
                      {u.id === currentUser?.id ? (
                        <RoleBadge role={u.role} />
                      ) : (
                        <select
                          className="role-select"
                          value={u.role}
                          onChange={(e) => handleRoleChange(u, e.target.value)}
                          aria-label={`Change role for ${u.fullName}`}
                        >
                          <option value="STUDENT">Student</option>
                          <option value="STAFF">Staff</option>
                          <option value="MODERATOR">Moderator</option>
                          <option value="ADMIN">Admin</option>
                        </select>
                      )}
                    </td>
                    <td className="muted-xs">{u.reportCount} reports · {u.claimCount} claims</td>
                    <td>
                      <span className={`badge ${u.enabled ? 'badge-recovered' : 'badge-lost'}`}>
                        {u.enabled ? 'Active' : 'Disabled'}
                      </span>
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <div className="row-actions">
                        <button type="button" className="icon-btn" title="Edit user" onClick={() => openEditUser(u)}>
                          <Pencil size={14} />
                        </button>
                        {u.id !== currentUser?.id && (
                          <button
                            type="button"
                            className={`btn btn-xs ${u.enabled ? 'btn-danger-outline' : 'btn-primary'}`}
                            onClick={() => toggleUserStatus(u)}
                          >
                            {u.enabled ? 'Deactivate' : 'Activate'}
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : tab === 'reports' ? (
        <div className="panel">
          <div className="panel-head">
            <h3>Platform Reports Monitor</h3>
            <input type="search" aria-label="Search platform reports" placeholder="Search loaded reports" value={reportQuery} onChange={e=>setReportQuery(e.target.value)}/><span className="muted-xs">{visibleItems.length} shown (first 100 loaded)</span>
            <label className="checkbox-inline">
              <input
                type="checkbox"
                checked={flaggedOnly}
                onChange={(e) => setFlaggedOnly(e.target.checked)}
              />
              <span>Flagged only ({items.filter((i) => i.flagged).length})</span>
            </label>
          </div>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Report</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Flag / Moderation</th>
                  <th style={{ textAlign: 'right' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {visibleItems.map((i) => (
                  <tr key={i.id}>
                    <td>
                      <div className="table-title">{i.title}</div>
                      <div className="muted-xs">{i.reporterName} · {i.location}</div>
                    </td>
                    <td><TypeBadge type={i.type} /></td>
                    <td><StatusBadge status={i.status} /></td>
                    <td>
                      {i.flagged ? (
                        <span className="badge badge-flagged">{i.flagReason || 'Flagged'}</span>
                      ) : (
                        <span className="muted-xs">—</span>
                      )}
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <div className="row-actions">
                        {i.flagged && (
                          <button type="button" className="btn btn-secondary btn-xs" onClick={() => handleUnflag(i)}>
                            <CheckCircle2 size={14} /> Clear flag
                          </button>
                        )}
                        <button
                          type="button"
                          className="icon-btn icon-btn-danger"
                          title="Delete report"
                          onClick={() => setDeleteTarget(i)}
                        >
                          <Trash2 size={15} />
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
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
                  <th>Date</th>
                </tr>
              </thead>
              <tbody>
                {claims.map((c) => (
                  <tr key={c.id}>
                    <td>
                      <div className="table-title">{c.itemTitle}</div>
                      <div className="muted-xs">Reporter: {c.itemReporterName}</div>
                    </td>
                    <td>
                      <div>{c.claimantName}</div>
                      <div className="muted-xs">{c.claimantEmail}</div>
                    </td>
                    <td style={{ maxWidth: 280 }} className="muted-xs">{c.proof}</td>
                    <td><StatusBadge status={c.status} /></td>
                    <td className="muted-xs">{new Date(c.createdAt).toLocaleDateString()}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      ) : tab === 'categories' ? (
        <div className="panel">
          <div className="panel-head">
            <h3>Item Categories</h3>
            <button type="button" className="btn btn-primary btn-xs" onClick={openCreateCat}>
              <Plus size={14} /> Add Category
            </button>
          </div>
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Category</th>
                  <th>Description</th>
                  <th>Reports</th>
                  <th>Status</th>
                  <th style={{ textAlign: 'right' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {categories.map((c) => (
                  <tr key={c.id}>
                    <td className="table-title">{c.name}</td>
                    <td className="muted-xs">{c.description || '—'}</td>
                    <td>{c.itemCount}</td>
                    <td>
                      <span className={`badge ${c.active ? 'badge-recovered' : 'badge-closed'}`}>
                        {c.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td style={{ textAlign: 'right' }}>
                      <div className="row-actions">
                        <button type="button" className="icon-btn" onClick={() => openEditCat(c)}>
                          <Pencil size={14} />
                        </button>
                        <button
                          type="button"
                          className={`btn btn-xs ${c.active ? 'btn-danger-outline' : 'btn-primary'}`}
                          onClick={() => toggleCategory(c)}
                        >
                          {c.active ? 'Disable' : 'Enable'}
                        </button>
                      </div>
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
            {logs.map((entry) => (
              <div key={entry.id} className="activity-item">
                <div className="activity-dot" />
                <div className="activity-body">
                  <p>{entry.details}</p>
                  <span>
                    <strong className="muted-code">{entry.action}</strong> · {entry.actorEmail} ·{' '}
                    {new Date(entry.createdAt).toLocaleString()}
                  </span>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* User Create/Edit Modal */}
      {userModalOpen && (
        <div className="modal-overlay" onClick={() => setUserModalOpen(false)}>
          <form className="modal modal-sm" onClick={(e) => e.stopPropagation()} onSubmit={handleSaveUser}>
            <button type="button" className="modal-close" onClick={() => setUserModalOpen(false)}><X size={20} /></button>
            <h3 className="modal-heading">{editingUser ? 'Edit Account' : 'Create User Account'}</h3>
            <label className="field" style={{ marginTop: 12 }}>
              <span>Full name *</span>
              <input
                required
                value={userForm.fullName}
                onChange={(e) => setUserForm({ ...userForm, fullName: e.target.value })}
              />
            </label>
            {!editingUser && (
              <>
                <label className="field" style={{ marginTop: 10 }}>
                  <span>Email address *</span>
                  <input
                    required
                    type="email"
                    value={userForm.email}
                    onChange={(e) => setUserForm({ ...userForm, email: e.target.value })}
                  />
                </label>
                <label className="field" style={{ marginTop: 10 }}>
                  <span>Temporary password *</span>
                  <input
                    required
                    type="password"
                    minLength={6}
                    value={userForm.password}
                    onChange={(e) => setUserForm({ ...userForm, password: e.target.value })}
                  />
                </label>
              </>
            )}
            <div className="form-grid-2" style={{ marginTop: 10 }}>
              <label className="field">
                <span>Role *</span>
                <select value={userForm.role} onChange={(e) => setUserForm({ ...userForm, role: e.target.value })}>
                  <option value="STUDENT">Student</option>
                  <option value="STAFF">Staff</option>
                  <option value="MODERATOR">Moderator</option>
                  <option value="ADMIN">Admin</option>
                </select>
              </label>
              <label className="field">
                <span>Department</span>
                <input
                  value={userForm.department}
                  onChange={(e) => setUserForm({ ...userForm, department: e.target.value })}
                />
              </label>
            </div>
            <label className="field" style={{ marginTop: 10 }}>
              <span>Phone</span>
              <input
                value={userForm.phone}
                onChange={(e) => setUserForm({ ...userForm, phone: e.target.value })}
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setUserModalOpen(false)}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Saving...' : editingUser ? 'Save Changes' : 'Create Account'}
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Category Modal */}
      {catModalOpen && (
        <div className="modal-overlay" onClick={() => setCatModalOpen(false)}>
          <form className="modal modal-sm" onClick={(e) => e.stopPropagation()} onSubmit={handleSaveCategory}>
            <button type="button" className="modal-close" onClick={() => setCatModalOpen(false)}><X size={20} /></button>
            <h3 className="modal-heading">{editingCat ? 'Edit Category' : 'New Category'}</h3>
            <label className="field" style={{ marginTop: 12 }}>
              <span>Category name *</span>
              <input
                required
                value={catForm.name}
                onChange={(e) => setCatForm({ ...catForm, name: e.target.value })}
              />
            </label>
            <label className="field" style={{ marginTop: 10 }}>
              <span>Description</span>
              <textarea
                rows={2}
                value={catForm.description}
                onChange={(e) => setCatForm({ ...catForm, description: e.target.value })}
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => setCatModalOpen(false)}>Cancel</button>
              <button type="submit" className="btn btn-primary" disabled={saving}>
                {saving ? 'Saving...' : editingCat ? 'Update' : 'Create'}
              </button>
            </div>
          </form>
        </div>
      )}

      <ConfirmModal
        open={Boolean(deleteTarget)}
        title="Remove listing?"
        message={`Permanently delete "${deleteTarget?.title}" and its associated claims?`}
        confirmLabel="Delete Listing"
        danger
        onConfirm={handleDeleteItem}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
