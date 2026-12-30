import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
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
  Layers,
  AlertCircle,
  PackageCheck,
  CheckCircle2,
  Clock,
  ArrowUpRight,
  Activity,
} from 'lucide-react';
import { api } from '../api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { TypeBadge, StatusBadge } from '../components/StatusBadge';

const PIE_COLORS = ['#1b4d3e', '#c96f4a', '#4f8a73', '#d4a359', '#6e8c81', '#8ea89c', '#3c6b5a'];

function formatTimeAgo(iso) {
  if (!iso) return '';
  const diffMs = Date.now() - new Date(iso).getTime();
  const mins = Math.floor(diffMs / 60000);
  if (mins < 1) return 'Just now';
  if (mins < 60) return `${mins}m ago`;
  const hrs = Math.floor(mins / 60);
  if (hrs < 24) return `${hrs}h ago`;
  const days = Math.floor(hrs / 24);
  return `${days}d ago`;
}

export default function DashboardPage() {
  const { user } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [revision,setRevision]=useState(0);

  useEffect(() => {
    let live=true;setLoading(true);
    api.getDashboardStats().then(value=>{if(live)setStats(value);}).catch(err=>{if(live)toast.error(err.message||'Failed to load dashboard.');}).finally(()=>{if(live)setLoading(false);});
    return()=>{live=false;};
  }, [revision]);

  if (loading) {
    return (
      <div className="dashboard-stack">
        <div className="kpi-grid">
          {[1, 2, 3, 4, 5].map((n) => (
            <div key={n} className="kpi-card skeleton-card" style={{ height: 112 }} />
          ))}
        </div>
        <div className="chart-grid">
          <div className="panel skeleton-card" style={{ height: 300 }} />
          <div className="panel skeleton-card" style={{ height: 300 }} />
        </div>
      </div>
    );
  }

  if (!stats) {
    return (
      <div className="empty-state">
        <p>Could not load dashboard metrics. Please ensure the backend server is running.</p>
        <button className="btn btn-primary" onClick={()=>setRevision(n=>n+1)}>Retry dashboard</button>
      </div>
    );
  }

  const kpis = [
    { label: 'Total Reports', value: stats.totalReports, icon: Layers, tone: 'forest', sub: `${stats.myReportsCount} created by you` },
    { label: 'Lost Items', value: stats.lostItems, icon: AlertCircle, tone: 'terracotta', sub: 'Active community searches' },
    { label: 'Found Items', value: stats.foundItems, icon: PackageCheck, tone: 'sage', sub: 'Awaiting rightful owners' },
    { label: 'Recovered Items', value: stats.recoveredItems, icon: CheckCircle2, tone: 'emerald', sub: 'Successfully returned' },
    { label: 'Pending Claims', value: stats.pendingClaims, icon: Clock, tone: 'amber', sub: `${stats.myPendingIncomingClaims} awaiting your review` },
  ];

  return (
    <div className="dashboard-stack">
      <div className="welcome-banner">
        <div>
          <span className="eyebrow eyebrow-light">WELCOME BACK</span>
          <h2>Hello, {user?.fullName?.split(' ')[0]}</h2>
          <p>
            You have <strong>{stats.myReportsCount}</strong> report{stats.myReportsCount === 1 ? '' : 's'},{' '}
            <strong>{stats.mySubmittedClaims}</strong> submitted claim{stats.mySubmittedClaims === 1 ? '' : 's'}, and{' '}
            <strong>{stats.myPendingIncomingClaims}</strong> pending claim{stats.myPendingIncomingClaims === 1 ? '' : 's'} to review.
          </p>
        </div>
        <div className="welcome-actions">
          <button type="button" className="btn btn-cream btn-sm" onClick={() => navigate('/claims')}>
            Review Claims
          </button>
          <Link className="btn btn-cream btn-sm" to="/matches">Find matches</Link>
          <button type="button" className="btn btn-outline-light btn-sm" onClick={() => navigate('/items')}>
            Browse Board <ArrowUpRight size={15} />
          </button>
        </div>
      </div>

      <div className="kpi-grid">
        {kpis.map(({ label, value, icon: Icon, tone, sub }) => (
          <div key={label} className={`kpi-card kpi-${tone}`}>
            <div className="kpi-top">
              <span className="kpi-label">{label}</span>
              <div className="kpi-icon">
                <Icon size={18} />
              </div>
            </div>
            <div className="kpi-value">{value}</div>
            <div className="kpi-sub">{sub}</div>
          </div>
        ))}
      </div>

      <div className="chart-grid">
        <div className="panel">
          <div className="panel-head">
            <div>
              <h3>Lost vs Found (Last 7 Days)</h3>
              <p className="muted-xs">Daily report volume across your community</p>
            </div>
          </div>
          <div style={{ width: '100%', height: 270 }}>
            <ResponsiveContainer>
              <BarChart data={stats.timeline} margin={{ top: 10, right: 12, left: -20, bottom: 0 }}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e6e4db" />
                <XAxis dataKey="label" tick={{ fill: '#5f6f67', fontSize: 12 }} />
                <YAxis allowDecimals={false} tick={{ fill: '#5f6f67', fontSize: 12 }} />
                <Tooltip
                  contentStyle={{
                    borderRadius: 10,
                    border: '1px solid #e0ddd2',
                    backgroundColor: '#fff',
                    fontSize: 12,
                  }}
                />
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
              <p className="muted-xs">Distribution across item types</p>
            </div>
          </div>
          {stats.categoryBreakdown.length === 0 ? (
            <div className="empty-state-sm">No category data yet.</div>
          ) : (
            <div style={{ width: '100%', height: 270 }}>
              <ResponsiveContainer>
                <PieChart>
                  <Pie
                    data={stats.categoryBreakdown}
                    dataKey="count"
                    nameKey="category"
                    cx="50%"
                    cy="50%"
                    innerRadius={56}
                    outerRadius={88}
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
          )}
        </div>
      </div>

      <div className="lower-grid">
        <div className="panel">
          <div className="panel-head">
            <div>
              <h3>My Recent Reports</h3>
              <p className="muted-xs">Latest items you have posted</p>
            </div>
            <Link to="/my-reports" className="panel-link">
              View all <ArrowUpRight size={14} />
            </Link>
          </div>

          {stats.myRecentReports.length === 0 ? (
            <div className="empty-state-sm">
              <p>You haven't posted any reports yet.</p>
              <button type="button" className="btn btn-primary btn-sm" onClick={() => navigate('/report')}>
                Post Your First Report
              </button>
            </div>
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
                  {stats.myRecentReports.map((item) => (
                    <tr
                      key={item.id}
                      className="row-clickable"
                      onClick={() => navigate(`/items?open=${item.id}`)}
                    >
                      <td>
                        <div className="table-title">{item.title}</div>
                        <div className="muted-xs">{item.location}</div>
                      </td>
                      <td>
                        <TypeBadge type={item.type} />
                      </td>
                      <td>
                        <StatusBadge status={item.status} />
                      </td>
                      <td className="muted-xs">{item.eventDate}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div className="panel">
          <div className="panel-head">
            <div>
              <h3>Recent Activity</h3>
              <p className="muted-xs">Live log of reports, claims, and updates</p>
            </div>
            <Activity size={17} className="muted-icon" />
          </div>

          {stats.recentActivity.length === 0 ? (
            <div className="empty-state-sm">No recent activity recorded.</div>
          ) : (
            <div className="activity-feed">
              {stats.recentActivity.slice(0, 7).map((entry) => (
                <div key={entry.id} className="activity-item">
                  <div className="activity-dot" />
                  <div className="activity-body">
                    <p>{entry.details}</p>
                    <span>
                      {entry.actorName} · {formatTimeAgo(entry.createdAt)}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
