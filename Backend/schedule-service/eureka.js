const http = require('http');

function registerWithEureka(eurekaPort, actualPort, callback) {
  const instanceId = 'schedule-service:' + Math.random().toString(36).substring(2, 11);
  const instanceXml =
    '<?xml version="1.0" encoding="UTF-8"?>' +
    '<instance>' +
    '<instanceId>' + instanceId + '</instanceId>' +
    '<hostName>localhost</hostName>' +
    '<app>schedule-service</app>' +
    '<ipAddr>127.0.0.1</ipAddr>' +
    '<port enabled="true">' + actualPort + '</port>' +
    '<vipAddress>schedule-service</vipAddress>' +
    '<dataCenterInfo class="com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo">' +
    '<name>MyOwn</name>' +
    '</dataCenterInfo>' +
    '</instance>';

  const options = {
    hostname: '127.0.0.1',
    port: eurekaPort,
    path: '/eureka/apps/schedule-service',
    method: 'POST',
    headers: {
      'Content-Type': 'application/xml',
      'Content-Length': Buffer.byteLength(instanceXml),
    },
  };

  const req = http.request(options, (res) => {
    let data = '';
    res.on('data', (chunk) => (data += chunk));
    res.on('end', () => {
      if (res.statusCode === 204) {
        console.log('[Eureka ' + eurekaPort + '] schedule-service registered');
        callback(null);
      } else {
        console.error('[Eureka ' + eurekaPort + '] Registration failed: ' + res.statusCode + ' ' + data);
        callback(new Error('HTTP ' + res.statusCode));
      }
    });
  });

  req.on('error', (err) => {
    console.error('[Eureka ' + eurekaPort + '] Registration error:', err.message);
    callback(err);
  });

  req.write(instanceXml);
  req.end();
}

module.exports = {
  registerWithEureka,
};
