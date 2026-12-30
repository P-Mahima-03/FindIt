export function csvCell(value){
 let text=String(value??'');
 if(/^[\s]*[=+@-]/.test(text)||/^[\t\r\n]/.test(text))text="'"+text;
 return '"'+text.replaceAll('"','""')+'"';
}
export function toCsv(headers,rows){
 return [headers,...rows].map(row=>row.map(csvCell).join(',')).join('\r\n');
}
export function downloadCsv(filename,headers,rows){
 const url=URL.createObjectURL(new Blob([toCsv(headers,rows)],{type:'text/csv;charset=utf-8;'}));
 const anchor=document.createElement('a');anchor.href=url;anchor.download=filename;anchor.click();setTimeout(()=>URL.revokeObjectURL(url),0);
}
