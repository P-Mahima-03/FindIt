import React, { useEffect, useState, useRef } from 'react';
import {readSaved,toggleSaved} from '../lib/saved-reports.js';
import {copyReportLink,reportLink} from '../lib/report-links.js';
import {
  X,
  MapPin,
  Calendar,
  Tag,
  User as UserIcon,
  Mail,
  Flag,
  Pencil,
  Trash2,
  Check,
  Ban,
  HandHeart,
  Image as ImageIcon,
} from 'lucide-react';
import { api, resolveImageUrl } from '../api';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { TypeBadge, StatusBadge } from './StatusBadge';

export default function ItemModal({ item, open, onClose, onEdit, onDelete, onUpdated }) {
  const { user } = useAuth();
  const toast = useToast();
  const [savedIds,setSavedIds]=useState([]);
  useEffect(()=>{setSavedIds(user?readSaved(localStorage,user.id):[]);},[user?.id,open,item?.id]);
  const shareReport=async()=>{try{await copyReportLink(navigator.clipboard,window.location.origin,item.id);toast.success('Report link copied.');}catch{toast.info('Copy the report link from the field above.');}};
  const saveReport=()=>{try{setSavedIds(toggleSaved(localStorage,user.id,item.id));}catch{toast.error('Unable to update saved reports.');}};
  const dialogRef=useRef(null);
  useEffect(()=>{if(!open)return;const previous=document.activeElement;dialogRef.current?.querySelector('button')?.focus();return()=>previous?.focus?.();},[open]);
  const [proof, setProof] = useState('');
  const [claimLoading, setClaimLoading] = useState(false);
  const [showFlagForm, setShowFlagForm] = useState(false);
  const [flagReason, setFlagReason] = useState('');
  const [flagLoading, setFlagLoading] = useState(false);
  const [claims, setClaims] = useState([]);
  const [claimsLoading, setClaimsLoading] = useState(false);
  const [reviewingId, setReviewingId] = useState(null);

  const isOwner = Boolean(
    user && item && (item.reporterId === user.id || item.reporterEmail?.toLowerCase() === user.email?.toLowerCase())
  );
  const isAdmin = user?.role === 'ADMIN';
  const isStaff = user?.role === 'STAFF';
  const isModerator = user?.role === 'MODERATOR';
  const canManage = isOwner || isAdmin;
  const canViewClaims = isOwner || isAdmin || isStaff || isModerator;
  const canClaim =
    user &&
    item &&
    item.type === 'FOUND' &&
    (item.status === 'OPEN' || item.status === 'VERIFIED' || item.status === 'CLAIM_PENDING') &&
    !isOwner;

  useEffect(() => {
    let live=true;
    setClaimsLoading(false);
    setProof('');
    setShowFlagForm(false);
    setFlagReason('');
    setClaims([]);
    if (open && item && canViewClaims) {
      setClaimsLoading(true);
      api
        .getItemClaims(item.id)
        .then(list=>{if(live)setClaims(list);})
        .catch(()=>{if(live)setClaims([]);})
        .finally(()=>{if(live)setClaimsLoading(false);});
    }
    return()=>{live=false;};
  }, [open, item?.id, canViewClaims]);

  if (!open || !item) return null;

  const imageSrc = resolveImageUrl(item.imageUrl);

  const handleClaimSubmit = async (e) => {
    e.preventDefault();
    if(claimLoading)return;
    if (proof.trim().length < 10 || proof.trim().length>1200) {
      toast.error('Please provide 10–1200 characters of ownership proof.');
      return;
    }
    setClaimLoading(true);
    try {
      await api.submitClaim(item.id, proof.trim());
      toast.success('Claim submitted! The reporter will review your proof.');
      setProof('');
      onUpdated?.();
      onClose();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setClaimLoading(false);
    }
  };

  const handleFlagSubmit = async (e) => {
    e.preventDefault();
    if(flagLoading)return;
    if (flagReason.trim().length < 5 || flagReason.trim().length>500) {
      toast.error('Please provide a flag reason between 5 and 500 characters.');
      return;
    }
    setFlagLoading(true);
    try {
      await api.flagItem(item.id, flagReason.trim());
      toast.success('Listing flagged for admin review.');
      setShowFlagForm(false);
      setFlagReason('');
      onUpdated?.();
      onClose();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setFlagLoading(false);
    }
  };

  const handleReview = async (claimId, status) => {
    setReviewingId(claimId);
    try {
      await api.reviewClaim(claimId, status, status === 'APPROVED' ? 'Ownership verified.' : 'Proof did not match.');
      toast.success(`Claim ${status.toLowerCase()}.`);
      const updated = await api.getItemClaims(item.id);
      setClaims(updated);
      onUpdated?.();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setReviewingId(null);
    }
  };

  return (
    <div className="modal-overlay" onClick={claimLoading||flagLoading||reviewingId?undefined:onClose}>
      <div className="modal modal-lg" role="dialog" aria-modal="true" aria-label="Report details" ref={dialogRef} onClick={(e) => e.stopPropagation()} onKeyDown={e=>{if(e.key==='Escape'&&!claimLoading&&!flagLoading&&!reviewingId){e.preventDefault();onClose();}}}>
        <div className="filter-controls"><input aria-label="Shareable report link" readOnly value={reportLink(window.location.origin,item.id)} onFocus={e=>e.target.select()}/><button type="button" className="btn btn-secondary btn-sm" onClick={shareReport}>Copy report link</button></div>
        {user && <button type="button" className="btn btn-secondary btn-sm" aria-pressed={savedIds.includes(Number(item.id))} onClick={saveReport}>{savedIds.includes(Number(item.id))?"Remove from saved":"Save report"}</button>}
        <button type="button" className="modal-close" disabled={!!(claimLoading||flagLoading||reviewingId)} onClick={onClose} aria-label="Close">
          <X size={20} />
        </button>

        <div className="item-modal-top">
          <div className="badge-row">
            <TypeBadge type={item.type} />
            <StatusBadge status={item.status} />
            {item.flagged && (
              <span className="badge badge-flagged">
                <Flag size={12} /> Flagged
              </span>
            )}
            <span className="item-code">#FI-{String(item.id).padStart(4, '0')}</span>
          </div>
          <h2 className="item-modal-title">{item.title}</h2>
        </div>

        <div className="item-modal-grid">
          <div>
            {imageSrc ? (
              <div className="item-modal-img-wrap">
                <img src={imageSrc} alt={item.title} className="item-modal-img" />
              </div>
            ) : (
              <div className="item-modal-img-placeholder">
                <ImageIcon size={34} />
                <span>No photo attached</span>
              </div>
            )}

            <div className="item-detail-meta">
              <div className="meta-line">
                <Tag size={15} /> <span>{item.category}</span>
              </div>
              <div className="meta-line">
                <MapPin size={15} /> <span>{item.location}</span>
              </div>
              <div className="meta-line">
                <Calendar size={15} /> <span>{item.eventDate}</span>
              </div>
              <div className="meta-line">
                <UserIcon size={15} /> <span>Reported by {item.reporterName}</span>
              </div>
              <div className="meta-line">
                <Mail size={15} /> <span>{item.reporterEmail}</span>
              </div>
            </div>

            {canManage && (
              <div className="item-modal-manage">
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => onEdit?.(item)}>
                  <Pencil size={15} /> Edit Report
                </button>
                <button type="button" className="btn btn-danger-outline btn-sm" onClick={() => onDelete?.(item)}>
                  <Trash2 size={15} /> Delete
                </button>
              </div>
            )}
          </div>

          <div className="item-modal-right">
            <div className="detail-block">
              <h4>Description</h4>
              <p className="detail-desc">{item.description}</p>
            </div>

            {item.flagged && item.flagReason && (
              <div className="alert alert-warning">
                <Flag size={16} />
                <span>
                  <strong>Flagged:</strong> {item.flagReason}
                </span>
              </div>
            )}

            {canClaim && (
              <form className="detail-block claim-box" onSubmit={handleClaimSubmit}>
                <h4>
                  <HandHeart size={16} /> Claim this found item
                </h4>
                <p className="muted-sm">
                  Describe unique details (serial number, stickers, marks, or contents) only the real owner would know.
                </p>
                <textarea
                  rows={3}
                  required
                  maxLength={1200}
                  value={proof}
                  onChange={(e) => setProof(e.target.value)}
                  placeholder="Provide proof of ownership..."
                />
                <button type="submit" className="btn btn-primary btn-full" disabled={claimLoading}>
                  {claimLoading ? 'Submitting...' : 'Submit Ownership Claim'}
                </button>
              </form>
            )}

            {canViewClaims && (
              <div className="detail-block">
                <h4>Claims ({claims.length})</h4>
                {claimsLoading ? (
                  <p className="muted-sm">Loading claims...</p>
                ) : claims.length === 0 ? (
                  <p className="muted-sm">No claims have been submitted for this item yet.</p>
                ) : (
                  <div className="mini-claims-list">
                    {claims.map((c) => (
                      <div key={c.id} className="mini-claim-card">
                        <div className="mini-claim-head">
                          <div>
                            <strong>{c.claimantName}</strong>
                            <span className="muted-xs"> · {c.claimantEmail}</span>
                          </div>
                          <StatusBadge status={c.status} />
                        </div>
                        <p className="mini-claim-proof">{c.proof}</p>
                        {c.status === 'PENDING' && (
                          <div className="mini-claim-actions">
                            <button
                              type="button"
                              className="btn btn-primary btn-xs"
                              disabled={reviewingId === c.id}
                              onClick={() => handleReview(c.id, 'APPROVED')}
                            >
                              <Check size={14} /> Approve
                            </button>
                            <button
                              type="button"
                              className="btn btn-danger-outline btn-xs"
                              disabled={reviewingId === c.id}
                              onClick={() => handleReview(c.id, 'REJECTED')}
                            >
                              <Ban size={14} /> Reject
                            </button>
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {user && !isOwner && !item.flagged && (
              <div className="flag-section">
                {!showFlagForm ? (
                  <button
                    type="button"
                    className="btn-link-muted"
                    onClick={() => setShowFlagForm(true)}
                  >
                    <Flag size={14} /> Report suspicious listing
                  </button>
                ) : (
                  <form className="flag-form" onSubmit={handleFlagSubmit}>
                    <textarea
                      rows={2}
                      required
                      placeholder="Explain why this listing seems suspicious or inaccurate..."
                      maxLength={500}
                      value={flagReason}
                      onChange={(e) => setFlagReason(e.target.value)}
                    />
                    <div className="flag-actions">
                      <button
                        type="button"
                        className="btn btn-secondary btn-xs"
                        onClick={() => setShowFlagForm(false)}
                      >
                        Cancel
                      </button>
                      <button type="submit" className="btn btn-danger btn-xs" disabled={flagLoading}>
                        {flagLoading ? 'Sending...' : 'Submit Flag'}
                      </button>
                    </div>
                  </form>
                )}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
