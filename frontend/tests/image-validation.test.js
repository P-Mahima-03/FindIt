import test from 'node:test';
import assert from 'node:assert/strict';
import {validateImage} from '../src/lib/image-validation.js';
test('rejects unsupported, empty and oversized uploads',()=>{assert.equal(validateImage({type:'image/png',size:5*1024*1024}),'');for(const f of [{type:'image/svg+xml',size:20},{type:'image/jpeg',size:0},{type:'image/gif',size:5*1024*1024+1}])assert.ok(validateImage(f));});
