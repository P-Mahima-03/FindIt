export function localToday(date=new Date()){
 const y=date.getFullYear(),m=String(date.getMonth()+1).padStart(2,'0'),d=String(date.getDate()).padStart(2,'0');
 return `${y}-${m}-${d}`;
}
export function validateReport(form,today=localToday()){
 const errors={};
 for(const [key,min,max,label] of [['title',3,160,'Title'],['location',2,200,'Location'],['description',10,1500,'Description'],['category',1,80,'Category']]){
   const count=String(form[key]??'').trim().length;
   if(count<min||count>max)errors[key]=`${label} must be between ${min} and ${max} characters.`;
 }
 const date=form.eventDate;
 if(!/^\d{4}-\d{2}-\d{2}$/.test(date||'')||Number.isNaN(Date.parse(date))||new Date(date).toISOString().slice(0,10)!==date)errors.eventDate='Please select a valid date.';
 else if(date>today)errors.eventDate='Date cannot be in the future.';
 if(!['LOST','FOUND'].includes(form.type))errors.type='Choose a report type.';
 return errors;
}
