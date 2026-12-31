export function filterPersonalReports(rows,{q='',type='',category='',status=''}={}){
 const term=q.trim().toLowerCase();
 return rows.filter(i=>(!term||[i.title,i.description,i.location].some(v=>String(v??'').toLowerCase().includes(term)))&&(!type||i.type===type)&&(!category||i.category===category)&&(!status||i.status===status));
}
export function hasFilters({q,type,category,status,locationFilter,dateFrom,dateTo}){
 return Boolean(q?.trim()||type||category||status||locationFilter?.trim()||dateFrom||dateTo);
}
export function formatSearchResultCount(count){
 const value=Number(count);
 const safe=Number.isFinite(value)&&value>0?Math.trunc(value):0;
 return `Showing ${safe} ${safe===1?'report':'reports'}`;
}
