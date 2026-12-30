export function notificationTarget(n,role){
 const id=Number(n?.entityId);
 if(!Number.isSafeInteger(id)||id<=0)return null;
 if(n.entityType==='ITEM')return '/items?open='+id;
 if(n.entityType==='CLAIM')return ({STAFF:'/staff',MODERATOR:'/moderator',ADMIN:'/admin'})[role]||'/claims';
 return null;
}
