export function normalizeHandover(form){
 const payload=Object.fromEntries(['recipientName','recipientEmail','studentIdNumber','handoverNote'].map(k=>[k,String(form[k]??'').trim()]));
 const {recipientName,recipientEmail,studentIdNumber,handoverNote}=payload;
 if(!recipientName||recipientName.length>120)throw new Error('Enter a recipient name of up to 120 characters.');
 if(!studentIdNumber||studentIdNumber.length>80)throw new Error('Enter a verified student ID of up to 80 characters.');
 if(recipientEmail&&(recipientEmail.length>180||!/^\S+@[^\s@]+\.[^\s@]+$/.test(recipientEmail)))throw new Error('Enter a valid recipient email.');
 if(handoverNote.length>500)throw new Error('Handover notes must be at most 500 characters.');
 return payload;
}
