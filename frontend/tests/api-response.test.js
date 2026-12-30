import test from 'node:test';
import assert from 'node:assert/strict';
import {decodeResponse} from '../src/lib/api-response.js';
test('handles no content and problem JSON',async()=>{assert.equal(await decodeResponse(new Response(null,{status:204})),null);await assert.rejects(()=>decodeResponse(new Response(JSON.stringify({message:'Bad input',fieldErrors:{title:'Required'}}),{status:400,headers:{'Content-Type':'application/problem+json'}})),e=>e.status===400&&e.fieldErrors.title==='Required');});
