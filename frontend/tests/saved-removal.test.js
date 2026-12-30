import test from 'node:test';
import assert from 'node:assert/strict';
import {removeSaved,readSaved,toggleSaved} from '../src/lib/saved-reports.js';
test('removing a report is idempotent',()=>{const m=new Map(),storage={getItem:k=>m.get(k),setItem:(k,v)=>m.set(k,v)};toggleSaved(storage,2,3);removeSaved(storage,2,3);removeSaved(storage,2,3);assert.deepEqual(readSaved(storage,2),[]);});
