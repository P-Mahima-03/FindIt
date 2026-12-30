import React, { useEffect, useState } from 'react';
import { NavLink, useNavigate, useLocation } from 'react-router-dom';
import {
  LayoutDashboard,
  Compass,
  PlusCircle,
  FileText,
  HandHeart,
  User,
  ShieldCheck,
  ShieldAlert,
  ClipboardCheck,
  LogOut,
  Menu,
  X,
  Bell,
  CheckCheck,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { api } from '../api';

const PAGE_TITLES = {
  '/student': { title: 'Student Dashboard', subtitle: 'Track your reports, claims, and campus lost & found trends' },
  '/dashboard': { title: 'Student Dashboard', subtitle: 'Track your reports, claims, and campus lost & found trends' },
  '/staff': { title: 'Staff & Helpdesk', subtitle: 'Verify found items, process claims, and complete handovers' },
  '/moderator': { title: 'Moderation Center', subtitle: 'Review flagged reports, duplicates, and disputed claims' },
  '/admin': { title: 'Admin Console', subtitle: 'Platform analytics, user roles, categories, and audit logs' },
  '/items': { title: 'Browse Reports', subtitle: 'Search and filter lost & found listings' },
  '/notifications': {title:'Notifications',subtitle:'Review your complete notification history'},
  '/recovery': {title:'Recovery Timeline',subtitle:'Review your own report and claim activity'},
  '/matches': {title:'Potential Matches',subtitle:'Compare reports with possible lost and found matches'},
  '/saved': {title:'Saved Reports',subtitle:'Review your shortlisted lost and found reports'},
  '/my-reports': { title: 'My Reports', subtitle: 'Manage items you have reported' },
  '/report': { title: 'Post a Report', subtitle: 'Share details of a lost or found item' },
  '/claims': { title: 'Claims Center', subtitle: 'Track your claims and verify ownership requests' },
  '/profile': { title: 'Profile', subtitle: 'Manage your account, reports, and claim history' },
};

const ROLE_LABELS = {
  STUDENT: 'Student',
  STAFF: 'Helpdesk Staff',
  MODERATOR: 'Moderator',
  ADMIN: 'Administrator',
};

function getInitials(name = '') {
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((p) => p[0]?.toUpperCase() || '')
    .join('') || 'U';
}

export default function Layout({ children }) {
  const { user, logout } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [notifications, setNotifications] = useState([]);
  const [unreadCount,setUnreadCount]=useState(0);

  const meta = PAGE_TITLES[location.pathname] || {
    title: 'FindIt',
    subtitle: 'Lost & Found Management Platform',
  };

  const loadNotifications = async () => {
    try {
      const [list,count] = await Promise.all([api.getNotifications(),api.getUnreadNotificationsCount()]);
      setNotifications(list || []);setUnreadCount(count.count||0);
    } catch {
      // ignore silently
    }
  };

  useEffect(() => {
    if (user) loadNotifications();
    const refresh=()=>loadNotifications();
    window.addEventListener('findit-notifications-updated',refresh);
    return()=>window.removeEventListener('findit-notifications-updated',refresh);
  }, [user, location.pathname]);

  const handleMarkRead = async (id) => {
    try {
      await api.markNotificationRead(id);
      setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
      loadNotifications();
    } catch (error) {
      toast.error(error.message||'Could not mark notification read.');
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await api.markAllNotificationsRead();
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
    } catch {
      // ignore
    }
  };

  const handleLogout = () => {
    logout();
    toast.info('You have been signed out.');
    navigate('/login');
  };

  const role = user?.role || 'STUDENT';
  const navItems = [];

  if (role === 'STUDENT') {
    navItems.push(
      { to: '/student', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/items', label: 'Browse Items', icon: Compass },
      { to: '/report', label: 'Report Item', icon: PlusCircle },
      { to: '/my-reports', label: 'My Reports', icon: FileText },
      { to: '/claims', label: 'My Claims', icon: HandHeart },
      { to: '/profile', label: 'Profile', icon: User }
    );
  } else if (role === 'STAFF') {
    navItems.push(
      { to: '/staff', label: 'Helpdesk Dashboard', icon: ClipboardCheck },
      { to: '/items', label: 'Browse Items', icon: Compass },
      { to: '/report', label: 'Report Item', icon: PlusCircle },
      { to: '/claims', label: 'Claims Center', icon: HandHeart },
      { to: '/profile', label: 'Profile', icon: User }
    );
  } else if (role === 'MODERATOR') {
    navItems.push(
      { to: '/moderator', label: 'Moderation Desk', icon: ShieldAlert },
      { to: '/items', label: 'Browse Items', icon: Compass },
      { to: '/profile', label: 'Profile', icon: User }
    );
  } else if (role === 'ADMIN') {
    navItems.push(
      { to: '/admin', label: 'Admin Console', icon: ShieldCheck },
      { to: '/staff', label: 'Staff Helpdesk', icon: ClipboardCheck },
      { to: '/moderator', label: 'Moderation Desk', icon: ShieldAlert },
      { to: '/student', label: 'Student View', icon: LayoutDashboard },
      { to: '/items', label: 'Browse Items', icon: Compass },
      { to: '/report', label: 'Report Item', icon: PlusCircle },
      { to: '/profile', label: 'Profile', icon: User }
    );
  }

  navItems.push({to:'/notifications',label:'Notifications',icon:Bell});
  navItems.push({to:'/recovery',label:'Recovery Timeline',icon:FileText});
  navItems.push({to:'/matches',label:'Potential Matches',icon:Compass});
  navItems.push({to:'/saved',label:'Saved Reports',icon:FileText});
  return (
    <div className="shell">
      <div
        className={`sidebar-backdrop ${sidebarOpen ? 'is-open' : ''}`}
        onClick={() => setSidebarOpen(false)}
      />

      <aside className={`sidebar ${sidebarOpen ? 'is-open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-mark">F</div>
          <div className="brand-text">
            find<span>it</span>
          </div>
          <button
            type="button"
            className="sidebar-close-btn"
            onClick={() => setSidebarOpen(false)}
            aria-label="Close navigation"
          >
            <X size={20} />
          </button>
        </div>

        <nav className="sidebar-nav" aria-label="Main navigation">
          <div className="sidebar-section-label">{ROLE_LABELS[role] || 'My Workspace'}</div>
          {navItems.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              onClick={() => setSidebarOpen(false)}
              className={({ isActive }) => `nav-item ${isActive ? 'is-active' : ''}`}
            >
              <Icon size={18} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer">
          <div className="sidebar-user">
            <div className="avatar-circle">{getInitials(user?.fullName)}</div>
            <div className="sidebar-user-meta">
              <div className="sidebar-user-name">{user?.fullName}</div>
              <div className="sidebar-user-role">
                {ROLE_LABELS[role] || 'Student'}
              </div>
            </div>
          </div>
          <button type="button" className="sidebar-logout" onClick={handleLogout}>
            <LogOut size={16} />
            <span>Sign out</span>
          </button>
        </div>
      </aside>

      <div className="shell-main">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="menu-btn"
              onClick={() => setSidebarOpen(true)}
              aria-label="Open menu"
            >
              <Menu size={22} />
            </button>
            <div>
              <h1 className="topbar-title">{meta.title}</h1>
              <p className="topbar-subtitle">{meta.subtitle}</p>
            </div>
          </div>
          <div className="topbar-right" style={{ position: 'relative' }}>
            <button
              type="button"
              className="icon-btn notif-btn"
              onClick={() => {
                setNotifOpen((v) => !v);
                if (!notifOpen) loadNotifications();
              }}
              aria-label="Notifications" aria-expanded={notifOpen}
            >
              <Bell size={18} />
              {unreadCount > 0 && <span className="notif-dot">{unreadCount > 9 ? '9+' : unreadCount}</span>}
            </button>

            {notifOpen && (
              <div className="notif-popover">
                <div className="notif-head">
                  <strong>Notifications</strong>
                  <button className="btn-link-muted" onClick={()=>{setNotifOpen(false);navigate('/notifications');}}>View all</button>
                  {unreadCount > 0 && (
                    <button type="button" className="btn-link-muted" onClick={handleMarkAllRead}>
                      <CheckCheck size={14} /> Mark all read
                    </button>
                  )}
                </div>
                <div className="notif-list">
                  {notifications.length === 0 ? (
                    <div className="empty-state-sm" style={{ padding: 20 }}>No notifications yet.</div>
                  ) : (
                    notifications.slice(0, 8).map((n) => (
                      <button
                        key={n.id}
                        type="button"
                        className={`notif-item ${n.read ? '' : 'is-unread'}`}
                        onClick={() => {if(!n.read)handleMarkRead(n.id);}}
                      >
                        <div className="notif-title">{n.title}</div>
                        <div className="notif-msg">{n.message}</div>
                        <div className="notif-time">{new Date(n.createdAt).toLocaleString()}</div>
                      </button>
                    ))
                  )}
                </div>
              </div>
            )}

            {(role === 'STUDENT' || role === 'STAFF' || role === 'ADMIN') && (
              <button
                type="button"
                className="btn btn-primary btn-sm"
                onClick={() => navigate('/report')}
              >
                <PlusCircle size={16} />
                <span>New Report</span>
              </button>
            )}
          </div>
        </header>

        <main className="page-content">{children}</main>
      </div>
    </div>
  );
}
