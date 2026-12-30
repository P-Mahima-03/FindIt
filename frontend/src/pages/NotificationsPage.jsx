import React,{useEffect,useState} from 'react';
import {api} from '../api';
import {Link} from 'react-router-dom';
import {useAuth} from '../context/AuthContext';
import {notificationTarget} from '../lib/notification-target.js';
import {filterNotifications} from '../lib/notification-filter.js';
export default function NotificationsPage(){
 const {user}=useAuth();
 const [rows,setRows]=useState([]),[loading,setLoading]=useState(true),[error,setError]=useState('');
 const [page,setPage]=useState(0),[total,setTotal]=useState(0),[pages,setPages]=useState(1),[unreadTotal,setUnreadTotal]=useState(0);
 const [query,setQuery]=useState(''),[unread,setUnread]=useState(false),[busy,setBusy]=useState(false);
 const refresh=async()=>{setLoading(true);setError('');try{const [history,count]=await Promise.all([api.getNotificationHistory(page,25),api.getUnreadNotificationsCount()]);setRows(history.content||[]);setTotal(history.totalElements||0);setPages(Math.max(1,history.totalPages||1));setUnreadTotal(count.count||0);}catch(e){setError(e.message);}finally{setLoading(false);}};
 useEffect(()=>{refresh();},[page]);
 const mark=async(id)=>{if(busy)return;setBusy(true);setError('');try{if(id==null){await api.markAllNotificationsRead();setRows(list=>list.map(n=>({...n,read:true})));}else{await api.markNotificationRead(id);setRows(list=>list.map(n=>n.id===id?{...n,read:true}:n));}await refresh();window.dispatchEvent(new Event('findit-notifications-updated'));}catch(e){setError(e.message);}finally{setBusy(false);}};
 const visible=filterNotifications(rows,{unread,query});
 return <section className="panel panel-padded"><div className="panel-head"><div><h3>Notifications</h3><p className="muted-xs">{unreadTotal} unread · {total} total</p></div><button className="btn btn-secondary btn-sm" disabled={loading||busy} onClick={refresh}>Refresh</button><button className="btn btn-primary btn-sm" disabled={loading||busy||unreadTotal===0} onClick={()=>mark(null)}>Mark all read</button></div><div className="filter-controls"><input aria-label="Search notifications" type="search" placeholder="Search this page" value={query} onChange={e=>setQuery(e.target.value)}/><label><input type="checkbox" checked={unread} onChange={e=>setUnread(e.target.checked)}/> Unread only</label></div>{error&&<p role="alert">{error}</p>}{loading?<p role="status">Loading notifications…</p>:visible.length?<div className="saved-report-list">{visible.map(n=><article key={n.id} className="saved-report-row"><div><h3>{n.title}</h3><p>{n.message}</p><small className="muted-xs">{new Date(n.createdAt).toLocaleString()} · {n.read?'Read':'Unread'}</small></div>{notificationTarget(n,user?.role)&&<Link className="btn btn-secondary btn-sm" to={notificationTarget(n,user?.role)}>{n.entityType==='ITEM'?'Open report':'Open claims area'}</Link>}{!n.read&&<button className="btn btn-secondary btn-sm" disabled={busy} onClick={()=>mark(n.id)}>Mark read</button>}</article>)}</div>:<div className="empty-state"><h3>No matching notifications</h3></div>}<div className="results-bar"><button className="btn btn-secondary btn-sm" disabled={page===0||loading||busy} onClick={()=>setPage(n=>n-1)}>Previous</button><span>Page {page+1} of {pages}</span><button className="btn btn-secondary btn-sm" disabled={page+1>=pages||loading||busy} onClick={()=>setPage(n=>n+1)}>Next</button></div></section>;
}
