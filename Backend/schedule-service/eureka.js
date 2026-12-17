const http = require('http');
const os = require('node:os');

const SERVICE_NAME = 'schedule-service';
const DEFAULT_EUREKA_PORTS = [8761, 8762];
const DEFAULT_RENEWAL_INTERVAL_MS = 30_000;
const DEFAULT_REQUEST_TIMEOUT_MS = 5_000;

function requestEureka({ host, port, path, method, body, timeoutMs }) {
  return new Promise((resolve, reject) => {
    const headers = {};
    if (body) {
      headers['Content-Type'] = 'application/xml';
      headers['Content-Length'] = Buffer.byteLength(body);
    }

    const req = http.request(
      { hostname: host, port, path, method, headers, timeout: timeoutMs },
      (res) => {
        let responseBody = '';
        res.setEncoding('utf8');
        res.on('data', (chunk) => {
          responseBody += chunk;
        });
        res.on('end', () => resolve({ statusCode: res.statusCode, body: responseBody }));
      }
    );

    req.on('timeout', () => req.destroy(new Error(`Request timed out after ${timeoutMs}ms`)));
    req.on('error', reject);
    if (body) req.write(body);
    req.end();
  });
}

function buildInstanceXml(instanceId, actualPort) {
  const hostname = process.env.EUREKA_INSTANCE_HOSTNAME || 'localhost';
  const address = hostname === 'localhost' ? '127.0.0.1' : Object.values(os.networkInterfaces())
    .flat().find(entry => entry.family === 'IPv4' && !entry.internal)?.address;
  const ip = process.env.EUREKA_INSTANCE_IP || address || '127.0.0.1';
  return (
    '<?xml version="1.0" encoding="UTF-8"?>' +
    '<instance>' +
    '<instanceId>' + instanceId + '</instanceId>' +
    '<hostName>' + hostname + '</hostName>' +
    '<app>' + SERVICE_NAME + '</app>' +
    '<ipAddr>' + ip + '</ipAddr>' +
    '<port enabled="true">' + actualPort + '</port>' +
    '<vipAddress>' + SERVICE_NAME + '</vipAddress>' +
    '<dataCenterInfo class="com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo">' +
    '<name>MyOwn</name>' +
    '</dataCenterInfo>' +
    '</instance>'
  );
}

function startEurekaRegistration(actualPort, options = {}) {
  const host = options.host || process.env.EUREKA_HOST || '127.0.0.1';
  const ports = options.ports || parsePorts(process.env.EUREKA_PORTS) || DEFAULT_EUREKA_PORTS;
  const renewalIntervalMs = options.renewalIntervalMs || DEFAULT_RENEWAL_INTERVAL_MS;
  const timeoutMs = options.timeoutMs || DEFAULT_REQUEST_TIMEOUT_MS;
  const instanceId = options.instanceId ||
    `${SERVICE_NAME}:${Math.random().toString(36).substring(2, 11)}`;
  const logger = options.logger || console;
  const instanceXml = buildInstanceXml(instanceId, actualPort);
  const hosts = process.env.EUREKA_HOSTS?.split(',').map(value => value.trim());
  if (hosts && (hosts.length !== ports.length || hosts.some(value => !value))) {
    throw new Error('EUREKA_HOSTS must provide one hostname per EUREKA_PORTS entry');
  }
  const peers = ports.map((port, index) => ({
    host: hosts?.[index] || host, port, registered: false, inFlight: false,
  }));

  async function register(peer) {
    const response = await requestEureka({
      host: peer.host,
      port: peer.port,
      path: `/eureka/apps/${SERVICE_NAME}`,
      method: 'POST',
      body: instanceXml,
      timeoutMs,
    });

    if (response.statusCode !== 204) {
      throw new Error(`Registration failed: HTTP ${response.statusCode} ${response.body}`);
    }

    peer.registered = true;
    logger.info(`[Eureka ${peer.port}] ${SERVICE_NAME} registered as ${instanceId}`);
  }

  async function renew(peer) {
    const response = await requestEureka({
      host: peer.host,
      port: peer.port,
      path: `/eureka/apps/${SERVICE_NAME}/${encodeURIComponent(instanceId)}`,
      method: 'PUT',
      timeoutMs,
    });

    if (response.statusCode === 404) {
      peer.registered = false;
      await register(peer);
      return;
    }

    if (response.statusCode !== 200) {
      throw new Error(`Heartbeat failed: HTTP ${response.statusCode} ${response.body}`);
    }
  }

  async function syncPeer(peer) {
    if (peer.inFlight) return;
    peer.inFlight = true;
    try {
      if (peer.registered) {
        await renew(peer);
      } else {
        await register(peer);
      }
    } catch (error) {
      logger.error(`[Eureka ${peer.port}] ${SERVICE_NAME} discovery sync failed: ${error.message}`);
    } finally {
      peer.inFlight = false;
    }
  }

  const timers = peers.map((peer) => {
    void syncPeer(peer);
    const timer = setInterval(() => void syncPeer(peer), renewalIntervalMs);
    timer.unref();
    return timer;
  });

  return {
    instanceId,
    stop() {
      timers.forEach(clearInterval);
    },
  };
}

function parsePorts(value) {
  if (!value) return null;
  const ports = value.split(',').map((part) => Number(part.trim()));
  if (ports.some((port) => !Number.isInteger(port) || port < 1 || port > 65535)) {
    throw new Error('EUREKA_PORTS must be a comma-separated list of valid port numbers');
  }
  return ports;
}

module.exports = {
  startEurekaRegistration,
};
