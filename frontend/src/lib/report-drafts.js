const key=userId=>'findit_report_draft:'+String(userId);
const maxLengths={title:160,location:200,description:1500,category:80,eventDate:10};
export function sanitizeDraft(value){
 if(!value||typeof value!=='object')return null;
 const draft={type:value.type==='FOUND'?'FOUND':'LOST'};
 for(const [field,max] of Object.entries(maxLengths)) draft[field]=typeof value[field]==='string'?value[field].slice(0,max):'';
 return draft;
}
export function loadDraft(storage,userId){
 try{return sanitizeDraft(JSON.parse(storage.getItem(key(userId))||'null'));}catch{return null;}
}
export function storeDraft(storage,userId,form){
 const draft=sanitizeDraft(form);if(!draft)throw new Error('Invalid draft');
 storage.setItem(key(userId),JSON.stringify(draft));return draft;
}
export function clearDraft(storage,userId){storage.removeItem(key(userId));}
