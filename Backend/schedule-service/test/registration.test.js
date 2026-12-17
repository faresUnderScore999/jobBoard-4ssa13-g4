const assert = require('node:assert/strict');
const { test } = require('node:test');
const { consumeRegistration } = require('../rabbit');

const registration = {
  registrationId: '12', eventId: '8', childId: 'child-1', revision: '1',
  title: 'Painting', location: 'Studio', startAt: '2027-05-01T10:00', status: 'PENDING',
};
const msg = { content: Buffer.from(JSON.stringify(registration)) };

test('acknowledges only after storing a pending registration', async () => {
  const calls = [];
  await consumeRegistration({ ack: () => calls.push('ack') }, msg, async data => {
    assert.deepEqual(data, registration);
    await Promise.resolve();
    calls.push('stored');
  });
  assert.deepEqual(calls, ['stored', 'ack']);
});

test('requeues failed writes and rejects malformed payloads', async () => {
  const retries = [];
  const ch = { nack: (_, multiple, requeue) => retries.push(requeue) };
  await consumeRegistration(ch, msg, async () => { throw new Error('database unavailable'); });
  await consumeRegistration(ch, { content: Buffer.from('{}') });
  assert.deepEqual(retries, [true, false]);
});
