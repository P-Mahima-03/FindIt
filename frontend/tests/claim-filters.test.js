import test from 'node:test';
import assert from 'node:assert/strict';
import {filterClaims,claimCounts,formatClaimCount} from '../src/lib/claim-filters.js';
const rows=[{id:1,itemTitle:'Blue bag',status:'PENDING'},{id:2,itemTitle:'Phone',status:'APPROVED'}];
test('combines claim search and status without mutating the input',()=>{assert.deepEqual(filterClaims(rows,{query:'bag',status:'PENDING'}),[rows[0]]);assert.deepEqual(filterClaims(rows,{query:'bag',status:'APPROVED'}),[]);assert.equal(claimCounts(rows).PENDING,1);});
test('formats total claim counts safely with singular and plural labels',()=>{assert.equal(formatClaimCount(0),'0 Claims');assert.equal(formatClaimCount(1),'1 Claim');assert.equal(formatClaimCount(5),'5 Claims');assert.equal(formatClaimCount(null),'0 Claims');assert.equal(formatClaimCount(undefined),'0 Claims');assert.equal(formatClaimCount(''),'0 Claims');assert.equal(formatClaimCount(Number.NaN),'0 Claims');assert.equal(formatClaimCount(-2),'0 Claims');});
