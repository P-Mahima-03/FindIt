import test from 'node:test';
import assert from 'node:assert/strict';
import {sanitizeDraft,storeDraft,loadDraft,clearDraft} from '../src/lib/report-drafts.js';
test('saves only expected fields with limits, isolates users and clears drafts',()=>{const m=new Map(),s={getItem:k=>m.get(k),setItem:(k,v)=>m.set(k,v),removeItem:k=>m.delete(k)};const d=storeDraft(s,1,{title:'Keys',type:'FOUND',description:'x'.repeat(1600),photo:'secret'});assert.equal(d.description.length,1500);assert.equal(d.photo,undefined);assert.equal(loadDraft(s,2),null);assert.equal(loadDraft(s,1).title,'Keys');clearDraft(s,1);assert.equal(loadDraft(s,1),null);assert.equal(sanitizeDraft(null),null);});
