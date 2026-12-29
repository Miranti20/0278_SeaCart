import { app } from './app.js';
import { pool } from './db.js';
import { expireOrders } from './orders.js';

await expireOrders();
const timer = setInterval(() => expireOrders().catch(error => console.error('Pemeriksaan tenggat gagal',error.code)),60000);
const port = Number(process.env.PORT || 3000);
const server = app.listen(port,() => console.log('SeaCart berjalan di port',port));
function shutdown() {
  clearInterval(timer);
  server.close(() => pool.end());
}
process.once('SIGTERM',shutdown);
process.once('SIGINT',shutdown);
