import test from 'node:test';
import assert from 'node:assert/strict';
import {searchRows,filterUsers} from '../src/lib/queue-search.js';
test('search tolerates missing fields and filters role and account status',()=>{const rows=[{fullName:'Rahul',role:'STAFF',enabled:true},{fullName:'Other',role:'STUDENT',enabled:false}];assert.equal(searchRows(rows,'RAHUL',['fullName','email']).length,1);assert.deepEqual(filterUsers(rows,'','STAFF','true'),[rows[0]]);assert.deepEqual(filterUsers(rows,'','STAFF','false'),[]);});
