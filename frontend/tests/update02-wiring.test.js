import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
const read=p=>readFileSync(new URL(p,import.meta.url),'utf8');
test('notification history is protected and uses paginated API',()=>{assert.ok(read('../src/App.jsx').includes('path="/notifications" element={<ProtectedRoute>'));assert.ok(read('../src/pages/NotificationsPage.jsx').includes('getNotificationHistory(page,25)'));assert.ok(read('../../backend/src/main/java/com/findit/web/NotificationController.java').includes('@GetMapping("/history")'));});
