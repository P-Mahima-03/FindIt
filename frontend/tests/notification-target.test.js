import test from 'node:test';
import assert from 'node:assert/strict';
import {notificationTarget} from '../src/lib/notification-target.js';
test('routes known entities only and uses role-specific claim queues',()=>{assert.equal(notificationTarget({entityType:'ITEM',entityId:3},'STUDENT'),'/items?open=3');assert.equal(notificationTarget({entityType:'CLAIM',entityId:2},'STAFF'),'/staff');assert.equal(notificationTarget({entityType:'CLAIM',entityId:2},'STUDENT'),'/claims');assert.equal(notificationTarget({entityType:'ITEM',entityId:'abc'}),null);assert.equal(notificationTarget({entityType:'EXTERNAL',entityId:1}),null);});
