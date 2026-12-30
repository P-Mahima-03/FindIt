const types=new Set(['image/jpeg','image/png','image/webp','image/gif']);
export function validateImage(file){
 if(!file)return 'Please select an image.';
 if(!types.has(file.type))return 'Select a JPG, PNG, WEBP or GIF image.';
 if(!Number.isFinite(file.size)||file.size<=0)return 'The image is empty.';
 if(file.size>5*1024*1024)return 'Image must be 5MB or smaller.';
 return '';
}
