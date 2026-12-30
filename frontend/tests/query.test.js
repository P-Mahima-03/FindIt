import test from 'node:test';
import assert from 'node:assert/strict';
import {buildQuery} from '../src/lib/query.js';
test('preserves false and zero while encoding reserved characters',()=>{const q=new URLSearchParams(buildQuery({page:0,active:false,q:'a & b',empty:'',none:null}));assert.equal(q.get('page'),'0');assert.equal(q.get('active'),'false');assert.equal(q.get('q'),'a & b');assert.equal(q.has('empty'),false);assert.equal(buildQuery({}),'');});
