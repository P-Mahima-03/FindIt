import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Save, Mail, Phone, Building2, Calendar } from 'lucide-react';
import { api } from '../api';
import {downloadCsv} from '../lib/csv-export.js';
import {validateProfile,calculateProfileCompletion} from '../lib/profile-validation.js';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { RoleBadge, StatusBadge, TypeBadge } from '../components/StatusBadge';

export default function ProfilePage() {
  const { user, refreshUser } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: user?.fullName || '',
    phone: user?.phone || '',
    department: user?.department || '',
  });
  const [savedProfile, setSavedProfile] = useState(user);
  const [myItems, setMyItems] = useState([]);
  const [myClaims, setMyClaims] = useState([]);
  const [saving, setSaving] = useState(false);
  const [loading, setLoading] = useState(true);

  const [historyError,setHistoryError]=useState('');
  const [revision,setRevision]=useState(0);
  useEffect(()=>{
    let live=true;setLoading(true);setHistoryError('');
    Promise.allSettled([api.getProfile(),api.getMyItems(),api.getMyClaims()]).then(([profile,items,claims])=>{
      if(!live)return;
      if(profile.status==='fulfilled'){const v=profile.value;setSavedProfile(v);setForm({fullName:v.fullName||'',phone:v.phone||'',department:v.department||''});}
      if(items.status==='fulfilled')setMyItems(items.value||[]);
      if(claims.status==='fulfilled')setMyClaims(claims.value||[]);
      if([profile,items,claims].some(v=>v.status==='rejected'))setHistoryError('Some profile data could not be loaded.');
    }).finally(()=>{if(live)setLoading(false);});
    return()=>{live=false;};
  },[revision]);

  const handleSave = async (e) => {
    e.preventDefault();
    if(saving)return;
    const errors=validateProfile(form);
    if (Object.keys(errors).length) {
      toast.error(Object.values(errors)[0]);
      return;
    }
    setSaving(true);
    try {
      const updated = await api.updateProfile({
        fullName: form.fullName.trim(),
        phone: form.phone.trim(),
        department: form.department.trim(),
      });
      if (updated) setSavedProfile(updated);
      try {await refreshUser();toast.success('Profile updated successfully.');}
      catch {toast.info('Profile saved. Reload the page to refresh account details.');}
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSaving(false);
    }
  };

  const completion = calculateProfileCompletion(savedProfile || user);

  const initials = (form.fullName || user?.fullName || 'U')
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() || '')
    .join('');

  return (
    <div className="dashboard-stack">
      {historyError&&<div role="alert" className="panel panel-padded">{historyError} <button className="btn btn-secondary btn-sm" onClick={()=>setRevision(n=>n+1)}>Retry</button></div>}
      <div className="profile-grid">
        <div className="panel profile-summary-card">
          <div className="profile-avatar-lg">{initials}</div>
          <h3>{user?.fullName}</h3>
          <div style={{ margin: '6px 0 16px' }}>
            <RoleBadge role={user?.role} />
          </div>
          <div className="profile-meta-list">
            <div>
              <Mail size={15} /> <span>{user?.email}</span>
            </div>
            <div>
              <Phone size={15} /> <span>{user?.phone || 'Not provided'}</span>
            </div>
            <div>
              <Building2 size={15} /> <span>{user?.department || 'Not specified'}</span>
            </div>
            <div>
              <Calendar size={15} />{' '}
              <span>Joined {user?.createdAt ? new Date(user.createdAt).toLocaleDateString() : '—'}</span>
            </div>
          </div>

          <div className="profile-completion">
            <div className="profile-completion-head">
              <span>{completion.label}</span>
            </div>
            <div
              className="profile-progress-track"
              role="progressbar"
              aria-label="Profile completion"
              aria-valuemin={0}
              aria-valuemax={100}
              aria-valuenow={completion.percentage}
            >
              <div
                className="profile-progress-fill"
                style={{ width: `${completion.percentage}%` }}
              />
            </div>
          </div>

          <div className="profile-stats-row">
            <div>
              <strong>{myItems.length}</strong>
              <span>Reports</span>
            </div>
            <div>
              <strong>{myClaims.length}</strong>
              <span>Claims</span>
            </div>
          </div>
        </div>

        <div className="panel panel-padded">
          <div className="panel-head">
            <div>
              <h3>Edit Profile Details</h3>
              <p className="muted-xs">Update your display name and contact information.</p>
            </div>
          </div>
          <form className="profile-form" onSubmit={handleSave}>
            <label className="field">
              <span>Full Name *</span>
              <input
                type="text"
                required
                maxLength={120}
                value={form.fullName}
                onChange={(e) => setForm({ ...form, fullName: e.target.value })}
              />
            </label>
            <label className="field">
              <span>Email Address (read-only)</span>
              <input type="email" value={user?.email || ''} disabled />
            </label>
            <div className="form-grid-2">
              <label className="field">
                <span>Phone Number</span>
                <input
                  type="tel"
                  placeholder="+1 555-0123"
                  maxLength={40}
                  value={form.phone}
                  onChange={(e) => setForm({ ...form, phone: e.target.value })}
                />
              </label>
              <label className="field">
                <span>Department / Unit</span>
                <input
                  type="text"
                  placeholder="Computer Science"
                  maxLength={120}
                  value={form.department}
                  onChange={(e) => setForm({ ...form, department: e.target.value })}
                />
              </label>
            </div>
            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={saving||loading}>
                <Save size={16} /> {saving ? 'Saving...' : 'Save Changes'}
              </button>
            </div>
          </form>
        </div>
      </div>

      <div className="lower-grid">
        <div className="panel">
          <div className="panel-head">
            <h3>Personal Report History</h3>
            <button className="btn btn-secondary btn-sm" disabled={loading||!myItems.length} onClick={()=>downloadCsv('my-reports.csv',['ID','Title','Type','Status','Date'],myItems.map(i=>[i.id,i.title,i.type,i.status,i.eventDate]))}>Export reports</button>
            <span className="muted-xs">{myItems.length} total</span>
          </div>
          {loading ? (
            <p className="muted-sm">Loading...</p>
          ) : myItems.length === 0 ? (
            <div className="empty-state-sm">No reports submitted yet.</div>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Item</th>
                    <th>Type</th>
                    <th>Status</th>
                    <th>Date</th>
                  </tr>
                </thead>
                <tbody>
                  {myItems.map((i) => (
                    <tr key={i.id} className="row-clickable" onClick={() => navigate(`/items?open=${i.id}`)}>
                      <td>
                        <div className="table-title">{i.title}</div>
                        <div className="muted-xs">{i.category}</div>
                      </td>
                      <td>
                        <TypeBadge type={i.type} />
                      </td>
                      <td>
                        <StatusBadge status={i.status} />
                      </td>
                      <td className="muted-xs">{i.eventDate}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="panel">
          <div className="panel-head">
            <h3>Claim History</h3>
            <span className="muted-xs">{myClaims.length} total</span>
          </div>
          {loading ? (
            <p className="muted-sm">Loading...</p>
          ) : myClaims.length === 0 ? (
            <div className="empty-state-sm">No claims submitted yet.</div>
          ) : (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Item</th>
                    <th>Status</th>
                    <th>Submitted</th>
                  </tr>
                </thead>
                <tbody>
                  {myClaims.map((c) => (
                    <tr key={c.id}>
                      <td>
                        <div className="table-title">{c.itemTitle}</div>
                        <div className="muted-xs">{c.itemLocation}</div>
                      </td>
                      <td>
                        <StatusBadge status={c.status} />
                      </td>
                      <td className="muted-xs">{new Date(c.createdAt).toLocaleDateString()}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
