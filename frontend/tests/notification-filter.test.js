import test from 'node:test';
import assert from 'node:assert/strict';
import {filterNotifications} from '../src/lib/notification-filter.js';
test('filters unread and message text',()=>{const rows=[{title:'Claim received',read:false},{title:'Claim reviewed',read:true}];assert.deepEqual(filterNotifications(rows,{unread:true,query:'CLAIM'}),[rows[0]]);assert.equal(filterNotifications(null).length,0);});
