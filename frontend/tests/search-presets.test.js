import test from 'node:test';
import assert from 'node:assert/strict';
import {readPresets,savePreset,deletePreset} from '../src/lib/search-presets.js';
test('stores, replaces and removes named presets per account',()=>{const m=new Map(),s={getItem:k=>m.get(k),setItem:(k,v)=>m.set(k,v)};savePreset(s,1,'Keys',{q:'keys'});savePreset(s,1,'keys',{type:'LOST'});assert.equal(readPresets(s,1).length,1);assert.equal(readPresets(s,1)[0].filters.type,'LOST');assert.deepEqual(readPresets(s,2),[]);deletePreset(s,1,'keys');assert.deepEqual(readPresets(s,1),[]);});
