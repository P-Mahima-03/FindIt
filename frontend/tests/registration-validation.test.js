import test from 'node:test';
import assert from 'node:assert/strict';
import {validateRegistration} from '../src/lib/registration-validation.js';
const valid={fullName:'Rahul Kumar',email:'r@test.com',password:'valid-password',confirmPassword:'valid-password'};
test('accepts valid form and rejects UTF8 password overflow and invalid email',()=>{assert.deepEqual(validateRegistration(valid),{});assert.ok(validateRegistration({...valid,password:'🙂'.repeat(20),confirmPassword:'🙂'.repeat(20)}).password);assert.ok(validateRegistration({...valid,email:'wrong'}).email);});
