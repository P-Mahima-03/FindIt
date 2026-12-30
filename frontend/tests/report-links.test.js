import test from 'node:test';
import assert from 'node:assert/strict';
import {reportLink,copyReportLink} from '../src/lib/report-links.js';
test('generates a clean report link and rejects invalid IDs',async()=>{assert.equal(reportLink('https://findit.test',123),'https://findit.test/items?open=123');assert.throws(()=>reportLink('https://findit.test','bad'));let text;await copyReportLink({writeText:async v=>{text=v}},'https://findit.test',123);assert.equal(text,'https://findit.test/items?open=123');});
