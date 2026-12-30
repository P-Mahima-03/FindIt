import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
const source=name=>readFileSync(new URL(name,import.meta.url),'utf8');
test('saved reports route is protected and linked from role navigation',()=>{assert.match(source('../src/App.jsx'),/path="\/saved" element=\{<ProtectedRoute>/);assert.match(source('../src/components/Layout.jsx'),/to:'\/saved'/);});
test('CI exercises frontend syntax tests and production build',()=>{const ci=source('../../.github/workflows/frontend.yml');for(const cmd of ['npm ci','npm run check','npm test','npm run build'])assert.ok(ci.includes(cmd));});
