export function requestHeaders(options={},token){
 const headers=new Headers(options.headers||{});
 const isFormData=typeof FormData!=='undefined' && options.body instanceof FormData;
 if(!isFormData && options.body!=null && !headers.has('Content-Type'))headers.set('Content-Type','application/json');
 if(token && !headers.has('Authorization'))headers.set('Authorization','Bearer '+token);
 if(!headers.has('Accept'))headers.set('Accept','application/json');
 return headers;
}
