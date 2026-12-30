import {validateImage} from '../lib/image-validation.js';
import React, { useEffect, useState } from 'react';
import {localToday, validateReport} from '../lib/report-validation.js';
import { UploadCloud, X, Image as ImageIcon } from 'lucide-react';
import { api, resolveImageUrl } from '../api';
import { useToast } from '../context/ToastContext';
import {useAuth} from '../context/AuthContext';
import {loadDraft,storeDraft,clearDraft} from '../lib/report-drafts.js';

const CATEGORIES = [
  'Electronics',
  'Accessories',
  'Documents',
  'Keys',
  'Bags & Wallets',
  'Clothing',
  'Books & Stationery',
  'Other',
];

export default function ReportForm({ initialItem = null, onSaved, onCancel }) {
  const toast = useToast();
  const {user}=useAuth();
  const isEdit = Boolean(initialItem);

  const [form, setForm] = useState({
    type: initialItem?.type || 'LOST',
    title: initialItem?.title || '',
    category: initialItem?.category || 'Electronics',
    location: initialItem?.location || '',
    eventDate: initialItem?.eventDate || localToday(),
    description: initialItem?.description || '',
  });
  const [draft,setDraft]=useState(()=>!isEdit&&user?loadDraft(localStorage,user.id):null);
  const saveDraft=()=>{try{setDraft(storeDraft(localStorage,user.id,form));toast.success('Draft saved on this browser.');}catch{toast.error('Unable to save draft.');}};
  const restoreDraft=()=>{if(draft){setForm(draft);setErrors({});}};
  const discardDraft=()=>{try{clearDraft(localStorage,user.id);setDraft(null);}catch{toast.error('Unable to clear stored draft.');}};
  const [categories, setCategories] = useState(CATEGORIES);
  useEffect(() => {
    let live=true;
    api.getCategories().then(list => {if(live && Array.isArray(list))setCategories(list);}).catch(() => {});
    return () => {live=false;};
  }, []);
  const categoryOptions = [...new Set([...categories, form.category].filter(Boolean))];
  const [imageFile, setImageFile] = useState(null);
  const [previewUrl, setPreviewUrl] = useState(initialItem?.imageUrl ? resolveImageUrl(initialItem.imageUrl) : null);
  useEffect(() => () => {if(previewUrl?.startsWith('blob:'))URL.revokeObjectURL(previewUrl);}, [previewUrl]);
  const [errors, setErrors] = useState({});
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (initialItem) {
      setForm({
        type: initialItem.type,
        title: initialItem.title,
        category: initialItem.category,
        location: initialItem.location,
        eventDate: initialItem.eventDate,
        description: initialItem.description,
      });
      setPreviewUrl(initialItem.imageUrl ? resolveImageUrl(initialItem.imageUrl) : null);
      setImageFile(null);
    }
  }, [initialItem]);

  const handleFileChange = (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const error = validateImage(file);
    if(error){toast.error(error);e.target.value='';return;}
    setImageFile(file);
    setPreviewUrl(URL.createObjectURL(file));
  };

  const validate = () => {
    const e = validateReport(form);
    setErrors(e);
    return Object.keys(e).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (submitting || !validate()) return;

    setSubmitting(true);
    try {
      const saved = isEdit
        ? await api.updateItem(initialItem.id, form)
        : await api.createItem(form);

      if(!isEdit&&user){try{clearDraft(localStorage,user.id);setDraft(null);}catch{/* Report is already saved. */}}
      let result = saved;
      if (imageFile) {
        try { result = await api.uploadItemImage(saved.id, imageFile) || saved; }
        catch {
          toast.error('Report saved, but the photo upload failed. Edit your report to retry.');
          onSaved?.(saved);
          return;
        }
      }

      toast.success(isEdit ? 'Report updated successfully.' : 'Report posted successfully!');
      onSaved?.(result);
    } catch (err) {
      if (err.fieldErrors) setErrors(err.fieldErrors);
      toast.error(err.message);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form className="report-form" onSubmit={handleSubmit} noValidate>
      {!isEdit&&user&&<div className="filter-controls"><button type="button" className="btn btn-secondary btn-sm" disabled={submitting} onClick={saveDraft}>Save draft</button>{draft&&<><button type="button" className="btn btn-secondary btn-sm" disabled={submitting} onClick={restoreDraft}>Restore draft</button><button type="button" className="btn btn-secondary btn-sm" disabled={submitting} onClick={discardDraft}>Discard saved draft</button></>}<span className="muted-xs">Drafts store text on this browser, not uploaded photos.</span></div>}
      <div className="type-toggle-row">
        {['LOST', 'FOUND'].map((t) => (
          <button
            key={t}
            type="button"
            className={`type-option ${form.type === t ? `is-active is-${t.toLowerCase()}` : ''}`}
            onClick={() => setForm({ ...form, type: t })}
          >
            {t === 'LOST' ? 'I Lost an Item' : 'I Found an Item'}
          </button>
        ))}
      </div>

      <div className="form-grid-2">
        <label className="field">
          <span>Item Title *</span>
          <input
            type="text"
            placeholder="e.g., Silver MacBook Pro 14"
            maxLength={160}
            aria-invalid={!!errors.title}
            value={form.title}
            onChange={(e) => setForm({ ...form, title: e.target.value })}
          />
          {errors.title && <small className="field-error">{errors.title}</small>}
        </label>

        <label className="field">
          <span>Category *</span>
          <select value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })}>
            {categoryOptions.map((cat) => (
              <option key={cat} value={cat}>
                {cat}
              </option>
            ))}
          </select>
          {errors.category && <small className="field-error">{errors.category}</small>}
        </label>
      </div>

      <div className="form-grid-2">
        <label className="field">
          <span>Location *</span>
          <input
            type="text"
            placeholder="e.g., Central Library, 2nd Floor"
            maxLength={200}
            aria-invalid={!!errors.location}
            value={form.location}
            onChange={(e) => setForm({ ...form, location: e.target.value })}
          />
          {errors.location && <small className="field-error">{errors.location}</small>}
        </label>

        <label className="field">
          <span>Date *</span>
          <input
            type="date"
            max={localToday()}
            value={form.eventDate}
            onChange={(e) => setForm({ ...form, eventDate: e.target.value })}
          />
          {errors.eventDate && <small className="field-error">{errors.eventDate}</small>}
        </label>
      </div>

      <label className="field">
        <span>Description *</span>
        <textarea
          rows={4}
          placeholder="Include color, brand, unique marks, stickers, or where exactly it was seen..."
          maxLength={1500}
          aria-invalid={!!errors.description}
          value={form.description}
          onChange={(e) => setForm({ ...form, description: e.target.value })}
        />
        {errors.description && <small className="field-error">{errors.description}</small>}
        <small className="muted-xs">{form.description.length}/1500 characters</small>
      </label>

      <div className="field">
        <span>Item Photo (Optional, max 5MB)</span>
        <div className="upload-zone">
          {previewUrl ? (
            <div className="upload-preview">
              <img src={previewUrl} alt="Item preview" />
              <button
                type="button"
                className="upload-remove"
                onClick={() => {
                  setImageFile(null);
                  setPreviewUrl(null);
                }}
                aria-label="Remove preview"
              >
                <X size={16} />
              </button>
            </div>
          ) : (
            <label className="upload-prompt">
              <input type="file" accept="image/png,image/jpeg,image/webp,image/gif" onChange={handleFileChange} hidden />
              <div className="upload-icon-wrap">
                <UploadCloud size={24} />
              </div>
              <strong>Click to upload an image</strong>
              <span>PNG, JPG, WEBP or GIF up to 5MB</span>
            </label>
          )}
        </div>
        {previewUrl && !imageFile && (
          <label className="btn-link-muted" style={{ marginTop: 6, display: 'inline-flex', alignItems: 'center', gap: 5, cursor: 'pointer' }}>
            <input type="file" accept="image/png,image/jpeg,image/webp,image/gif" onChange={handleFileChange} hidden />
            <ImageIcon size={14} /> Replace photo
          </label>
        )}
      </div>

      <div className="form-actions">
        {onCancel && (
          <button type="button" className="btn btn-secondary" onClick={onCancel} disabled={submitting}>
            Cancel
          </button>
        )}
        <button type="submit" className="btn btn-primary" disabled={submitting}>
          {submitting ? 'Saving...' : isEdit ? 'Save Changes' : 'Publish Report'}
        </button>
      </div>
    </form>
  );
}
