export const TOKEN_KEY='findit_token';
export function readToken(storage){try{return storage.getItem(TOKEN_KEY);}catch{return null;}}
export function writeToken(storage,token){try{if(token)storage.setItem(TOKEN_KEY,token);else storage.removeItem(TOKEN_KEY);return true;}catch{return false;}}
