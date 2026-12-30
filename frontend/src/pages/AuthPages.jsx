import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Eye, EyeOff, ArrowRight, ShieldCheck, Search, Sparkles } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { getRoleHome } from '../api';
import {validateRegistration} from '../lib/registration-validation.js';

function AuthShell({ title, subtitle, children, footer }) {
  return (
    <div className="auth-page">
      <div className="auth-brand-panel">
        <Link to="/" className="brand-inline">
          <div className="brand-mark brand-mark-light">F</div>
          <span className="brand-text">
            find<span>it</span>
          </span>
        </Link>

        <div className="auth-brand-content">
          <div className="eyebrow eyebrow-light">LOST & FOUND PLATFORM</div>
          <h1>Every lost item deserves a way back home.</h1>
          <p>
            A modern, secure platform for communities and campuses to report, track, verify,
            and recover belongings with confidence.
          </p>

          <div className="auth-feature-list">
            <div className="auth-feature">
              <ShieldCheck size={18} />
              <span>JWT-secured accounts with role-based moderation</span>
            </div>
            <div className="auth-feature">
              <Search size={18} />
              <span>Advanced search, filters, categories & image uploads</span>
            </div>
            <div className="auth-feature">
              <Sparkles size={18} />
              <span>Verified ownership claims with live status updates</span>
            </div>
          </div>
        </div>

        <div className="auth-brand-foot">© {new Date().getFullYear()} FindIt · Secure Campus Recovery</div>
      </div>

      <div className="auth-form-panel">
        <div className="auth-card">
          <div className="auth-mobile-brand">
            <Link to="/" className="brand-inline">
              <div className="brand-mark">F</div>
              <span className="brand-text-dark">
                find<span>it</span>
              </span>
            </Link>
          </div>
          <h2>{title}</h2>
          <p className="auth-subtitle">{subtitle}</p>
          {children}
          <div className="auth-footer-link">{footer}</div>
        </div>
      </div>
    </div>
  );
}

export function LoginPage() {
  const { login } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPw, setShowPw] = useState(false);
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if(loading)return;
    setError('');
    if (!email.trim() || !password) {
      setError('Please enter both your email and password.');
      return;
    }
    setLoading(true);
    try {
      const u = await login(email.trim().toLowerCase(), password);
      toast.success(`Welcome back, ${u.fullName}!`);
      navigate(getRoleHome(u.role));
    } catch (err) {
      setError(err.message || 'Invalid email or password.');
    } finally {
      setLoading(false);
    }
  };

  const fillDemo = (demoEmail, demoPassword) => {
    setEmail(demoEmail);
    setPassword(demoPassword);
    setError('');
  };

  return (
    <AuthShell
      title="Sign in to FindIt"
      subtitle="Enter your credentials to access your dashboard and reports."
      footer={
        <>
          Don't have an account? <Link to="/register">Create one</Link>
        </>
      }
    >
      {error && <div className="alert alert-error">{error}</div>}

      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        <label className="field">
          <span>Email address</span>
          <input
            type="email"
            autoComplete="email"
            placeholder="you@example.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
        </label>

        <label className="field">
          <span>Password</span>
          <div className="password-wrap">
            <input
              type={showPw ? 'text' : 'password'}
              autoComplete="current-password"
              placeholder="Enter your password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              required
            />
            <button
              type="button"
              className="password-toggle"
              onClick={() => setShowPw((v) => !v)}
              aria-label={showPw ? 'Hide password' : 'Show password'}
            >
              {showPw ? <EyeOff size={17} /> : <Eye size={17} />}
            </button>
          </div>
        </label>

        <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
          {loading ? 'Signing in...' : 'Sign In'} <ArrowRight size={16} />
        </button>
      </form>

      <div className="demo-box">
        <div className="demo-box-title">Quick demo accounts (all 4 roles)</div>
        <div className="demo-pills">
          <button type="button" onClick={() => fillDemo('student@example.com', 'Student@123')}>
            Student: student@example.com
          </button>
          <button type="button" onClick={() => fillDemo('staff@findit.app', 'Staff@123')}>
            Staff: staff@findit.app
          </button>
          <button type="button" onClick={() => fillDemo('moderator@findit.app', 'Mod@123')}>
            Moderator: moderator@findit.app
          </button>
          <button type="button" onClick={() => fillDemo('admin@findit.app', 'Admin@123')}>
            Admin: admin@findit.app
          </button>
        </div>
      </div>
    </AuthShell>
  );
}

export function RegisterPage() {
  const { register } = useAuth();
  const toast = useToast();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    department: '',
    password: '',
    confirmPassword: '',
  });
  const [showPw, setShowPw] = useState(false);
  const [errors, setErrors] = useState({});
  const [topError, setTopError] = useState('');
  const [loading, setLoading] = useState(false);

  const validate = () => {
    const e = validateRegistration(form);
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setTopError('');
    if (loading || !validate()) return;
    setLoading(true);
    try {
      const user = await register({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        phone: form.phone.trim(),
        department: form.department.trim(),
        password: form.password,
      });
      toast.success(`Account created! Welcome, ${user.fullName}.`);
      navigate(getRoleHome(user.role));
    } catch (err) {
      if (err.fieldErrors) setErrors(err.fieldErrors);
      setTopError(err.message || 'Could not create your account.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <AuthShell
      title="Create your account"
      subtitle="Join FindIt to report items, verify ownership, and track recoveries."
      footer={
        <>
          Already have an account? <Link to="/login">Sign in</Link>
        </>
      }
    >
      {topError && <div className="alert alert-error">{topError}</div>}

      <form className="auth-form" onSubmit={handleSubmit} noValidate>
        <label className="field">
          <span>Full name *</span>
          <input
            type="text"
            placeholder="Alex Rivera"
            maxLength={120} aria-invalid={!!errors.fullName} value={form.fullName}
            onChange={(e) => setForm({ ...form, fullName: e.target.value })}
          />
          {errors.fullName && <small className="field-error">{errors.fullName}</small>}
        </label>

        <label className="field">
          <span>Email address *</span>
          <input
            type="email"
            placeholder="alex@university.edu"
            maxLength={254} aria-invalid={!!errors.email} value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })}
          />
          {errors.email && <small className="field-error">{errors.email}</small>}
        </label>

        <div className="form-grid-2">
          <label className="field">
            <span>Phone (optional)</span>
            <input
              type="tel"
              placeholder="+1 555-0123"
              maxLength={40} aria-invalid={!!errors.phone} value={form.phone}
              onChange={(e) => setForm({ ...form, phone: e.target.value })}
            />
          </label>
          <label className="field">
            <span>Department (optional)</span>
            <input
              type="text"
              placeholder="Computer Science"
              maxLength={120} aria-invalid={!!errors.department} value={form.department}
              onChange={(e) => setForm({ ...form, department: e.target.value })}
            />
          </label>
        </div>

        <label className="field">
          <span>Password *</span>
          <div className="password-wrap">
            <input
              type={showPw ? 'text' : 'password'}
              placeholder="Minimum 6 characters"
              maxLength={100} aria-invalid={!!errors.password} value={form.password}
              onChange={(e) => setForm({ ...form, password: e.target.value })}
            />
            <button
              type="button"
              className="password-toggle"
              onClick={() => setShowPw((v) => !v)}
              aria-label={showPw ? 'Hide password' : 'Show password'}
            >
              {showPw ? <EyeOff size={17} /> : <Eye size={17} />}
            </button>
          </div>
          {errors.password && <small className="field-error">{errors.password}</small>}
        </label>

        <label className="field">
          <span>Confirm password *</span>
          <input
            type={showPw ? 'text' : 'password'}
            placeholder="Re-enter password"
            maxLength={100} aria-invalid={!!errors.confirmPassword} value={form.confirmPassword}
            onChange={(e) => setForm({ ...form, confirmPassword: e.target.value })}
          />
          {errors.confirmPassword && <small className="field-error">{errors.confirmPassword}</small>}
        </label>

        <button type="submit" className="btn btn-primary btn-full" disabled={loading}>
          {loading ? 'Creating account...' : 'Create Account'} <ArrowRight size={16} />
        </button>
      </form>
    </AuthShell>
  );
}
