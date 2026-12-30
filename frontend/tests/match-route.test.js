import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
test('matches route is protected and discoverable',()=>{const app=readFileSync(new URL('../src/App.jsx',import.meta.url),'utf8');const layout=readFileSync(new URL('../src/components/Layout.jsx',import.meta.url),'utf8');assert.ok(app.includes('path="/matches" element={<ProtectedRoute>'));assert.ok(layout.includes("to:'/matches'"));});
