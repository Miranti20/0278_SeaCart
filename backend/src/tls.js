import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import { join, dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { homedir } from 'node:os';
import { randomBytes, X509Certificate } from 'node:crypto';
import { execFileSync } from 'node:child_process';

export const local = join(process.env.LOCALAPPDATA || join(homedir(),'.local','share'), 'SeaCart0278');
const here = dirname(fileURLToPath(import.meta.url));
const pem = resolve(here,'../../android/app/src/debug/res/raw/seacart_local.pem');
const folder = join(local,'https');
const pass = join(folder,'password');
const key = join(folder,'localhost.p12');

export function prepareTLS() {
  mkdirSync(folder,{recursive:true,mode:0o700});
  mkdirSync(dirname(pem),{recursive:true});
  if (!existsSync(pass)) writeFileSync(pass,randomBytes(32).toString('hex'),{mode:0o600,flag:'wx'});
  const passphrase = readFileSync(pass,'utf8').trim();
  const program = process.platform === 'win32' ? 'keytool.exe' : 'keytool';
  const tool = [process.env.JAVA_HOME, join(process.env.ProgramFiles || 'C:/Program Files','Android','Android Studio','jbr')]
    .filter(Boolean).map(base => join(base,'bin',program)).find(existsSync) || program;
  const run = (...args) => execFileSync(tool,[...args,'-alias','seacart','-keystore',key,
    '-storetype','PKCS12','-storepass:env','SC_STORE_PASS'],{env:{...process.env,SC_STORE_PASS:passphrase},windowsHide:true});
  if (!existsSync(key)) {
    run('-genkeypair','-keyalg','RSA','-keysize','2048','-validity','730','-dname','CN=SeaCart Local',
        '-ext','SAN=IP:10.0.2.2,IP:127.0.0.1,DNS:localhost','-ext','EKU=serverAuth');
  }
  const cert = new X509Certificate(run('-exportcert'));
  if (Date.parse(cert.validTo) <= Date.now()) throw Error('Sertifikat lokal kedaluwarsa. Lihat README untuk memperbaruinya.');
  if (!existsSync(pem) || readFileSync(pem,'utf8') !== cert.toString()) writeFileSync(pem,cert.toString());
  return {pfx:readFileSync(key),passphrase,minVersion:'TLSv1.2'};
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) prepareTLS();
