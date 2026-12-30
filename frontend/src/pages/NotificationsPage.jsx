import React,{useEffect,useState} from 'react';
import {api} from '../api';
import {filterNotifications} from '../lib/notification-filter.js';
export default function NotificationsPage(){
 const [rows,setRows]=useState([]),[loading,setLoading]=useState(true),[error,setError]=useState('');
 const [query,setQuery]=useState(''),[unread,setUnread]=useState(false),[busy,setBusy]=useState(false);
 const refresh=async()=>{setLoading(true);setError('');try{setRows(await api.getNotifications()||[]);}catch(e){setError(e.message);}finally{setLoading(false);}};
 useEffect(()=>{refresh();},[]);
 const mark=async(id)=>{if(busy)return;setBusy(true);setError('');try{if(id==null){await api.markAllNotificationsRead();setRows(list=>list.map(n=>({...n,read:true})));}else{await api.markNotificationRead(id);setRows(list=>list.map(n=>n.id===id?{...n,read:true}:n));}window.dispatchEvent(new Event('findit-notifications-updated'));}catch(e){setError(e.message);}finally{setBusy(false);}};
 const visible=filterNotifications(rows,{unread,query});
 return <section className="panel panel-padded"><div className="panel-head"><div><h3>Notifications</h3><p className="muted-xs">{rows.filter(n=>!n.read).length} unread · {rows.length} total</p></div><button className="btn btn-secondary btn-sm" disabled={loading||busy} onClick={refresh}>Refresh</button><button className="btn btn-primary btn-sm" disabled={loading||busy||rows.every(n=>n.read)} onClick={()=>mark(null)}>Mark all read</button></div><div className="filter-controls"><input aria-label="Search notifications" type="search" placeholder="Search notifications" value={query} onChange={e=>setQuery(e.target.value)}/><label><input type="checkbox" checked={unread} onChange={e=>setUnread(e.target.checked)}/> Unread only</label></div>{error&&<p role="alert">{error}</p>}{loading?<p role="status">Loading notifications…</p>:visible.length?<div className="saved-report-list">{visible.map(n=><article key={n.id} className="saved-report-row"><div><h3>{n.title}</h3><p>{n.message}</p><small className="muted-xs">{new Date(n.createdAt).toLocaleString()} · {n.read?'Read':'Unread'}</small></div>{!n.read&&<button className="btn btn-secondary btn-sm" disabled={busy} onClick={()=>mark(n.id)}>Mark read</button>}</article>)}</div>:<div className="empty-state"><h3>No matching notifications</h3></div>}</section>;
}
