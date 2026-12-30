import React,{useEffect,useState} from 'react';
import {Link} from 'react-router-dom';
import {api} from '../api';
import {rankMatches} from '../lib/match-reports.js';
import {TypeBadge,StatusBadge} from '../components/StatusBadge';
export default function MatchesPage(){
 const [mine,setMine]=useState([]);const [selected,setSelected]=useState('');
 const [matches,setMatches]=useState([]);const [loadingMine,setLoadingMine]=useState(true);const [loadingMatches,setLoadingMatches]=useState(false);
 const [mineError,setMineError]=useState('');const [matchError,setMatchError]=useState('');
 const loading=loadingMine||loadingMatches;const error=mineError||matchError;const [revision,setRevision]=useState(0);
 useEffect(()=>{let live=true;setLoadingMine(true);setMineError('');
 api.getMyItems().then(rows=>{if(!live)return;const list=(rows||[]).filter(i=>['OPEN','VERIFIED','CLAIM_PENDING'].includes(i.status));setMine(list);setSelected(old=>list.some(i=>String(i.id)===old)?old:String(list[0]?.id||''));}).catch(e=>{if(live)setMineError(e.message);}).finally(()=>{if(live)setLoadingMine(false);});return()=>{live=false;};},[revision]);
 useEffect(()=>{let live=true;const source=mine.find(i=>String(i.id)===selected);setMatches([]);setMatchError('');if(!source){setLoadingMatches(false);return;}
 setLoadingMatches(true);
 api.getItems({type:source.type==='LOST'?'FOUND':'LOST',category:source.category,size:100,page:0}).then(result=>{if(live)setMatches(rankMatches(source,result.content||[]));}).catch(e=>{if(live)setMatchError(e.message);}).finally(()=>{if(live)setLoadingMatches(false);});return()=>{live=false;};},[mine,selected]);
 return <div className="dashboard-stack"><section className="panel panel-padded"><div className="panel-head"><div><h3>Potential matches</h3><p className="muted-xs">Compare your active reports with recent opposite-type reports in the same category. Suggestions are not proof of ownership.</p></div><button type="button" className="btn btn-secondary btn-sm" disabled={loading} onClick={()=>setRevision(v=>v+1)}>Refresh</button></div>
 <label className="field"><span>Your report</span><select value={selected} onChange={e=>setSelected(e.target.value)} disabled={!mine.length}><option value="">Select a report</option>{mine.map(i=><option key={i.id} value={i.id}>{i.title} ({i.type})</option>)}</select></label>
 {loading?<p role="status">Searching for matches…</p>:error?<p role="alert">{error}</p>:!mine.length?<div className="empty-state"><h3>No active reports</h3><Link to="/report">Post a report</Link></div>:!matches.length?<div className="empty-state"><h3>No likely matches found</h3><p>Check again when more reports are available.</p></div>:<div className="saved-report-list">{matches.map(({item,score,reasons})=><article className="saved-report-row" key={item.id}><div><h3>{item.title}</h3><div className="badge-row"><TypeBadge type={item.type}/><StatusBadge status={item.status}/></div><p className="muted-xs">{item.location} · {item.eventDate}</p><p>{reasons.join(' · ')}</p></div><div><strong>{score} match points</strong><p><Link className="btn btn-primary btn-sm" to={'/items?open='+item.id}>Review report</Link></p></div></article>)}</div>}
 </section></div>;
}
