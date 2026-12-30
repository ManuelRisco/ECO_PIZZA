import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const targetPath = path.resolve(__dirname, '../src/environments/environment.prod.ts');

const rawUrl = (
  process.env.NG_APP_API_URL ||
  process.env.API_URL ||
  process.env.BACKEND_URL ||
  ''
).trim();

if (!rawUrl) {
  console.log('[set-env] NG_APP_API_URL no definida; manteniendo src/environments/environment.prod.ts sin cambios.');
  process.exit(0);
}

const cleanBase = rawUrl.replace(/\/+$/, '');
const normalizedApiUrl = cleanBase.endsWith('/api') ? cleanBase : `${cleanBase}/api`;

const content = `export const environment = {\n  production: true,\n  apiUrl: ${JSON.stringify(normalizedApiUrl)}\n};\n`;

fs.writeFileSync(targetPath, content, 'utf8');
console.log(`[set-env] environment.prod.ts actualizado con apiUrl=${normalizedApiUrl}`);
