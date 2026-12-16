const TOKEN = process.argv[2];
const URL = 'http://localhost:8080/api/laptops/all';
const users = 100;

const times = [];
let errors = 0;
const start = Date.now();

await Promise.all(
  Array.from({ length: users }, async () => {
    const t0 = Date.now();
    try {
      const r = await fetch(URL, { headers: { Authorization: `Bearer ${TOKEN}` } });
      if (!r.ok) errors++;
      await r.text();
    } catch {
      errors++;
    }
    times.push(Date.now() - t0);
  })
);

times.sort((a, b) => a - b);
console.log(`requests: ${users}, errors: ${errors}`);
console.log(`total time: ${Date.now() - start} ms`);
console.log(`average: ${Math.round(times.reduce((a, b) => a + b, 0) / times.length)} ms`);
console.log(`slowest: ${times[times.length - 1]} ms`);
console.log(`95th percentile: ${times[Math.floor(times.length * 0.95) - 1]} ms`);