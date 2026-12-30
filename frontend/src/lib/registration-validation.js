export function validateRegistration(form){
 const errors={};
 const name=String(form.fullName??'').trim(),email=String(form.email??'').trim(),password=String(form.password??'');
 if(name.length<2||name.length>120)errors.fullName='Name must be 2–120 characters.';
 if(email.length>254||!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email))errors.email='Enter a valid email address.';
 if(password.length<6||password.length>100||new TextEncoder().encode(password).length>72)errors.password='Use 6–72 UTF-8 bytes for your password.';
 if(password!==form.confirmPassword)errors.confirmPassword='Passwords do not match.';
 if(String(form.phone??'').trim().length>40)errors.phone='Phone must be 40 characters or fewer.';
 if(String(form.department??'').trim().length>120)errors.department='Department must be 120 characters or fewer.';
 return errors;
}
