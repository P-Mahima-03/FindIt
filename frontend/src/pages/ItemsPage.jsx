import {filterPersonalReports,hasFilters,formatSearchResultCount} from '../lib/listing-filters.js';
import React, { useCallback, useEffect, useState, useRef } from 'react';
import { useSearchParams } from 'react-router-dom';
import {
  Search,
  MapPin,
  Calendar,
  Flag,
  LayoutGrid,
  List as ListIcon,
  ChevronLeft,
  ChevronRight,
  Copy,
  Image as ImageIcon,
  Pencil,
  Trash2,
  X,
} from 'lucide-react';
import { api, resolveImageUrl } from '../api';
import {downloadCsv} from '../lib/csv-export.js';
import {readPresets,savePreset,deletePreset} from '../lib/search-presets.js';
import { formatClaimCount } from '../lib/claim-filters.js';
import { formatRelativeDate, formatItemAge, formatAbsoluteDate } from '../lib/relative-date.js';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { TypeBadge, StatusBadge } from '../components/StatusBadge';
import ItemModal from '../components/ItemModal';
import ConfirmModal from '../components/ConfirmModal';
import ReportForm from '../components/ReportForm';

const formatReportId = (id) => `FI-${String(id).padStart(4, '0')}`;

export default function ItemsPage({ myOnly = false }) {
  const { user } = useAuth();
  const toast = useToast();
  const [searchParams, setSearchParams] = useSearchParams();

  const [items, setItems] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [viewMode, setViewMode] = useState(()=>{try{return localStorage.getItem('findit_report_view')==='table'?'table':'grid';}catch{return 'grid';}});
  useEffect(()=>{try{localStorage.setItem('findit_report_view',viewMode);}catch{/* unavailable storage */}},[viewMode]);

  // Filters & pagination
  const [q, setQ] = useState('');
  const [type, setType] = useState('');
  const [category, setCategory] = useState('');
  const [status, setStatus] = useState('');
  const [locationFilter, setLocationFilter] = useState('');
  const [dateFrom, setDateFrom] = useState('');
  const [dateTo,setDateTo]=useState('');
  const [sort, setSort] = useState('createdAt:desc');
  const [page, setPage] = useState(0);
  const [presets,setPresets]=useState(()=>user?readPresets(localStorage,user.id):[]);
  const [presetName,setPresetName]=useState('');
  const [selectedPreset,setSelectedPreset]=useState('');
  const removePreset=()=>{try{setPresets(deletePreset(localStorage,user.id,selectedPreset));setSelectedPreset('');}catch{toast.error('Unable to remove saved search.');}};
  const applyPreset=()=>{const f=presets.find(p=>p.name===selectedPreset)?.filters;if(!f)return;setQ(f.q||'');setType(f.type||'');setCategory(f.category||'');setStatus(f.status||'');setLocationFilter(f.locationFilter||'');setDateFrom(f.dateFrom||'');setDateTo(f.dateTo||'');setSort(f.sort||'createdAt:desc');setPage(0);};
  const saveCurrent=()=>{try{setPresets(savePreset(localStorage,user.id,presetName,{q,type,category,status,locationFilter,dateFrom,dateTo,sort}));setPresetName('');}catch(e){toast.error(e.message);}};
  const [totalPages, setTotalPages] = useState(1);
  const [totalElements, setTotalElements] = useState(0);

  // Modals
  const [selectedItem, setSelectedItem] = useState(null);
  const [editingItem, setEditingItem] = useState(null);
  const [deletingItem, setDeletingItem] = useState(null);
  const [deleteLoading, setDeleteLoading] = useState(false);

  useEffect(() => {
    api.getCategories().then(setCategories).catch(() => {});
  }, []);

  const requestVersion = useRef(0);
  const fetchItems = useCallback(async () => {
    const version = ++requestVersion.current;
    setLoading(true);
    setLoadError('');
    if(dateFrom&&dateTo&&dateFrom>dateTo){setLoadError('Start date must not be after end date.');setLoading(false);return;}
    try {
      if (myOnly) {
        let list = await api.getMyItems();
        list = filterPersonalReports(list, {q,type,category,status});
        if (version !== requestVersion.current) return;
        setItems(list);
        setTotalElements(list.length);
        setTotalPages(1);
      } else {
        const [sortBy, sortDir] = sort.split(':');
        const res = await api.getItems({
          q: q.trim() || undefined,
          type: type || undefined,
          category: category || undefined,
          status: status || undefined,
          location: locationFilter.trim() || undefined,
          dateFrom: dateFrom || undefined,
          dateTo: dateTo || undefined,
          page,
          size: 9,
          sortBy,
          sortDir,
        });
        if (version !== requestVersion.current) return;
        setItems(res.content || []);
        const lastPage=Math.max(0,(res.totalPages||1)-1);
        if(page>lastPage){setPage(lastPage);return;}
        setTotalPages(lastPage+1);
        setTotalElements(res.totalElements || 0);
      }
    } catch (err) {
      if (version === requestVersion.current) setLoadError(err.message || 'Could not load reports.');
    } finally {
      if (version === requestVersion.current) setLoading(false);
    }
  }, [myOnly, q, type, category, status, locationFilter, dateFrom, dateTo, sort, page]);

  useEffect(() => {
    const timer = setTimeout(fetchItems, q ? 260 : 0);
    return () => {clearTimeout(timer);requestVersion.current++;};
  }, [fetchItems]);

  // Open specific item via query param ?open=<id>
  useEffect(() => {
    const openId = searchParams.get('open');
    if (openId) {
      api
        .getItem(openId)
        .then((item) => setSelectedItem(item))
        .catch(err => toast.error(err.message || 'Could not open report.'))
        .finally(() => {
          setSearchParams(previous=>{const next=new URLSearchParams(previous);next.delete('open');return next;},{replace:true});
        });
    }
  }, [searchParams, setSearchParams]);

  const resetFilters = () => {
    setQ('');
    setType('');
    setCategory('');
    setStatus('');
    setLocationFilter('');
    setDateFrom('');
    setDateTo('');
    setSort('createdAt:desc');
    setPage(0);
  };

  const handleConfirmDelete = async () => {
    if (!deletingItem) return;
    setDeleteLoading(true);
    try {
      await api.deleteItem(deletingItem.id);
      toast.success('Report deleted.');
      setDeletingItem(null);
      setSelectedItem(null);
      fetchItems();
    } catch (err) {
      toast.error(err.message);
    } finally {
      setDeleteLoading(false);
    }
  };

  const canManage = (item) =>
    user && (user.role === 'ADMIN' || item.reporterId === user.id || item.reporterEmail?.toLowerCase() === user.email?.toLowerCase());

  const copyText = async (event, text, successMessage, errorMessage) => {
    event.stopPropagation();
    try {
      if (!navigator.clipboard?.writeText) {
        throw new Error('Clipboard unavailable');
      }
      await navigator.clipboard.writeText(text);
      toast.success(successMessage);
    } catch {
      toast.error(errorMessage);
    }
  };

  const handleCopyReportId = (event, id) => {
    const reportId = formatReportId(id);
    return copyText(event, reportId, `Copied report ID ${reportId}.`, 'Unable to copy report ID.');
  };

  const handleCopyLocation = (event, location) => {
    if (!location) {
      event.stopPropagation();
      return;
    }
    return copyText(event, location, 'Item location copied.', 'Unable to copy item location.');
  };

  const handleCopyTitle = (event, title) => {
    if (typeof title !== 'string' || !title.trim()) {
      event.stopPropagation();
      return;
    }
    return copyText(event, title, 'Item title copied.', 'Unable to copy item title.');
  };

  return (
    <div className="dashboard-stack">
      <div className="panel filters-panel">
        <div className="search-input-wrap">
          <Search size={17} className="search-icon" />
          <input
            type="text"
            placeholder="Search by item title, description, or location..."
            value={q}
            onChange={(e) => {
              setQ(e.target.value);
              setPage(0);
            }}
          />
        </div>

        <div className="filter-controls">
          <div className="segmented-tabs">
            {[
              ['', 'All'],
              ['LOST', 'Lost'],
              ['FOUND', 'Found'],
            ].map(([val, label]) => (
              <button
                key={val}
                type="button"
                className={type === val ? 'is-active' : ''}
                onClick={() => {
                  setType(val);
                  setPage(0);
                }}
              >
                {label}
              </button>
            ))}
          </div>

          <select
            value={category}
            onChange={(e) => {
              setCategory(e.target.value);
              setPage(0);
            }}
            aria-label="Filter by category"
          >
            <option value="">All Categories</option>
            {categories.map((c) => (
              <option key={c} value={c}>
                {c}
              </option>
            ))}
          </select>

          <select
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(0);
            }}
            aria-label="Filter by status"
          >
            <option value="">All Statuses</option>
            <option value="OPEN">Open</option>
            <option value="VERIFIED">Verified</option>
            <option value="CLAIM_PENDING">Claim Pending</option>
            <option value="CLAIMED">Claimed</option>
            <option value="READY_FOR_HANDOVER">Ready for Handover</option>
            <option value="HANDED_OVER">Handed Over</option>
            <option value="CLOSED">Closed</option>
          </select>

          {!myOnly && (
            <>
              <input
                type="text"
                placeholder="Location..."
                value={locationFilter}
                onChange={(e) => {
                  setLocationFilter(e.target.value);
                  setPage(0);
                }}
                style={{ width: 150 }}
                aria-label="Filter by location"
              />
              <input
                type="date"
                value={dateFrom}
                onChange={(e) => {
                  setDateFrom(e.target.value);
                  setPage(0);
                }}
                aria-label="Filter from date"
              />
              <input type="date" aria-label="Filter to date" value={dateTo} onChange={e=>{setDateTo(e.target.value);setPage(0);}}/>
            </>
          )}

          {!myOnly && (
            <select
              value={sort}
              onChange={(e) => {
                setSort(e.target.value);
                setPage(0);
              }}
              aria-label="Sort reports"
            >
              <option value="createdAt:desc">Newest first</option>
              <option value="createdAt:asc">Oldest first</option>
              <option value="eventDate:desc">Latest event date</option>
              <option value="title:asc">Title A–Z</option>
            </select>
          )}

          <div className="view-toggle">
            <button
              type="button"
              className={viewMode === 'grid' ? 'is-active' : ''}
              onClick={() => setViewMode('grid')}
              aria-label="Grid view" aria-pressed={viewMode==='grid'}
            >
              <LayoutGrid size={16} />
            </button>
            <button
              type="button"
              className={viewMode === 'table' ? 'is-active' : ''}
              onClick={() => setViewMode('table')}
              aria-label="Table view" aria-pressed={viewMode==='table'}
            >
              <ListIcon size={16} />
            </button>
          </div>
        </div>
      </div>

      {!myOnly&&user&&<div className="panel filters-panel"><div className="filter-controls"><label>Search name <input value={presetName} maxLength={60} onChange={e=>setPresetName(e.target.value)} placeholder="e.g. Lost keys"/></label><button type="button" className="btn btn-secondary btn-sm" disabled={!presetName.trim()} onClick={saveCurrent}>Save search</button>{presets.length>0&&<><select aria-label="Saved search" value={selectedPreset} onChange={e=>setSelectedPreset(e.target.value)}><option value="">Choose saved search</option>{presets.map(p=><option key={p.name}>{p.name}</option>)}</select><button type="button" className="btn btn-secondary btn-sm" disabled={!selectedPreset} onClick={applyPreset}>Apply search</button><button type="button" className="btn btn-secondary btn-sm" disabled={!selectedPreset} onClick={removePreset}>Remove search</button></>}</div></div>}
      <div className="results-bar">
        <button type="button" className="btn btn-secondary btn-sm" disabled={loading||!!loadError||!items.length} onClick={()=>downloadCsv('findit-reports.csv',['ID','Title','Type','Category','Location','Event date','Status'],items.map(i=>[i.id,i.title,i.type,i.category,i.location,i.eventDate,i.status]))}>Export current results</button>
        {!loading && !loadError && (
          <span aria-live="polite">
            {formatSearchResultCount(totalElements)}
            {!myOnly && totalElements > items.length && (
              <span className="muted-xs"> ({items.length} on this page)</span>
            )}
          </span>
        )}
        {hasFilters({q,type,category,status,locationFilter,dateFrom,dateTo}) && (
          <button type="button" className="btn-link-muted" onClick={resetFilters}>
            Clear filters
          </button>
        )}
      </div>

      {loading ? (
        <div className="cards-grid">
          {[1, 2, 3, 4, 5, 6].map((n) => (
            <div key={n} className="item-card skeleton-card" style={{ height: 280 }} />
          ))}
        </div>
      ) : loadError ? (
        <div className="panel empty-state" role="alert"><h3>Unable to load reports</h3><p>{loadError}</p><button type="button" className="btn btn-primary" onClick={fetchItems}>Try again</button></div>
      ) : items.length === 0 ? (
        <div className="panel empty-state">
          <h3>No matching reports</h3>
          <p>Try adjusting your search query or clearing your active filters.</p>
          {hasFilters({q,type,category,status,locationFilter,dateFrom,dateTo}) && (
            <button type="button" className="btn btn-secondary btn-sm" onClick={resetFilters}>
              Reset Filters
            </button>
          )}
        </div>
      ) : viewMode === 'grid' ? (
        <div className="cards-grid">
          {items.map((item) => {
            const img = resolveImageUrl(item.imageUrl);
            const itemAge = formatItemAge(item.createdAt);
            const itemAgeTitle = itemAge ? `Reported on ${formatAbsoluteDate(item.createdAt)}` : undefined;
            return (
              <article key={item.id} className="item-card" role="button" tabIndex={0} aria-label={'View report '+item.title} onKeyDown={e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();setSelectedItem(item);}}} onClick={() => setSelectedItem(item)}>
                {img ? (
                  <div className="item-card-img">
                    <img src={img} alt={item.title} loading="lazy" decoding="async" />
                  </div>
                ) : (
                  <div className="item-card-img placeholder">
                    <ImageIcon size={28} />
                  </div>
                )}
                <div className="item-card-body">
                  <div className="item-card-top">
                    <div className="badge-row">
                      <TypeBadge type={item.type} />
                      <StatusBadge status={item.status} />
                      {item.flagged && (
                        <span className="badge badge-flagged">
                          <Flag size={11} />
                        </span>
                      )}
                    </div>
                    <div className="row-actions" style={{ alignItems: 'center', flexShrink: 0 }}>
                      <span className="item-code">#{formatReportId(item.id)}</span>
                      <button
                        type="button"
                        className="icon-btn"
                        title={`Copy report ID ${formatReportId(item.id)}`}
                        aria-label={`Copy report ID ${formatReportId(item.id)}`}
                        onClick={(e) => handleCopyReportId(e, item.id)}
                        onKeyDown={(e) => e.stopPropagation()}
                      >
                        <Copy size={15} />
                      </button>
                    </div>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 8 }}>
                    <h3>{item.title}</h3>
                    {typeof item.title === 'string' && item.title.trim() && (
                      <button
                        type="button"
                        className="icon-btn"
                        style={{ width: 24, height: 24, borderRadius: 6, flexShrink: 0, marginTop: 2 }}
                        title="Copy item title"
                        aria-label="Copy item title"
                        onClick={(e) => handleCopyTitle(e, item.title)}
                        onKeyDown={(e) => e.stopPropagation()}
                      >
                        <Copy size={12} />
                      </button>
                    )}
                  </div>
                  <p>{item.description}</p>
                  <div className="item-card-meta">
                    <span>
                      <MapPin size={13} /> {item.location}
                      {item.location && (
                        <button
                          type="button"
                          className="icon-btn"
                          style={{ width: 22, height: 22, borderRadius: 6 }}
                          title="Copy item location"
                          aria-label="Copy item location"
                          onClick={(e) => handleCopyLocation(e, item.location)}
                          onKeyDown={(e) => e.stopPropagation()}
                        >
                          <Copy size={12} />
                        </button>
                      )}
                    </span>
                    <span title={item.eventDate || undefined}>
                      <Calendar size={13} /> {formatRelativeDate(item.eventDate)}
                    </span>
                    <span>{formatClaimCount(item.claimCount)}</span>
                    {itemAge && (
                      <span title={itemAgeTitle}>Reported {itemAge}</span>
                    )}
                  </div>
                  <div className="item-card-foot">
                    <span className="category-chip">{item.category}</span>
                    {item.pendingClaimCount > 0 && canManage(item) ? (
                      <span className="claim-pill">{item.pendingClaimCount} pending claim{item.pendingClaimCount > 1 ? 's' : ''}</span>
                    ) : (
                      <span className="card-cta">
                        {item.type === 'FOUND' && item.status === 'OPEN' && !canManage(item)
                          ? 'Claim item →'
                          : 'View details →'}
                      </span>
                    )}
                  </div>
                </div>
              </article>
            );
          })}
        </div>
      ) : (
        <div className="panel">
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Report</th>
                  <th>Type</th>
                  <th>Category</th>
                  <th>Location</th>
                  <th>Date</th>
                  <th>Status</th>
                  <th>Claims</th>
                  <th style={{ textAlign: 'right' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {items.map((item) => {
                  const itemAge = formatItemAge(item.createdAt);
                  const itemAgeTitle = itemAge ? `Reported on ${formatAbsoluteDate(item.createdAt)}` : undefined;
                  return (
                  <tr key={item.id} className="row-clickable" tabIndex={0} onKeyDown={e=>{if(e.target===e.currentTarget&&e.key==='Enter')setSelectedItem(item);}} onClick={() => setSelectedItem(item)}>
                    <td>
                      <div className="table-title" style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                        <span>{item.title}</span>
                        {typeof item.title === 'string' && item.title.trim() && (
                          <button
                            type="button"
                            className="icon-btn"
                            style={{ width: 24, height: 24, borderRadius: 6, flexShrink: 0 }}
                            title="Copy item title"
                            aria-label="Copy item title"
                            onClick={(e) => handleCopyTitle(e, item.title)}
                            onKeyDown={(e) => e.stopPropagation()}
                          >
                            <Copy size={12} />
                          </button>
                        )}
                      </div>
                      <div className="muted-xs">
                        #{formatReportId(item.id)} · {item.reporterName}
                        {itemAge && (
                          <> · <span title={itemAgeTitle}>Reported {itemAge}</span></>
                        )}
                      </div>
                    </td>
                    <td>
                      <TypeBadge type={item.type} />
                    </td>
                    <td>{item.category}</td>
                    <td>
                      <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                        <span>{item.location}</span>
                        {item.location && (
                          <button
                            type="button"
                            className="icon-btn"
                            style={{ width: 24, height: 24, borderRadius: 6, flexShrink: 0 }}
                            title="Copy item location"
                            aria-label="Copy item location"
                            onClick={(e) => handleCopyLocation(e, item.location)}
                            onKeyDown={(e) => e.stopPropagation()}
                          >
                            <Copy size={12} />
                          </button>
                        )}
                      </span>
                    </td>
                    <td className="muted-xs" title={item.eventDate || undefined}>{formatRelativeDate(item.eventDate)}</td>
                    <td>
                      <StatusBadge status={item.status} />
                    </td>
                    <td>
                      <div>{formatClaimCount(item.claimCount)}</div>
                      {item.pendingClaimCount > 0 && canManage(item) && (
                        <div className="claim-pill">{item.pendingClaimCount} pending claim{item.pendingClaimCount > 1 ? 's' : ''}</div>
                      )}
                    </td>
                    <td style={{ textAlign: 'right' }} onClick={(e) => e.stopPropagation()}>
                      <div className="row-actions">
                        <button
                          type="button"
                          className="icon-btn"
                          title={`Copy report ID ${formatReportId(item.id)}`}
                          aria-label={`Copy report ID ${formatReportId(item.id)}`}
                          onClick={(e) => handleCopyReportId(e, item.id)}
                        >
                          <Copy size={15} />
                        </button>
                        {canManage(item) && (
                          <>
                            <button
                              type="button"
                              className="icon-btn"
                              title="Edit report"
                              onClick={() => setEditingItem(item)}
                            >
                              <Pencil size={15} />
                            </button>
                            <button
                              type="button"
                              className="icon-btn icon-btn-danger"
                              title="Delete report"
                              onClick={() => setDeletingItem(item)}
                            >
                              <Trash2 size={15} />
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {!myOnly && totalPages > 1 && (
        <div className="pagination">
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            disabled={page === 0}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
          >
            <ChevronLeft size={16} /> Previous
          </button>
          <span className="pagination-info">
            Page <strong>{page + 1}</strong> of <strong>{totalPages}</strong>
          </span>
          <button
            type="button"
            className="btn btn-secondary btn-sm"
            disabled={page + 1 >= totalPages}
            onClick={() => setPage((p) => p + 1)}
          >
            Next <ChevronRight size={16} />
          </button>
        </div>
      )}

      <ItemModal
        item={selectedItem}
        open={Boolean(selectedItem)}
        onClose={() => setSelectedItem(null)}
        onEdit={(item) => {
          setSelectedItem(null);
          setEditingItem(item);
        }}
        onDelete={(item) => setDeletingItem(item)}
        onUpdated={fetchItems}
      />

      {editingItem && (
        <div className="modal-overlay" onClick={() => setEditingItem(null)}>
          <div className="modal modal-lg" onClick={(e) => e.stopPropagation()}>
            <button type="button" className="modal-close" onClick={() => setEditingItem(null)}>
              <X size={20} />
            </button>
            <h2 className="modal-heading">Edit Report</h2>
            <ReportForm
              initialItem={editingItem}
              onSaved={() => {
                setEditingItem(null);
                fetchItems();
              }}
              onCancel={() => setEditingItem(null)}
            />
          </div>
        </div>
      )}

      <ConfirmModal
        open={Boolean(deletingItem)}
        title="Delete report?"
        message={`This will permanently remove "${deletingItem?.title}" and any associated claims.`}
        confirmLabel="Delete Report"
        danger
        loading={deleteLoading}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeletingItem(null)}
      />
    </div>
  );
}
