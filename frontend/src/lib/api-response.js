export async function decodeResponse(response){
 if(response.status===204)return null;
 let payload=null;
 const contentType=response.headers.get('content-type')||'';
 try{
   if(contentType.includes('application/json')||contentType.includes('+json'))payload=await response.json();
   else{const t=await response.text();if(t)payload={message:t};}
 }catch{/* invalid response body */}
 if(!response.ok){const error=new Error(payload?.message||`Request failed (${response.status})`);error.status=response.status;error.fieldErrors=payload?.fieldErrors||null;throw error;}
 return payload;
}
