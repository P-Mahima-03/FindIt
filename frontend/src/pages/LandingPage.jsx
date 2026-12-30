import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowUpRight, ShieldCheck, Search, CheckCircle2, MapPin, Calendar, Image as ImageIcon } from 'lucide-react';
import { api, resolveImageUrl } from '../api';
import { useAuth } from '../context/AuthContext';
import { TypeBadge, StatusBadge } from '../components/StatusBadge';

export default function LandingPage() {
  const { user } = useAuth();
  const navigate = useNavigate();
  const [recent, setRecent] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api
      .getItems({ page: 0, size: 6, sortBy: 'createdAt', sortDir: 'desc' })
      .then((res) => setRecent(res.content || []))
      .catch(() => setRecent([]))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="landing">
      <header className="landing-header">
        <Link to="/" className="brand-inline">
          <div className="brand-mark">F</div>
          <span className="brand-text-dark">
            find<span>it</span>
          </span>
        </Link>
        <div className="landing-nav">
          <a href="#recent">Community Reports</a>
          <a href="#how">Recovery Guide</a>
          {user ? (
            <button type="button" className="btn btn-primary btn-sm" onClick={() => navigate('/dashboard')}>
              Go to Dashboard <ArrowUpRight size={15} />
            </button>
          ) : (
            <>
              <Link to="/login" className="btn btn-secondary btn-sm">
                Sign In
              </Link>
              <Link to="/register" className="btn btn-primary btn-sm">
                Create Account
              </Link>
            </>
          )}
        </div>
      </header>

      <main className="landing-main">
        <section className="hero-panel">
          <div className="hero-copy">
            <div className="eyebrow">CAMPUS & COMMUNITY LOST & FOUND</div>
            <h1>
              Lost something?
              <br />
              <em>Let's help you find it.</em>
            </h1>
            <p>
              FindIt brings communities together to recover lost belongings through trusted reports, photo evidence,
              secure ownership claims, and timely moderation.
            </p>
            <div className="hero-cta-row">
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => navigate(user ? '/report' : '/register')}
              >
                {user ? 'Post a Report' : 'Create Account'} <ArrowUpRight size={16} />
              </button>
              <button
                type="button"
                className="btn btn-cream"
                onClick={() => navigate(user ? '/items' : '/login')}
              >
                Explore Listings
              </button>
            </div>
          </div>

          <div className="hero-highlights">
            <div className="highlight-card">
              <Search size={18} />
              <div>
                <strong>Smart Search & Filters</strong>
                <span>Find relevant reports quickly by category, status, item type, and location.</span>
              </div>
            </div>
            <div className="highlight-card">
              <ShieldCheck size={18} />
              <div>
                <strong>Trusted Ownership Verification</strong>
                <span>Each claim is checked against supporting evidence to help return items to their rightful owners.</span>
              </div>
            </div>
            <div className="highlight-card">
              <CheckCircle2 size={18} />
              <div>
                <strong>Live Recovery Tracking</strong>
                <span>Track report progress through status updates, activity history, and administrator review.</span>
              </div>
            </div>
          </div>
        </section>

        <section id="recent" className="landing-section">
          <div className="section-heading-row">
            <div>
              <div className="eyebrow">COMMUNITY BOARD</div>
              <h2>Latest community reports</h2>
            </div>
            <Link to={user ? '/items' : '/login'} className="btn btn-secondary btn-sm">
              Explore all reports <ArrowUpRight size={15} />
            </Link>
          </div>

          {loading ? (
            <div className="cards-grid">
              {[1, 2, 3].map((n) => (
                <div key={n} className="item-card skeleton-card" />
              ))}
            </div>
          ) : recent.length === 0 ? (
            <div className="empty-state">
              <p>No community reports are available yet. Sign in to share the first lost or found item.</p>
            </div>
          ) : (
            <div className="cards-grid">
              {recent.map((item) => {
                const img = resolveImageUrl(item.imageUrl);
                return (
                  <article
                    key={item.id}
                    className="item-card"
                    onClick={() => navigate(user ? `/items?open=${item.id}` : '/login')}
                  >
                    {img ? (
                      <div className="item-card-img">
                        <img src={img} alt={item.title} />
                      </div>
                    ) : (
                      <div className="item-card-img placeholder">
                        <ImageIcon size={26} />
                      </div>
                    )}
                    <div className="item-card-body">
                      <div className="item-card-top">
                        <div className="badge-row">
                          <TypeBadge type={item.type} />
                          <StatusBadge status={item.status} />
                        </div>
                        <span className="item-code">#FI-{String(item.id).padStart(4, '0')}</span>
                      </div>
                      <h3>{item.title}</h3>
                      <p>{item.description}</p>
                      <div className="item-card-meta">
                        <span>
                          <MapPin size={13} /> {item.location}
                        </span>
                        <span>
                          <Calendar size={13} /> {item.eventDate}
                        </span>
                      </div>
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </section>

        <section id="how" className="landing-steps">
          <div className="steps-intro">
            <div className="eyebrow">HOW IT WORKS</div>
            <h2>Recover your lost belongings in three simple steps.</h2>
          </div>
          <div className="step-box">
            <b>01</b>
            <h3>Create an item report</h3>
            <p>Create a lost or found report with item details, category, date, location, and an optional photo.</p>
          </div>
          <div className="step-box">
            <b>02</b>
            <h3>Confirm item ownership</h3>
            <p>Provide specific details to confirm ownership and ensure each claim is properly verified.</p>
          </div>
          <div className="step-box">
            <b>03</b>
            <h3>Complete the recovery process</h3>
            <p>Review and approve ownership claims to keep item recovery information accurate and up to date.</p>
          </div>
        </section>
      </main>

      <footer className="landing-footer">
        <div className="brand-inline">
          <div className="brand-mark brand-mark-sm">F</div>
          <span className="brand-text-dark">
            find<span>it</span>
          </span>
        </div>
        <span>Helping communities reconnect people with their lost belongings.</span>
        <span>© {new Date().getFullYear()} FindIt. All rights reserved.</span>
      </footer>
    </div>
  );
}
