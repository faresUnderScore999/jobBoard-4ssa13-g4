const amqp = require('amqplib');
const { addAppointmentToSchedule, removeAppointmentFromSchedule, addGameToSchedule } = require('./db');

let channel = null;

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

module.exports = {
  connectRabbitMQ,
  channel: () => channel,
};
