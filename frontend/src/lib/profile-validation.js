export function validateProfile(form){
 const errors={};const name=String(form.fullName??'').trim();
 if(name.length<2||name.length>120)errors.fullName='Name must be between 2 and 120 characters.';
 if(String(form.phone??'').trim().length>40)errors.phone='Phone must be 40 characters or fewer.';
 if(String(form.department??'').trim().length>120)errors.department='Department must be 120 characters or fewer.';
 return errors;
}
export const PROFILE_COMPLETION_FIELDS=['fullName','email','phone','department'];
export function calculateProfileCompletion(profile){
 const source=profile&&typeof profile==='object'?profile:{};
 const total=PROFILE_COMPLETION_FIELDS.length;
 const completed=PROFILE_COMPLETION_FIELDS.filter(field=>String(source[field]??'').trim().length>0).length;
 const percentage=Math.round((completed/total)*100);
 return {completed,total,percentage,label:`Profile ${percentage}% complete`};
}
