const { Pool } = require('pg');

const databaseUrl = process.env.DATABASE_URL || 'postgresql://neondb_owner:npg_f0Yj4PLmiwhI@ep-spring-shape-bgysty10-pooler.c-9.eu-central-1.aws.neon.tech/neondb?sslmode=require&channel_binding=require';

const pool = new Pool({
  connectionString: databaseUrl,
  // Neon exige SSL, le conteneur PostgreSQL local ne le propose pas
  ssl: databaseUrl.includes('sslmode=require') ? { rejectUnauthorized: false } : false,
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
  await pool.query(`
    CREATE TABLE IF NOT EXISTS event_schedule (
      registration_id TEXT PRIMARY KEY,
      revision BIGINT NOT NULL,
      event_id TEXT NOT NULL,
      child_id TEXT NOT NULL,
      title TEXT NOT NULL,
      location TEXT NOT NULL,
      start_at TIMESTAMP NOT NULL,
      status TEXT NOT NULL,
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

// Keep cancelled/deleted revisions so a delayed retry cannot restore an old entry.
async function applyRegistration(data) {
  await pool.query(
    `INSERT INTO event_schedule
       (registration_id, revision, event_id, child_id, title, location, start_at, status)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
     ON CONFLICT (registration_id) DO UPDATE SET
       revision = EXCLUDED.revision, event_id = EXCLUDED.event_id,
       child_id = EXCLUDED.child_id, title = EXCLUDED.title,
       location = EXCLUDED.location, start_at = EXCLUDED.start_at, status = EXCLUDED.status
     WHERE event_schedule.revision < EXCLUDED.revision`,
    [data.registrationId, data.revision, data.eventId, data.childId, data.title,
      data.location, data.startAt, data.status]
  );
}

const visibleEvents = `FROM event_schedule WHERE child_id = $1
    AND UPPER(TRIM(status)) NOT IN ('CANCELLED', 'CANCELED', 'DELETED')`;

async function getEventSchedule(childId) {
  const result = await pool.query(
    `SELECT registration_id, event_id, child_id, title, location, start_at, status, created_at
       ${visibleEvents}
     ORDER BY start_at ASC, registration_id ASC`,
    [childId]
  );
  return result.rows;
}

async function getSchedule(childId) {
  const result = await pool.query(
    `SELECT id, appointment_id, child_id, parent_id, specialist, mode, start_at,
            end_at, status, created_at, 'appointment' AS entry_type,
            NULL AS registration_id, NULL AS event_id, NULL AS title, NULL AS location
       FROM schedule WHERE child_id = $1
     UNION ALL
     SELECT NULL, NULL, child_id, NULL, NULL, NULL, start_at,
            NULL, status, created_at, 'event', registration_id, event_id, title, location
       ${visibleEvents}
     ORDER BY start_at ASC`,
    [childId]
  );
  return result.rows;
}

module.exports = {
  applyRegistration,
  getSchedule,
  getEventSchedule,
  pool,
  initDB,
  addAppointmentToSchedule,
  removeAppointmentFromSchedule,
  addGameToSchedule,
};
