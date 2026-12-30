import React,{useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {api} from '../api';
import {useAuth} from '../context/AuthContext';
import {readSaved,removeSaved} from '../lib/saved-reports.js';
import {TypeBadge,StatusBadge} from '../components/StatusBadge';
export default function SavedReportsPage(){
 const {user}=useAuth();
 const [ids,setIds]=useState(()=>readSaved(localStorage,user.id));
 const [rows,setRows]=useState([]);
 useEffect(()=>{const sync=()=>setIds(readSaved(localStorage,user.id));window.addEventListener('storage',sync);return()=>window.removeEventListener('storage',sync);},[user.id]);
 const [loading,setLoading]=useState(true);
 const [error,setError]=useState('');
 const [revision,setRevision]=useState(0);
 const [query,setQuery]=useState('');
 const visible=rows.filter(({id,item})=>[id,item?.title,item?.location].some(v=>String(v??'').toLowerCase().includes(query.trim().toLowerCase())));
 useEffect(()=>{
   let active=true;setLoading(true);setError('');
   Promise.allSettled(ids.map(id=>api.getItem(id))).then(results=>{
     if(!active)return;
     setRows(results.map((result,index)=>({id:ids[index],item:result.status==='fulfilled'?result.value:null,message:result.status==='rejected'?result.reason?.message:'Unavailable'})));
   }).catch(()=>{if(active)setError('Could not load saved reports.');}).finally(()=>{if(active)setLoading(false);});
   return()=>{active=false;};
 },[ids,revision]);
 const remove=id=>{try{setIds(removeSaved(localStorage,user.id,id));}catch{setError('Unable to remove saved report.');}};
 return <div className="dashboard-stack"><div className="panel panel-padded">
   <div className="panel-head"><div><h3>Saved reports</h3><p className="muted-xs">Shortlist up to 100 reports on this browser.</p></div><button className="btn btn-secondary btn-sm" onClick={()=>setRevision(n=>n+1)} disabled={loading}>Refresh</button></div>
   <input type="search" aria-label="Search saved reports" placeholder="Search saved reports" value={query} onChange={e=>setQuery(e.target.value)}/>
   {error&&<p role="alert">{error}</p>}
   {loading?<p role="status">Loading saved reports…</p>:!ids.length?<div className="empty-state"><h3>No saved reports</h3><p>Save a report from its detail window.</p><Link to="/items" className="btn btn-primary">Browse reports</Link></div>:!visible.length?<div className="empty-state"><h3>No saved reports match your search</h3><button className="btn btn-secondary" onClick={()=>setQuery('')}>Clear search</button></div>:<div className="saved-report-list">{visible.map(({id,item,message})=><article key={id} className="saved-report-row"><div><h3>{item?.title||'Unavailable report #'+id}</h3>{item?<><div className="badge-row"><TypeBadge type={item.type}/><StatusBadge status={item.status}/></div><p className="muted-xs">{item.location} · {item.eventDate}</p></>:<p className="muted-xs">{message||'Report no longer available.'}</p>}</div><div className="row-actions">{item&&<Link className="btn btn-primary btn-sm" to={'/items?open='+id}>View report</Link>}<button type="button" className="btn btn-secondary btn-sm" onClick={()=>remove(id)}>Remove</button></div></article>)}</div>}
 </div></div>;
}
