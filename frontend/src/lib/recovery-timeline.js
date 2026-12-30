export function recoveryEvents(items=[],claims=[]){
 const events=[];
 const push=(entry)=>{if(Number.isFinite(Date.parse(entry.date)))events.push(entry);};
 for(const i of items){
  push({id:'report-'+i.id,kind:'Report',title:i.title,date:i.createdAt||i.eventDate,status:i.status,itemId:i.id});
  if(i.updatedAt&&i.updatedAt!==i.createdAt)push({id:'report-update-'+i.id,kind:'Update',title:i.title,date:i.updatedAt,status:i.status,itemId:i.id});
 }
 for(const c of claims){
  push({id:'claim-'+c.id,kind:'Claim',title:c.itemTitle,date:c.createdAt,status:c.status,itemId:c.itemId});
  if(c.reviewedAt)push({id:'review-'+c.id,kind:'Review',title:c.itemTitle,date:c.reviewedAt,status:c.status,itemId:c.itemId});
  if(c.handoverAt)push({id:'handover-'+c.id,kind:'Handover',title:c.itemTitle,date:c.handoverAt,status:c.status,itemId:c.itemId});
 }
 return events.sort((a,b)=>Date.parse(b.date)-Date.parse(a.date)||a.id.localeCompare(b.id));
}
export function filterEvents(rows,kind,query=''){
 const term=query.trim().toLowerCase();
 return rows.filter(r=>(!kind||r.kind===kind)&&(!term||String(r.title??'').toLowerCase().includes(term)));
}
