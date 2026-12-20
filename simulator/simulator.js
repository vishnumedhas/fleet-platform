const fs = require('fs');

const BASE = process.env.API_URL || 'http://localhost:8080';
const argv = process.argv.slice(2);
const arg = (name, def) => {
  const i = argv.indexOf('--' + name);
  return i >= 0 ? argv[i + 1] : def;
};

const DEVICES = Number(arg('devices', 3));
const RATE = Number(arg('rate', 1));                  // events per second, per device
const PREFIX = arg('prefix', 'sim');
const OFFLINE_AFTER = Number(arg('offline-after', 0)); // seconds until sim-1 goes offline (0 = never)
const OFFLINE_FOR = Number(arg('offline-for', 90));    // how long it stays offline, in seconds
const DUP_RATE = Number(arg('dup-rate', 0));           // chance a batch also contains old duplicates
const BAD_RATE = Number(arg('bad-rate', 0));           // chance an event is malformed
const FLUSH_MS = 2000;
const HEARTBEAT_MS = 10000;
const MAX_BATCH = 500;
const KEYS_FILE = 'keys.json';

const keys = fs.existsSync(KEYS_FILE) ? JSON.parse(fs.readFileSync(KEYS_FILE, 'utf8')) : {};
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let counter = Date.now();
const newEventId = (deviceId) => `${deviceId}-${counter++}`;

async function registerDevice(id) {
  if (keys[id]) return;
  const res = await fetch(`${BASE}/api/devices/register`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ deviceId: id, name: `Simulated ${id}`, location: 'Lab' }),
  });
  if (res.status === 201) {
    keys[id] = (await res.json()).apiKey;
    fs.writeFileSync(KEYS_FILE, JSON.stringify(keys, null, 2));
    console.log(`registered ${id}`);
  } else if (res.status === 409) {
    console.error(`${id} already exists on the server but its key is not in ${KEYS_FILE}. Use --prefix with a new name.`);
    process.exit(1);
  } else {
    console.error(`register failed for ${id}: HTTP ${res.status}`);
    process.exit(1);
  }
}

class SimDevice {
  constructor(id) {
    this.id = id;
    this.queue = [];        // local buffer: events waiting to be confirmed by the server
    this.sent = [];         // recent events the server already has (used to fake duplicates)
    this.offline = false;
    this.temp = 65 + Math.random() * 10;
  }

  makeReading() {
    this.temp += (Math.random() - 0.5) * 4;
    if (Math.random() < 0.05) this.temp += 20;          // occasional spike
    this.temp = Math.min(110, Math.max(50, this.temp));
    const type = Math.random() < 0.8 ? 'temperature' : 'status';
    const payload = type === 'temperature'
      ? { temperature: Number(this.temp.toFixed(1)) }
      : { state: Math.random() < 0.9 ? 'RUNNING' : 'IDLE' };
    const event = { eventId: newEventId(this.id), type, timestamp: new Date().toISOString(), payload };

    if (Math.random() < BAD_RATE) {                      // break it on purpose
      if (Math.random() < 0.5) delete event.type;
      else event.timestamp = 'not-a-date';
    }
    this.queue.push(event);
  }

  makeHeartbeat() {
    this.queue.push({ eventId: newEventId(this.id), type: 'heartbeat', timestamp: new Date().toISOString(), payload: {} });
  }

  async sendBatch() {
    const batch = this.queue.slice(0, MAX_BATCH);
    const extra = (Math.random() < DUP_RATE) ? this.sent.slice(-3) : [];   // re-send old events
    try {
      const res = await fetch(`${BASE}/api/events`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', 'X-API-Key': keys[this.id] },
        body: JSON.stringify({ events: [...batch, ...extra] }),
      });
      if (res.status === 202) {
        const { results } = await res.json();
        const count = (s) => results.filter((r) => r.status === s).length;
        this.queue.splice(0, batch.length);               // server has them: drop from buffer
        this.sent.push(...batch.filter((e) => e.type && e.timestamp !== 'not-a-date'));
        if (this.sent.length > 50) this.sent = this.sent.slice(-50);
        console.log(`${this.id}: sent ${batch.length + extra.length} (accepted ${count('ACCEPTED')}, duplicate ${count('DUPLICATE')}, invalid ${count('INVALID')}), buffered ${this.queue.length}`);
        return true;
      }
      if (res.status === 429) {
        const wait = Number(res.headers.get('Retry-After') || 5);
        console.log(`${this.id}: server busy (429), keeping ${this.queue.length} buffered, waiting ${wait}s`);
        await sleep(wait * 1000);
        return false;
      }
      console.log(`${this.id}: HTTP ${res.status}, keeping ${this.queue.length} buffered`);
      return false;
    } catch (e) {
      console.log(`${this.id}: server unreachable, keeping ${this.queue.length} buffered`);
      return false;
    }
  }

  async flush() {
    if (this.offline || this.queue.length === 0) return;
    await this.sendBatch();
  }

  goOffline(seconds) {
    this.offline = true;
    console.log(`\n*** ${this.id} OFFLINE for ${seconds}s (events keep piling up in its buffer) ***\n`);
    setTimeout(() => this.comeBack(), seconds * 1000);
  }

  async comeBack() {
    console.log(`\n*** ${this.id} BACK ONLINE: replaying ${this.queue.length} buffered events in a burst ***\n`);
    this.offline = false;
    while (this.queue.length > 0) {                       // burst: no delay between batches
      const ok = await this.sendBatch();
      if (!ok) await sleep(1000);
    }
    console.log(`\n*** ${this.id} replay finished ***\n`);
  }

  start() {
    setInterval(() => this.makeReading(), 1000 / RATE);
    setInterval(() => this.makeHeartbeat(), HEARTBEAT_MS);
    const loop = async () => {
      await this.flush();
      setTimeout(loop, FLUSH_MS);
    };
    loop();
  }
}

(async () => {
  console.log(`Simulator: ${DEVICES} devices, ${RATE} event/s each, target ${BASE}`);
  console.log(`offline-after=${OFFLINE_AFTER}s offline-for=${OFFLINE_FOR}s dup-rate=${DUP_RATE} bad-rate=${BAD_RATE}`);
  const devices = [];
  for (let i = 1; i <= DEVICES; i++) {
    const id = `${PREFIX}-${i}`;
    await registerDevice(id);
    devices.push(new SimDevice(id));
  }
  devices.forEach((d) => d.start());
  if (OFFLINE_AFTER > 0) {
    setTimeout(() => devices[0].goOffline(OFFLINE_FOR), OFFLINE_AFTER * 1000);
  }
})();