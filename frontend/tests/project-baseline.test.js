import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
test('frontend package is private and has a production build',()=>{const p=JSON.parse(readFileSync(new URL('../package.json',import.meta.url))); assert.equal(p.private,true); assert.equal(p.scripts.build,'vite build');});
