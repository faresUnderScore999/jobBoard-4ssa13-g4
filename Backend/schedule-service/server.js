require('dotenv').config();

const express = require('express');
const { initDB } = require('./db');
const { connectRabbitMQ } = require('./rabbit');
const { registerWithEureka } = require('./eureka');

const app = express();
app.use(express.json());

const PORT = 0;

// Routes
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
    const { pool } = require('./db');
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
    const { pool } = require('./db');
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
