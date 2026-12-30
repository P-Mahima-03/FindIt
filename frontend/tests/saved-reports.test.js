import test from 'node:test';
import assert from 'node:assert/strict';
import {normalizeIds,readSaved,toggleSaved} from '../src/lib/saved-reports.js';
test('normalizes IDs and isolates saved items by account',()=>{const m=new Map(),storage={getItem:k=>m.get(k),setItem:(k,v)=>m.set(k,v)};assert.deepEqual(normalizeIds([1,'1',0,-1,'bad',2]),[1,2]);assert.deepEqual(toggleSaved(storage,1,2),[2]);assert.deepEqual(readSaved(storage,3),[]);assert.deepEqual(toggleSaved(storage,1,2),[]);});
