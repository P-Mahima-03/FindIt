export function normalizeOrigin(value) {
  const origin=String(value||'http://localhost:8080').trim().replace(/\/+$/,'');
  return origin || 'http://localhost:8080';
}
export function imageUrl(origin,value){
  if(typeof value!=='string'||!value.trim())return null;
  const url=value.trim();
  if(/^https?:\/\//i.test(url))return url;
  if(!url.startsWith('/')||url.startsWith('//'))return null;
  return normalizeOrigin(origin)+url;
}
