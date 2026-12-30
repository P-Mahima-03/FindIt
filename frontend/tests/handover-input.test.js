import test from 'node:test';
import assert from 'node:assert/strict';
import {normalizeHandover} from '../src/lib/handover-input.js';
test('trims values and rejects missing IDs and oversized fields',()=>{assert.equal(normalizeHandover({recipientName:' A ',studentIdNumber:' S1 '}).studentIdNumber,'S1');assert.throws(()=>normalizeHandover({recipientName:'A',studentIdNumber:' '}));assert.throws(()=>normalizeHandover({recipientName:'A',studentIdNumber:'S',recipientEmail:'bad'}));assert.throws(()=>normalizeHandover({recipientName:'A',studentIdNumber:'S',handoverNote:'x'.repeat(501)}));});
