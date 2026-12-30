export function validateProfile(form){
 const errors={};const name=String(form.fullName??'').trim();
 if(name.length<2||name.length>120)errors.fullName='Name must be between 2 and 120 characters.';
 if(String(form.phone??'').trim().length>40)errors.phone='Phone must be 40 characters or fewer.';
 if(String(form.department??'').trim().length>120)errors.department='Department must be 120 characters or fewer.';
 return errors;
}
