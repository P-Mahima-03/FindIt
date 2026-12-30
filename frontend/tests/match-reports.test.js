import test from 'node:test';
import assert from 'node:assert/strict';
import {rankMatches,scoreMatch} from '../src/lib/match-reports.js';
const lost={id:1,type:'LOST',title:'Blue key ring',category:'Keys',location:'Main library',eventDate:'2026-12-01'};
test('ranks compatible open opposite reports and explains evidence',()=>{const found={...lost,id:2,type:'FOUND',status:'OPEN'};assert.ok(scoreMatch(lost,found).score>=9);assert.equal(scoreMatch(lost,{...found,status:'CLOSED'}),null);assert.equal(scoreMatch(lost,{...found,type:'LOST'}),null);assert.equal(rankMatches(lost,[found])[0].item.id,2);});

test('rejects unknown report types',()=>{assert.equal(scoreMatch(lost,{...lost,id:2,type:'OTHER',status:'OPEN'}),null);assert.equal(scoreMatch({...lost,type:'OTHER'},{...lost,id:2,type:'FOUND',status:'OPEN'}),null);});
