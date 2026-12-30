import test from 'node:test';
import assert from 'node:assert/strict';
import {validateReport,localToday} from '../src/lib/report-validation.js';
const report={type:'LOST',title:'Keys',location:'Library',description:'Blue key ring found',category:'Keys',eventDate:'2026-01-01'};
test('valid reports and local days',()=>{assert.deepEqual(validateReport(report,'2026-01-02'),{});assert.equal(localToday(new Date(2026,0,2,23,59)),'2026-01-02');});
test('rejects impossible future dates and oversized fields',()=>{assert.ok(validateReport({...report,eventDate:'2026-02-30'},'2026-12-31').eventDate);assert.ok(validateReport({...report,eventDate:'2026-01-03'},'2026-01-02').eventDate);assert.ok(validateReport({...report,title:'a'.repeat(161)},'2026-01-02').title);});
