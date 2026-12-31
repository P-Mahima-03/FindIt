import test from 'node:test';
import assert from 'node:assert/strict';
import {filterNotifications} from '../src/lib/notification-filter.js';
test('filters unread and message text',()=>{const rows=[{title:'Claim received',read:false},{title:'Claim reviewed',read:true}];assert.deepEqual(filterNotifications(rows,{unread:true,query:'CLAIM'}),[rows[0]]);assert.equal(filterNotifications(null).length,0);});
test('clearing search query restores notifications matching remaining filters',()=>{const rows=[{title:'Claim received',message:'New claim',read:false},{title:'Report flagged',message:'Review needed',read:true}];assert.deepEqual(filterNotifications(rows,{unread:false,query:'claim'}),[rows[0]]);assert.deepEqual(filterNotifications(rows,{unread:false,query:''}),rows);assert.deepEqual(filterNotifications(rows,{unread:true,query:''}),[rows[0]]);});
