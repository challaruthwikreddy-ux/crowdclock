import { cp, mkdir, readFile, rm, writeFile } from 'node:fs/promises';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const projectRoot = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const outputDirectory = resolve(projectRoot, 'netlify-dist');
const frontendRoot = resolve(projectRoot, 'src/main/resources');
const backendUrl = (process.env.CROWD_API_BASE_URL || '').trim().replace(/\/+$/, '');

if (!backendUrl) {
  throw new Error('Set CROWD_API_BASE_URL to the deployed HTTPS Java API URL before building the Netlify site.');
}

const parsedBackendUrl = new URL(backendUrl);
if (parsedBackendUrl.protocol !== 'https:' || parsedBackendUrl.pathname !== '/') {
  throw new Error('CROWD_API_BASE_URL must be an HTTPS origin without a path, such as https://crowdclock-api.onrender.com.');
}

await rm(outputDirectory, { recursive: true, force: true });
await mkdir(outputDirectory, { recursive: true });
await cp(resolve(frontendRoot, 'templates/index.html'), resolve(outputDirectory, 'index.html'));
await cp(resolve(frontendRoot, 'static/css'), resolve(outputDirectory, 'css'), { recursive: true });
await cp(resolve(frontendRoot, 'static/js'), resolve(outputDirectory, 'js'), { recursive: true });
await writeFile(resolve(outputDirectory, 'config.js'), `window.CROWD_API_BASE_URL = ${JSON.stringify(backendUrl)};\n`, 'utf8');

const html = await readFile(resolve(outputDirectory, 'index.html'), 'utf8');
if (!html.includes('src="/config.js"')) throw new Error('The frontend is missing its API configuration script.');

console.log(`Prepared Netlify files in ${outputDirectory}`);
