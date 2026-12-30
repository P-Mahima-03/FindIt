export function buildQuery(params={}){
  const query=new URLSearchParams();
  for(const [key,value] of Object.entries(params)){
    if(value===undefined||value===null||value==='')continue;
    query.set(key,String(value));
  }
  return query.size?'?'+query.toString():'';
}
