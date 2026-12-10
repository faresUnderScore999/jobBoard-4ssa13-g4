const { Pool } = require('pg');

const databaseUrl = process.env.DATABASE_URL || 'postgresql://neondb_owner:npg_f0Yj4PLmiwhI@ep-spring-shape-bgysty10-pooler.c-9.eu-central-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require';

const pool = new Pool({
  connectionString: databaseUrl,
  ssl: { rejectUnauthorized: false },
});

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

module.exports = {
  pool,
  initDB,
  addAppointmentToSchedule,
  removeAppointmentFromSchedule,
  addGameToSchedule,
};
