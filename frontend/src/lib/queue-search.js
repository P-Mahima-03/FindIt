export function searchRows(rows,query,fields){
 const term=String(query??'').trim().toLowerCase();
 return (Array.isArray(rows)?rows:[]).filter(row=>!term||fields.some(field=>String(row[field]??'').toLowerCase().includes(term)));
}
export function filterUsers(rows,query,role='',enabled=''){
 return searchRows(rows,query,['fullName','email','department']).filter(u=>(!role||u.role===role)&&(!enabled||String(u.enabled)===enabled));
}
