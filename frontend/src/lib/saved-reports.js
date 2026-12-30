const key=userId=>'findit_saved_reports:'+String(userId);
export function normalizeIds(values){
 if(!Array.isArray(values))return[];
 return [...new Set(values.map(Number).filter(n=>Number.isSafeInteger(n)&&n>0))].slice(0,100);
}
export function readSaved(storage,userId){
 try{return normalizeIds(JSON.parse(storage.getItem(key(userId))||'[]'));}catch{return [];}
}
export function toggleSaved(storage,userId,id){
 if(!Number.isSafeInteger(Number(id))||Number(id)<=0)throw new Error('Invalid report ID');
 const current=readSaved(storage,userId),number=Number(id);
 const next=current.includes(number)?current.filter(n=>n!==number):[number,...current].slice(0,100);
 storage.setItem(key(userId),JSON.stringify(next));
 return next;
}

export function removeSaved(storage,userId,id){
 const next=readSaved(storage,userId).filter(n=>n!==Number(id));
 storage.setItem(key(userId),JSON.stringify(next));return next;
}
