export function filterClaims(rows,{query='',status=''}={}){
 const term=query.trim().toLowerCase();
 return (Array.isArray(rows)?rows:[]).filter(c=>(!status||c.status===status)&&(!term||[c.id,c.itemId,c.itemTitle,c.itemLocation,c.claimantName,c.itemReporterName].some(v=>String(v??'').toLowerCase().includes(term))));
}
export function claimCounts(rows){
 return (Array.isArray(rows)?rows:[]).reduce((m,c)=>(m[c.status]=(m[c.status]||0)+1,m),Object.create(null));
}
export function formatClaimCount(count){
 const value=Number(count);
 const safe=Number.isFinite(value)&&value>0?Math.trunc(value):0;
 return `${safe} ${safe===1?'Claim':'Claims'}`;
}
