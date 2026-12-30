import test from 'node:test';
import assert from 'node:assert/strict';
import {requestHeaders} from '../src/lib/api-headers.js';
test('does not override custom headers or multipart boundary',()=>{assert.equal(requestHeaders({body:'{}'},'token').get('Content-Type'),'application/json');assert.equal(requestHeaders({body:new FormData()},null).has('Content-Type'),false);assert.equal(requestHeaders({headers:new Headers({'Authorization':'custom'})},'token').get('Authorization'),'custom');assert.equal(requestHeaders({},null).has('Content-Type'),false);});
