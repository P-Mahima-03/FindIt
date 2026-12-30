import React, {useEffect,useId,useRef} from 'react';
import { AlertTriangle, X } from 'lucide-react';

export default function ConfirmModal({
  open,
  title,
  message,
  confirmLabel = 'Confirm',
  danger = false,
  loading = false,
  onConfirm,
  onCancel,
}) {
  const titleId=useId();
  const messageId=useId();
  const dialogRef=useRef(null);
  useEffect(()=>{
    if(!open)return;
    const before=document.activeElement;
    dialogRef.current?.querySelector('button:not(:disabled)')?.focus();
    return()=>before?.focus?.();
  },[open]);
  if (!open) return null;

  return (
    <div className="modal-overlay" onClick={loading?undefined:onCancel}>
      <div className="modal modal-sm" ref={dialogRef} role="dialog" aria-modal="true" aria-labelledby={titleId} aria-describedby={messageId} onClick={(e) => e.stopPropagation()} onKeyDown={e=>{
        if(e.key==="Escape"&&!loading){e.preventDefault();onCancel?.();}
        if(e.key==="Tab"){const controls=[...dialogRef.current.querySelectorAll("button:not(:disabled)")];if(!controls.length)return;const first=controls[0],last=controls.at(-1);if(e.shiftKey&&document.activeElement===first){e.preventDefault();last.focus();}else if(!e.shiftKey&&document.activeElement===last){e.preventDefault();first.focus();}}
      }}>
        <button type="button" className="modal-close" onClick={onCancel} disabled={loading} aria-label="Close">
          <X size={20} />
        </button>
        <div className="confirm-head">
          <div className={`confirm-icon ${danger ? 'is-danger' : ''}`}>
            <AlertTriangle size={20} />
          </div>
          <div>
            <h3 id={titleId}>{title}</h3>
            <p id={messageId} className="muted">{message}</p>
          </div>
        </div>
        <div className="modal-actions">
          <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={loading}>
            Cancel
          </button>
          <button
            type="button"
            className={`btn ${danger ? 'btn-danger' : 'btn-primary'}`}
            onClick={onConfirm}
            disabled={loading}
          >
            {loading ? 'Processing...' : confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}
