export function reportLink(origin,id){
 const numeric=Number(id);if(!Number.isSafeInteger(numeric)||numeric<=0)throw new Error('Invalid report ID');
 return new URL('/items?open='+numeric,origin).toString();
}
export async function copyReportLink(clipboard,origin,id){
 const link=reportLink(origin,id);
 if(!clipboard?.writeText)throw new Error('Clipboard unavailable');
 await clipboard.writeText(link);return link;
}
