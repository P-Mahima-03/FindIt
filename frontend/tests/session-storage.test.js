import test from 'node:test';
import assert from 'node:assert/strict';
import {readToken,writeToken,TOKEN_KEY} from '../src/lib/session-storage.js';
test('persists and clears tokens without crashing on unavailable storage',()=>{const m=new Map(),s={getItem:k=>m.get(k)||null,setItem:(k,v)=>m.set(k,v),removeItem:k=>m.delete(k)};assert.equal(writeToken(s,'abc'),true);assert.equal(m.get(TOKEN_KEY),'abc');assert.equal(readToken(s),'abc');writeToken(s,null);assert.equal(readToken(s),null);assert.equal(readToken(null),null);assert.equal(writeToken(null,'abc'),false);});
