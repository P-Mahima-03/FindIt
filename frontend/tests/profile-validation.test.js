import test from 'node:test';
import assert from 'node:assert/strict';
import {validateProfile,calculateProfileCompletion} from '../src/lib/profile-validation.js';
test('validates trimmed name and optional limits',()=>{assert.deepEqual(validateProfile({fullName:'  Rahul  '}),{});assert.ok(validateProfile({fullName:' ',phone:'x'.repeat(41),department:'x'.repeat(121)}).department);assert.ok(validateProfile({fullName:'x'}).fullName);});
test('calculates profile completion percentage safely from meaningful fields only',()=>{
 assert.equal(calculateProfileCompletion(null).label,'Profile 0% complete');
 assert.equal(calculateProfileCompletion(undefined).percentage,0);
 assert.equal(calculateProfileCompletion({fullName:'  ',email:'',phone:null,department:undefined}).percentage,0);
 assert.equal(calculateProfileCompletion({id:1,role:'STUDENT',enabled:true,createdAt:'2026-01-01',emailVerified:true,reportCount:5,claimCount:2}).label,'Profile 0% complete');
 assert.equal(calculateProfileCompletion({fullName:'Alex',email:'alex@example.com'}).label,'Profile 50% complete');
 assert.equal(calculateProfileCompletion({fullName:'Alex',email:'alex@example.com',phone:'555-0100'}).percentage,75);
 assert.equal(calculateProfileCompletion({fullName:'Alex',email:'alex@example.com',phone:'555-0100',department:'CS'}).label,'Profile 100% complete');
});
