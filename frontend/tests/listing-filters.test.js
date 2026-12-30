import test from 'node:test';
import assert from 'node:assert/strict';
import {filterPersonalReports,hasFilters} from '../src/lib/listing-filters.js';
test('filters nullable personal reports without mutating input',()=>{const rows=[{title:'Blue Bag',type:'LOST',description:null},{title:'Bag',type:'FOUND'}];assert.deepEqual(filterPersonalReports(rows,{q:'BLUE',type:'LOST'}),[rows[0]]);assert.equal(rows.length,2);assert.equal(hasFilters({locationFilter:'Library'}),true);assert.equal(hasFilters({q:'  '}),false);});
