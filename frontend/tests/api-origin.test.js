import test from 'node:test';
import assert from 'node:assert/strict';
import {normalizeOrigin,imageUrl} from '../src/lib/api-origin.js';
test('normalizes origins and accepts safe image links',()=>{assert.equal(normalizeOrigin(' http://localhost:8080/ '),'http://localhost:8080');assert.equal(imageUrl('https://api.test/','/api/files/photo.png'),'https://api.test/api/files/photo.png');assert.equal(imageUrl('https://api.test','javascript:alert(1)'),null);assert.equal(imageUrl('https://api.test','//other.test/p.png'),null);});
