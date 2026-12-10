const express = require('express');
const { Pool } = require('pg');
const amqp = require('amqplib');
const http = require('http');

const app = express();
app.use(express.json());

const PORT = 0;
const databaseUrl ="process.env.DATABASE_URL || 'postgresql://neondb_owner:npg_f0Yj4PLmiwhI@ep-spring-shape-bgysty10-pooler.c-9.eu-central-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require'";

if (!databaseUrl) {
  throw new Error('DATABASE_URL must be set in the process environment');
}

const pool = new Pool({
  connectionString: databaseUrl,
  ssl: { rejectUnauthorized: false },
});

async function connectRabbitMQ() {
  try {
    const conn = await amqp.connect({
      hostname: process.env.RABBITMQ_HOST || 'localhost',
      port: parseInt(process.env.RABBITMQ_PORT || '5672', 10),
      username: process.env.RABBITMQ_USERNAME || 'guest',
      password: process.env.RABBITMQ_PASSWORD || 'guest',
    });
    channel = await conn.createChannel();

    await channel.assertQueue('consultation.confirmed', { durable: true });
    await channel.assertQueue('consultation.cancelled', { durable: true });
    await channel.assertQueue('game.played', { durable: true });

    await channel.consume(
      'consultation.confirmed',
      (msg) => {
        if (!msg) return;
        const text = msg.content.toString();
        console.log('[RabbitMQ] Received consultation.confirmed:', text);
        const data = parseEvent(text);
        if (data && data.appointmentId && data.childId && data.parentId) {
          addAppointmentToSchedule(data).catch((err) =>
            console.error('[RabbitMQ] Error adding appointment:', err)
          );
        }
        channel.ack(msg);
      },
      { noAck: false }
    );

    await channel.consume(
      'consultation.cancelled',
      (msg) => {
        if (!msg) return;
        const text = msg.content.toString();
        console.log('[RabbitMQ] Received consultation.cancelled:', text);
        const data = parseEvent(text);
        if (data && data.appointmentId) {
          removeAppointmentFromSchedule(data.appointmentId).catch((err) =>
            console.error('[RabbitMQ] Error removing appointment:', err)
          );
        }
        channel.ack(msg);
      },
      { noAck: false }
    );

    await channel.consume(
      'game.played',
      (msg) => {
        if (!msg) return;
        const text = msg.content.toString();
        console.log('[RabbitMQ] Received game.played:', text);
        const data = parseEvent(text);
        if (data && data.childId && data.gameId) {
          addGameToSchedule(data).catch((err) =>
            console.error('[RabbitMQ] Error adding game to schedule:', err)
          );
        }
        channel.ack(msg);
      },
      { noAck: false }
    );

    console.log('[RabbitMQ] Connected and consuming consultation.confirmed / consultation.cancelled / game.played');
  } catch (err) {
    console.error('[RabbitMQ] Connection error:', err.message);
    setTimeout(connectRabbitMQ, 5000);
  }
}
function parseEvent(text) {
  const data = {};
  const parts = text.split(';');
  for (const part of parts) {
    const [key, ...valueParts] = part.split('=');
    if (key && valueParts.length > 0) {
      data[key.trim()] = valueParts.join('=').trim();
    }
  }
  return data;
}

async function initDB() {
  await pool.query(`
    CREATE TABLE IF NOT EXISTS schedule (
      id SERIAL PRIMARY KEY,
      appointment_id TEXT UNIQUE NOT NULL,
      child_id TEXT NOT NULL,
      parent_id TEXT NOT NULL,
      specialist TEXT,
      mode TEXT,
      start_at TIMESTAMP,
      end_at TIMESTAMP,
      status TEXT DEFAULT 'SCHEDULED',
      created_at TIMESTAMP DEFAULT NOW()
    );
  `);
  await pool.query(`
    CREATE TABLE IF NOT EXISTS game_schedule (
      id SERIAL PRIMARY KEY,
      session_id TEXT UNIQUE NOT NULL,
      child_id TEXT NOT NULL,
      game_id TEXT NOT NULL,
      score INTEGER NOT NULL,
      played_at TIMESTAMP,
      entry_type TEXT DEFAULT 'game',
      created_at TIMESTAMP DEFAULT NOW()
    );
  `);
  console.log('[DB] Schedule tables ready');
}

async function addAppointmentToSchedule(data) {
  await pool.query(
    `INSERT INTO schedule (appointment_id, child_id, parent_id, specialist, mode, start_at, end_at, status)
     VALUES ($1, $2, $3, $4, $5, $6, $7, 'SCHEDULED')
     ON CONFLICT (appointment_id) DO NOTHING`,
    [
      data.appointmentId,
      data.childId,
      data.parentId,
      data.specialist || null,
      data.mode || null,
      data.startAt || null,
      data.startAt || null,
    ]
  );
  console.log('[DB] Added appointment ' + data.appointmentId + ' to schedule for child ' + data.childId);
}

async function removeAppointmentFromSchedule(appointmentId) {
  const res = await pool.query('DELETE FROM schedule WHERE appointment_id = $1', [appointmentId]);
  if (res.rowCount > 0) {
    console.log('[DB] Removed appointment ' + appointmentId + ' from schedule');
  } else {
    console.log('[DB] Appointment ' + appointmentId + ' not found in schedule');
  }
}

async function addGameToSchedule(data) {
  await pool.query(
    `INSERT INTO game_schedule (session_id, child_id, game_id, score, played_at, entry_type)
     VALUES ($1, $2, $3, $4, $5, 'game')
     ON CONFLICT (session_id) DO NOTHING`,
    [
      data.sessionId,
      data.childId,
      data.gameId,
      parseInt(data.score, 10) || 0,
      data.playedAt || null,
    ]
  );
  console.log('[DB] Added game session ' + data.sessionId + ' to schedule for child ' + data.childId);
}
app.get('/health', (req, res) => {
  res.json({ status: 'UP', service: 'schedule-service' });
});

app.get('/info', (req, res) => {
  res.json({
    name: 'schedule-service',
    description: 'Gestion du planning des enfants',
    version: '1.0.0-SNAPSHOT',
  });
});

app.get('/schedule/:childId', async (req, res) => {
  try {
    const { childId } = req.params;
    const result = await pool.query(
      'SELECT * FROM schedule WHERE child_id = $1 ORDER BY start_at ASC',
      [childId]
    );
    res.json(result.rows);
  } catch (err) {
    console.error('[GET /schedule] Error:', err.message);
    res.status(500).json({ error: 'Internal server error' });
  }
});

app.get('/schedule/games/:childId', async (req, res) => {
  try {
    const { childId } = req.params;
    const result = await pool.query(
      'SELECT * FROM game_schedule WHERE child_id = $1 ORDER BY played_at ASC',
      [childId]
    );
    res.json(result.rows);
  } catch (err) {
    console.error('[GET /schedule/games] Error:', err.message);
    res.status(500).json({ error: 'Internal server error' });
  }
});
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

const server = app.listen(PORT, async () => {
  const actualPort = server.address().port;
  console.log('[schedule-service] Listening on port ' + actualPort);

  try {
    await initDB();
  } catch (err) {
    console.error('[DB] Init error:', err.message);
  }

  connectRabbitMQ();

  registerWithEureka(8761, actualPort, (err) => {
    if (err) console.error('[Eureka 8761] Failed:', err.message);
    registerWithEureka(8762, actualPort, (err2) => {
      if (err2) console.error('[Eureka 8762] Failed:', err2.message);
    });
  });
});

module.exports = app;
let channel = null;
