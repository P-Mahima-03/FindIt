export function filterNotifications(rows,{unread=false,query=''}={}){
 const term=String(query).trim().toLowerCase();
 return (Array.isArray(rows)?rows:[]).filter(n=>(!unread||!n.read)&&(!term||[n.title,n.message].some(v=>String(v??'').toLowerCase().includes(term))));
}
