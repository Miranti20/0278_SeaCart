import assert from 'node:assert/strict';
import { test, before, after } from 'node:test';
import { randomUUID } from 'node:crypto';
import { once } from 'node:events';
import { readFile } from 'node:fs/promises';
import mysql from 'mysql2/promise';
import 'dotenv/config';

// Selalu pakai skema acak agar pengujian tidak menyentuh data aplikasi.
const database = 'seacart_test_' + randomUUID().replaceAll('-','');

process.env.DB_NAME = database;
process.env.JWT_SECRET = randomUUID();
process.env.DEMO_ROUTE = '1999';
const { settings } = await import('../src/db.js');
const root = await mysql.createConnection({...settings,multipleStatements:true});
let server, api, db, operator, seller, ayu, bima, pending;
const proof = new Blob([Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=','base64')],{type:'image/png'});

async function call(token, method, path, body, code=200, key) {
  const form = body instanceof FormData;
  const headers = {};
  if (token) headers.Authorization = 'Bearer ' + token;
  if (!form) headers['Content-Type'] = 'application/json';
  if (key) headers['Idempotency-Key'] = key;
  const result = await fetch(api + path,{method,headers,body:form ? body : JSON.stringify(body)});
  const data = result.headers.get('content-type').includes('application/json') ? await result.json() : await result.arrayBuffer();
  if (code) assert.equal(result.status,code,method + ' ' + path + ' ' + JSON.stringify(data));
  return { ...data, code:result.status, raw:data };
}
async function login(name) {
  return call(null,'POST','auth/login',{email:name+'@seacart.test',password:'SeaCart!2026'});
}
function file(fields, blob=proof) {
  const form = new FormData();
  for (const [key,value] of Object.entries(fields)) form.append(key,value);
  form.append('file',blob,'bukti.png');
  return form;
}
const post = (token,id,action,body={},code=200) => call(token,'POST','orders/'+id+'/'+action,body,code);
const detail = (token,id,code=200) => call(token,'GET','orders/'+id,undefined,code);
async function prepare(user,product=1,method='COD') {
  await call(user,'POST','cart',{product_id:product,quantity:1});
  const data = {store_id:1,address_id:user === ayu ? 1 : 3,method};
  const quote = await call(user,'POST','orders/quote',data);
  return {...data,quote_token:quote.quote_token};
}
const buy = (user,body,code=201,key=randomUUID()) => call(user,'POST','orders',body,code,key);
async function order(method='COD') {
  const {id} = await buy(ayu,await prepare(ayu,1,method));
  await post(seller,id,'accept');
  return id;
}
async function ship(id,cod=true) {
  await post(seller,id,'ship',{checked:true});
  await post(seller,id,'deliver',file(cod ? {paid:45000} : {}));
}

before(async () => {
  await root.query('CREATE DATABASE ?? CHARACTER SET utf8mb4',[database]);
  await root.query('USE ??',[database]);
  for (const script of ['schema','seed']) await root.query(await readFile(new URL('../'+script+'.sql',import.meta.url),'utf8'));
  const { app } = await import('../src/app.js');
  db = (await import('../src/db.js')).pool;
  server = app.listen(0,'127.0.0.1');
  await once(server,'listening');
  api = 'http://127.0.0.1:'+server.address().port+'/api/';
  [operator,seller,ayu,bima,pending] = await Promise.all(['admin','penjual','ayu','bima','mitra'].map(async name => (await login(name)).accessToken));
});
after(async () => {
  server?.close();
  await db?.end();
  await root.query('DROP DATABASE IF EXISTS ??',[database]);
  await root.end();
});

test('Login, refresh, logout dan batas peran',async () => {
  const auth = await login('ayu');
  const session = {refreshToken:auth.refreshToken};
  await call(null,'POST','auth/refresh',session);
  await call(null,'POST','auth/logout',session);
  await call(null,'POST','auth/refresh',session,401);
  await call(auth.accessToken,'GET','me',undefined,401);
  await call(ayu,'POST','categories',{name:'Terlarang'},403);
  await call(null,'POST','auth/register',{email:'baru@test.id',name:'Ita',role:'Super Admin',password:'12345678'},422);
});

test('UJI-01 COD, idempotensi, kewenangan dan pelunasan',async () => {
  const body = await prepare(ayu);
  const key = randomUUID();
  const a = await buy(ayu,body,201,key);
  const b = await buy(ayu,body,200,key);
  assert.equal(a.id,b.id);
  await detail(bima,a.id,404);
  await detail(pending,a.id,404);
  await post(seller,a.id,'accept');
  await post(seller,a.id,'ship',{checked:false},422);
  await post(seller,a.id,'ship',{checked:true});
  await post(seller,a.id,'deliver',file({paid:1}),422);
  await post(seller,a.id,'deliver',file({paid:45000}));
  await post(operator,a.id,'finish',{checked:true,reason:'Uji'},409);
  await post(ayu,a.id,'finish');
  const complete = await detail(ayu,a.id);
  assert.equal(complete.status,'Selesai');
  assert.equal(complete.payment_status,'Lunas COD');
  assert.equal(complete.history.length,5);
});

test('UJI-02 dan UJI-07 transfer, perbaikan, bukti privat, filter aksi, pencairan tunggal',async () => {
  const id = await order('Transfer');
  const action = async user => (await call(user,'GET','orders?action=1')).raw.find(o=>o.id===id)?.action;
  assert.equal(await action(ayu),'Unggah Bukti');
  await post(ayu,id,'payments',file({reference:'SC-450'},new Blob(['palsu'],{type:'image/png'})),422);
  await post(ayu,id,'payments',file({reference:'SALAH'}));
  assert.equal(await action(operator),'Verifikasi Transfer');
  const {proof_id} = await detail(operator,id);
  await call(seller,'GET','files/'+proof_id,undefined,403);
  await call(operator,'GET','files/'+proof_id);
  await post(operator,id,'verify',{approve:true,mutation_id:1},409);
  await post(operator,id,'verify',{approve:false,reason:'Cek kembali'});
  await post(ayu,id,'payments',file({reference:'SC-450'}));
  await root.query('UPDATE orders SET deadline=UTC_TIMESTAMP()-INTERVAL 1 MINUTE WHERE id=?',[id]);
  assert.equal((await detail(ayu,id)).payment_status,'Dalam Verifikasi');
  await post(operator,id,'verify',{approve:true,mutation_id:1});
  assert.equal(await action(seller),'Tandai Dikirim');
  await ship(id,false);
  await post(ayu,id,'finish');
  await post(operator,id,'payout',{reference:'BAYAR-001'});
  await post(operator,id,'payout',{reference:'BAYAR-002'},409);
  assert.equal((await call(seller,'GET','payouts'))[0].amount,45000);
  const second = await order('Transfer');
  await post(ayu,second,'payments',file({reference:'SC-450'}));
  await post(operator,second,'verify',{approve:true,mutation_id:1},409);
  await root.query('UPDATE orders SET deadline=UTC_TIMESTAMP()-INTERVAL 1 MINUTE WHERE id=?',[second]);
  await post(operator,second,'verify',{approve:false,reason:'Mutasi sudah digunakan'});
  assert.equal((await detail(ayu,second)).status,'Dibatalkan');
});

test('UJI-03 dua pembeli serentak dan stok kembali satu kali',async () => {
  const [left,right] = await Promise.all([prepare(ayu,7),prepare(bima,7)]);
  const results = await Promise.all([buy(ayu,left,0),buy(bima,right,0)]);
  assert.deepEqual(results.map(r=>r.code).sort(),[201,409]);
  const win = results.findIndex(r=>r.code===201);
  const uid = [ayu,bima][win], id = results[win].id;
  await post(uid,id,'cancel');
  await post(uid,id,'cancel',{},409);
  assert.equal((await call(ayu,'GET','products/7')).stock,1);
  await call([bima,ayu][win],'DELETE','cart/7');
});

test('Aduan, pembatalan setelah pengiriman dan pengembalian COD',async () => {
  const id = await order();
  await ship(id);
  await post(ayu,id,'complaints',file({reason:'Kemasan bocor'}));
  await post(ayu,id,'finish',{},409);
  await post(operator,id,'resolve',{cancel:true,reason:'Kerusakan terbukti'});
  assert.equal((await detail(ayu,id)).stock_restored,0);
  await post(operator,id,'refund',{reference:'RETUR'},422);
  await post(operator,id,'refund',{reference:'RETUR',checked:true});
  assert.equal((await detail(ayu,id)).payment_status,'Dikembalikan');
});

test('Tenggat konfirmasi dan penyelesaian manual setelah 48 jam',async () => {
  const a = await buy(ayu,await prepare(ayu));
  await root.query('UPDATE orders SET deadline=UTC_TIMESTAMP()-INTERVAL 1 SECOND WHERE id=?',[a.id]);
  assert.equal((await detail(ayu,a.id)).status,'Dibatalkan');
  const id = await order();
  await ship(id);
  await root.query('UPDATE orders SET delivered_at=UTC_TIMESTAMP()-INTERVAL 49 HOUR WHERE id=?',[id]);
  await post(operator,id,'finish',{checked:true,reason:'Bukti tanda terima sesuai'});
  assert.equal((await detail(ayu,id)).status,'Selesai');
});
