import test from 'node:test';
import assert from 'node:assert/strict';
import {recoveryEvents,filterEvents} from '../src/lib/recovery-timeline.js';
test('combines valid event dates in descending order and filters by kind',()=>{const events=recoveryEvents([{id:1,title:'Keys',eventDate:'2026-01-01',updatedAt:'not a date'}],[{id:2,itemId:3,itemTitle:'Bag',createdAt:'2026-01-02',reviewedAt:'2026-01-03'}]);assert.deepEqual(events.map(e=>e.kind),['Review','Claim','Report']);assert.equal(filterEvents(events,'Claim','bag').length,1);});
