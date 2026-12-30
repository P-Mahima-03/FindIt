const key=userId=>'findit_search_presets:'+String(userId);
const fields=['q','type','category','status','locationFilter','dateFrom','dateTo','sort'];
export function sanitizePreset(value){
 const filters={};for(const field of fields)filters[field]=String(value?.[field]??'').slice(0,200);
 return filters;
}
export function readPresets(storage,userId){try{const data=JSON.parse(storage.getItem(key(userId))||'[]');return Array.isArray(data)?data.filter(p=>typeof p.name==='string'&&p.name.trim()&&p.filters).slice(0,15):[];}catch{return [];}}
export function savePreset(storage,userId,name,filters){
 const label=name.trim().slice(0,60);if(!label)throw new Error('Enter a search name');
 const next=[{name:label,filters:sanitizePreset(filters)},...readPresets(storage,userId).filter(p=>p.name.toLowerCase()!==label.toLowerCase())].slice(0,15);
 storage.setItem(key(userId),JSON.stringify(next));return next;
}
export function deletePreset(storage,userId,name){const next=readPresets(storage,userId).filter(p=>p.name!==name);storage.setItem(key(userId),JSON.stringify(next));return next;}
