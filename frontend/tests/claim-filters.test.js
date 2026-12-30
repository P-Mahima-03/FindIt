import test from 'node:test';
import assert from 'node:assert/strict';
import {filterClaims,claimCounts} from '../src/lib/claim-filters.js';
const rows=[{id:1,itemTitle:'Blue bag',status:'PENDING'},{id:2,itemTitle:'Phone',status:'APPROVED'}];
test('combines claim search and status without mutating the input',()=>{assert.deepEqual(filterClaims(rows,{query:'bag',status:'PENDING'}),[rows[0]]);assert.deepEqual(filterClaims(rows,{query:'bag',status:'APPROVED'}),[]);assert.equal(claimCounts(rows).PENDING,1);});
