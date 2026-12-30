import React,{useState,useEffect} from 'react';
import {Link} from 'react-router-dom';
import {api} from '../api';
import {downloadCsv} from '../lib/csv-export.js';
import {recoveryEvents,filterEvents} from '../lib/recovery-timeline.js';
import {StatusBadge} from '../components/StatusBadge';
export default function RecoveryPage(){
 const [events,setEvents]=useState([]),[kind,setKind]=useState(''),[query,setQuery]=useState('');
 const [loading,setLoading]=useState(true),[error,setError]=useState(''),[revision,setRevision]=useState(0);
 useEffect(()=>{let live=true;setLoading(true);setError('');Promise.allSettled([api.getMyItems(),api.getMyClaims()]).then(([items,claims])=>{if(!live)return;setEvents(recoveryEvents(items.status==='fulfilled'?items.value||[]:[],claims.status==='fulfilled'?claims.value||[]:[]));if(items.status==='rejected'||claims.status==='rejected')setError('Some recovery records could not be loaded.');}).finally(()=>{if(live)setLoading(false);});return()=>{live=false;};},[revision]);
 const rows=filterEvents(events,kind,query);
 return <section className="panel panel-padded"><div className="panel-head"><div><h3>My recovery timeline</h3><p className="muted-xs">A summary derived from the dates and current status of your own reports and claims, not a full audit log.</p></div><button type="button" className="btn btn-secondary btn-sm" onClick={()=>setRevision(n=>n+1)}>Refresh</button></div>
 <div className="filter-controls"><button type="button" className="btn btn-secondary btn-sm" disabled={loading||!rows.length} onClick={()=>downloadCsv('recovery-timeline.csv',['Event','Title','Date','Current status','Item ID'],rows.map(r=>[r.kind,r.title,r.date,r.status,r.itemId]))}>Export events</button><select aria-label="Event type" value={kind} onChange={e=>setKind(e.target.value)}><option value="">All events</option>{['Report','Update','Claim','Review','Handover'].map(k=><option key={k}>{k}</option>)}</select><input aria-label="Search timeline" type="search" value={query} onChange={e=>setQuery(e.target.value)} placeholder="Search item title"/></div>
 {error&&<p role="alert">{error}</p>}{loading?<p role="status">Loading recovery events…</p>:!rows.length?<div className="empty-state"><h3>No matching activity</h3><Link to="/items">Browse reports</Link></div>:<div className="saved-report-list">{rows.map(r=><article className="saved-report-row" key={r.id}><div><small>{r.kind} · {new Date(r.date).toLocaleString()}</small><h3>{r.title}</h3><StatusBadge status={r.status}/><small> Current status</small></div><Link className="btn btn-secondary btn-sm" to={'/items?open='+r.itemId}>View report</Link></article>)}</div>}
 </section>;
}
