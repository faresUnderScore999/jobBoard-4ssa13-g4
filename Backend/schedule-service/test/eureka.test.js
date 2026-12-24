const assert = require('node:assert/strict');
const http = require('node:http');
const { afterEach, test } = require('node:test');
const { startEurekaRegistration } = require('../eureka');

const cleanup = [];

afterEach(async () => {
  await Promise.all(cleanup.splice(0).map((stop) => stop()));
});

function startMockEureka(handler) {
  const server = http.createServer(handler);
  return new Promise((resolve, reject) => {
    server.once('error', reject);
    server.listen(0, '127.0.0.1', () => {
      const { port } = server.address();
      cleanup.push(() => new Promise((closeResolve, closeReject) => {
        server.close((error) => error ? closeReject(error) : closeResolve());
      }));
      resolve({ port, server });
    });
  });
}

function waitFor(predicate, timeoutMs = 1_000) {
  const startedAt = Date.now();
  return new Promise((resolve, reject) => {
    function check() {
      if (predicate()) return resolve();
      if (Date.now() - startedAt >= timeoutMs) {
        return reject(new Error('Timed out waiting for expected Eureka requests'));
      }
      setTimeout(check, 5);
    }
    check();
  });
}

function respond(response, statusCode) {
  response.writeHead(statusCode);
  response.end();
}

test('registers once and renews with a stable instance ID', async () => {
  const requests = [];
  const mock = await startMockEureka((request, response) => {
    requests.push({ method: request.method, url: request.url });
    request.resume();
    request.on('end', () => respond(response, request.method === 'POST' ? 204 : 200));
  });

  const registration = startEurekaRegistration(46387, {
    host: '127.0.0.1',
    ports: [mock.port],
    renewalIntervalMs: 15,
    instanceId: 'schedule-service:test-instance',
    logger: { info() {}, error() {} },
  });
  cleanup.push(() => registration.stop());

  await waitFor(() => requests.some(({ method }) => method === 'POST')
    && requests.some(({ method }) => method === 'PUT'));

  assert.equal(requests[0].method, 'POST');
  assert.ok(requests.some(({ method, url }) =>
    method === 'PUT' && decodeURIComponent(url).endsWith('/schedule-service:test-instance')));
  assert.equal(registration.instanceId, 'schedule-service:test-instance');
});

test('re-registers when Eureka no longer knows the instance', async () => {
  const methods = [];
  const mock = await startMockEureka((request, response) => {
    methods.push(request.method);
    request.resume();
    request.on('end', () => {
      if (request.method === 'PUT' && methods.filter((method) => method === 'PUT').length === 1) {
        respond(response, 404);
      } else {
        respond(response, request.method === 'POST' ? 204 : 200);
      }
    });
  });

  const registration = startEurekaRegistration(46387, {
    host: '127.0.0.1',
    ports: [mock.port],
    renewalIntervalMs: 15,
    instanceId: 'schedule-service:recovery-test',
    logger: { info() {}, error() {} },
  });
  cleanup.push(() => registration.stop());

  await waitFor(() => methods.filter((method) => method === 'POST').length === 2);
  assert.deepEqual(methods.slice(0, 3), ['POST', 'PUT', 'POST']);
});

test('keeps a healthy peer renewed while retrying an unavailable peer', async () => {
  const healthyMethods = [];
  const healthy = await startMockEureka((request, response) => {
    healthyMethods.push(request.method);
    request.resume();
    request.on('end', () => respond(response, request.method === 'POST' ? 204 : 200));
  });
  const recoveringMethods = [];
  const recovering = await startMockEureka((request, response) => {
    recoveringMethods.push(request.method);
    request.resume();
    request.on('end', () => {
      if (recoveringMethods.length === 1) {
        respond(response, 503);
      } else {
        respond(response, request.method === 'POST' ? 204 : 200);
      }
    });
  });

  const registration = startEurekaRegistration(46387, {
    host: '127.0.0.1',
    ports: [healthy.port, recovering.port],
    renewalIntervalMs: 15,
    instanceId: 'schedule-service:peer-test',
    logger: { info() {}, error() {} },
  });
  cleanup.push(() => registration.stop());

  await waitFor(() => healthyMethods.includes('POST') && healthyMethods.includes('PUT'));
  await waitFor(() => recoveringMethods.filter((method) => method === 'POST').length === 2
    && recoveringMethods.includes('PUT'));
  assert.equal(healthyMethods[0], 'POST');
  assert.ok(recoveringMethods.includes('PUT'));
});

test('uses one configured Eureka host per port for registration and renewal', async (t) => {
  const methods = [[], []];
  const ports = [];
  for (const calls of methods) {
    const peer = await startMockEureka((request, response) => {
      calls.push(request.method);
      request.resume();
      request.on('end', () => respond(response, request.method === 'POST' ? 204 : 200));
    });
    ports.push(peer.port);
  }
  const previous = process.env.EUREKA_HOSTS;
  process.env.EUREKA_HOSTS = '127.0.0.1,127.0.0.1';
  t.after(() => {
    if (previous === undefined) delete process.env.EUREKA_HOSTS;
    else process.env.EUREKA_HOSTS = previous;
  });
  const registration = startEurekaRegistration(8080, {
    host: 'invalid.invalid', ports, renewalIntervalMs: 20,
    logger: { info() {}, error() {} },
  });
  cleanup.push(() => registration.stop());
  await waitFor(() => methods.every(calls => calls.includes('PUT')));
  for (const calls of methods) assert.deepEqual(calls.slice(0, 2), ['POST', 'PUT']);
});
