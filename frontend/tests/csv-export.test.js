import test from 'node:test';
import assert from 'node:assert/strict';
import {toCsv,csvCell} from '../src/lib/csv-export.js';
test('quotes embedded commas and neutralizes formulas',()=>{assert.equal(csvCell('a,b'),String.fromCharCode(34)+'a,b'+String.fromCharCode(34));assert.ok(csvCell('=SUM(1,2)').startsWith(String.fromCharCode(34,39)));assert.equal(toCsv(['title'],[['Keys']]).split('\r\n').length,2);});
