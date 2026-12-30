import React, { useEffect, useState } from 'react';
import { Check, Ban, HandHeart, Inbox, Send, X } from 'lucide-react';
import { api } from '../api';
import {filterClaims} from '../lib/claim-filters.js';
import { useToast } from '../context/ToastContext';
import { StatusBadge, TypeBadge } from '../components/StatusBadge';

export default function ClaimsPage() {
  const toast = useToast();
  const [tab, setTab] = useState('incoming');
  const [incoming, setIncoming] = useState([]);
  const [myClaims, setMyClaims] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError,setLoadError]=useState('');
  const [query,setQuery]=useState('');
  const [statusFilter,setStatusFilter]=useState('');

  const [reviewTarget, setReviewTarget] = useState(null);
  const [reviewNote, setReviewNote] = useState('');
  const [disputeTarget, setDisputeTarget] = useState(null);
  const [disputeReason, setDisputeReason] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const loadClaims = async () => {
    setLoading(true);
    setLoadError('');
    try {
      const [inc, mine] = await Promise.all([api.getIncomingClaims(), api.getMyClaims()]);
      setIncoming(inc || []);
      setMyClaims(mine || []);
    } catch (err) {
      setLoadError(err.message || 'Could not load claims.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadClaims();
  }, []);

  const openReview = (claim, status) => {
    setReviewTarget({ claim, status });
    setReviewNote(
      status === 'APPROVED'
        ? 'Ownership proof verified. Please contact me to coordinate pickup.'
        : 'The provided details did not match the item.'
    );
  };

  const submitReview = async (e) => {
    e.preventDefault();
    if (!reviewTarget || submitting) return;
    if(reviewNote.trim().length>500){toast.error('Review note must be 500 characters or fewer.');return;}
    setSubmitting(true);
    try {
      await api.reviewClaim(reviewTarget.claim.id, reviewTarget.status, reviewNote.trim());
      toast.success(
        reviewTarget.status === 'APPROVED'
          ? 'Claim approved! Item status updated to Claimed.'
          : 'Claim rejected.'
      );
      setReviewTarget(null);
      loadClaims();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const submitDispute = async (e) => {
    e.preventDefault();
    if(submitting)return;
    if (!disputeTarget || disputeReason.trim().length < 5 || disputeReason.trim().length>500) {
      toast.error('Please provide a dispute reason between 5 and 500 characters.');
      return;
    }
    setSubmitting(true);
    try {
      await api.disputeClaim(disputeTarget.id, disputeReason.trim());
      toast.success('Claim escalated to moderators for review.');
      setDisputeTarget(null);
      setDisputeReason('');
      loadClaims();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  const pendingIncomingCount = incoming.filter((c) => c.status === 'PENDING').length;
  const sourceList = tab === 'incoming' ? incoming : myClaims;
  const activeList=filterClaims(sourceList,{query,status:statusFilter});

  return (
    <div className="dashboard-stack">
      <div className="tabs-bar">
        <button
          type="button"
          className={`tab-pill ${tab === 'incoming' ? 'is-active' : ''}`}
          onClick={() => setTab('incoming')}
        >
          <Inbox size={16} />
          <span>Received on My Items</span>
          {pendingIncomingCount > 0 && <span className="tab-count">{pendingIncomingCount}</span>}
        </button>
        <button
          type="button"
          className={`tab-pill ${tab === 'mine' ? 'is-active' : ''}`}
          onClick={() => setTab('mine')}
        >
          <Send size={16} />
          <span>My Submitted Claims</span>
          <span className="tab-count subtle">{myClaims.length}</span>
        </button>
      </div>

      <div className="panel filters-panel"><div className="filter-controls"><input type="search" aria-label="Search claims" placeholder="Search claim, report or location" value={query} onChange={e=>setQuery(e.target.value)}/><select aria-label="Claim status" value={statusFilter} onChange={e=>setStatusFilter(e.target.value)}><option value="">All statuses</option>{['PENDING','APPROVED','REJECTED','DISPUTED'].map(s=><option key={s} value={s}>{s}</option>)}</select><button type="button" className="btn btn-secondary btn-sm" onClick={()=>{setQuery('');setStatusFilter('');}}>Clear</button><span className="muted-xs">{activeList.length} of {sourceList.length} claims</span></div></div>
      {loading ? (
        <div className="panel skeleton-card" style={{ height: 260 }} />
      ) : loadError ? (
        <div className="panel empty-state" role="alert"><h3>Could not load claims</h3><p>{loadError}</p><button className="btn btn-primary" onClick={loadClaims}>Retry</button></div>
      ) : activeList.length === 0 ? (
        <div className="panel empty-state">
          <HandHeart size={32} className="muted-icon" />
          <h3>{sourceList.length ? 'No claims match your filters' : tab === 'incoming' ? 'No incoming claims yet' : 'No submitted claims yet'}</h3>
          <p>
            {tab === 'incoming'
              ? 'When someone claims one of your found items, their ownership proof will appear here.'
              : 'Browse found items and submit ownership proof to reclaim a lost belonging.'}
          </p>
        </div>
      ) : (
        <div className="claims-list">
          {activeList.map((c) => (
            <div key={c.id} className="panel claim-card">
              <div className="claim-card-head">
                <div>
                  <div className="badge-row">
                    <TypeBadge type={c.itemType} />
                    <StatusBadge status={c.status} />
                    <span className="item-code">Claim #{c.id} · Item #FI-{String(c.itemId).padStart(4, '0')}</span>
                  </div>
                  <h3>{c.itemTitle}</h3>
                  <p className="muted-xs">
                    {tab === 'incoming'
                      ? `Claimant: ${c.claimantName} (${c.claimantEmail})`
                      : `Reporter: ${c.itemReporterName} (${c.itemReporterEmail})`}
                    {' · '}
                    {c.itemLocation}
                  </p>
                </div>
                <div className="muted-xs">{new Date(c.createdAt).toLocaleDateString()}</div>
              </div>

              <div className="claim-proof-box">
                <span className="claim-proof-label">Ownership Evidence</span>
                <p>{c.proof}</p>
              </div>

              {c.reviewNote && (
                <div className="claim-note">
                  <strong>Review note{c.reviewedByName ? ` (${c.reviewedByName})` : ''}:</strong> {c.reviewNote}
                </div>
              )}

              {tab === 'incoming' && c.status === 'PENDING' && (
                <div className="claim-actions-row">
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() => openReview(c, 'APPROVED')}
                  >
                    <Check size={15} /> Approve Claim
                  </button>
                  <button
                    type="button"
                    className="btn btn-danger-outline btn-sm"
                    onClick={() => openReview(c, 'REJECTED')}
                  >
                    <Ban size={15} /> Reject
                  </button>
                </div>
              )}

              {tab === 'mine' && (c.status === 'PENDING' || c.status === 'REJECTED') && !c.disputed && (
                <div className="claim-actions-row">
                  <button
                    type="button"
                    className="btn btn-secondary btn-xs"
                    onClick={() => {
                      setDisputeTarget(c);
                      setDisputeReason('');
                    }}
                  >
                    Dispute / Escalate to Moderator
                  </button>
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      {reviewTarget && (
        <div className="modal-overlay" onClick={() => {if(!submitting)setReviewTarget(null);}}>
          <form className="modal modal-sm" role="dialog" aria-modal="true" aria-label="Claim action" onClick={(e) => e.stopPropagation()} onSubmit={submitReview}>
            <button type="button" className="modal-close" aria-label="Close" disabled={submitting} onClick={() => {if(!submitting)setReviewTarget(null);}}>
              <X size={20} />
            </button>
            <h3 className="modal-heading">
              {reviewTarget.status === 'APPROVED' ? 'Approve Claim' : 'Reject Claim'}
            </h3>
            <p className="muted-sm">
              Item: <strong>{reviewTarget.claim.itemTitle}</strong> · Claimant:{' '}
              <strong>{reviewTarget.claim.claimantName}</strong>
            </p>
            <label className="field" style={{ marginTop: 14 }}>
              <span>Review note (optional)</span>
              <textarea
                rows={3}
                maxLength={500}
                value={reviewNote}
                onChange={(e) => setReviewNote(e.target.value)}
                placeholder="Add a note for the claimant..."
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => {if(!submitting)setReviewTarget(null);}}>
                Cancel
              </button>
              <button
                type="submit"
                className={`btn ${reviewTarget.status === 'APPROVED' ? 'btn-primary' : 'btn-danger'}`}
                disabled={submitting}
              >
                {submitting
                  ? 'Saving...'
                  : reviewTarget.status === 'APPROVED'
                  ? 'Confirm Approval'
                  : 'Confirm Rejection'}
              </button>
            </div>
          </form>
        </div>
      )}

      {disputeTarget && (
        <div className="modal-overlay" onClick={() => {if(!submitting)setDisputeTarget(null);}}>
          <form className="modal modal-sm" role="dialog" aria-modal="true" aria-label="Claim action" onClick={(e) => e.stopPropagation()} onSubmit={submitDispute}>
            <button type="button" className="modal-close" aria-label="Close" disabled={submitting} onClick={() => {if(!submitting)setDisputeTarget(null);}}>
              <X size={20} />
            </button>
            <h3 className="modal-heading">Dispute Claim</h3>
            <p className="muted-sm">
              Escalate claim #{disputeTarget.id} for <strong>{disputeTarget.itemTitle}</strong> to a moderator.
            </p>
            <label className="field" style={{ marginTop: 14 }}>
              <span>Reason for dispute *</span>
              <textarea
                rows={3}
                required
                minLength={5}
                maxLength={500}
                value={disputeReason}
                onChange={(e) => setDisputeReason(e.target.value)}
                placeholder="Explain why a moderator should review this claim..."
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="btn btn-secondary" onClick={() => {if(!submitting)setDisputeTarget(null);}}>
                Cancel
              </button>
              <button type="submit" className="btn btn-primary" disabled={submitting}>
                {submitting ? 'Escalating...' : 'Submit Dispute'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
