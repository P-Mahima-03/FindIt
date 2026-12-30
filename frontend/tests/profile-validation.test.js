import test from 'node:test';
import assert from 'node:assert/strict';
import {validateProfile} from '../src/lib/profile-validation.js';
test('validates trimmed name and optional limits',()=>{assert.deepEqual(validateProfile({fullName:'  Rahul  '}),{});assert.ok(validateProfile({fullName:' ',phone:'x'.repeat(41),department:'x'.repeat(121)}).department);assert.ok(validateProfile({fullName:'x'}).fullName);});
