import { resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { existsSync, readFileSync, writeFileSync, cpSync, chmodSync } from 'node:fs';
import { spawnSync } from 'node:child_process';
import assert from 'node:assert/strict';
const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
process.chdir(root);
const pkg = JSON.parse(readFileSync('package.json','utf8'));
const cfg = JSON.parse(readFileSync('capacitor.config.json','utf8'));
const cliPkgPath = resolve(root,'node_modules/@capacitor/cli/package.json');
if (!existsSync(cliPkgPath)) throw new Error('请先执行 npm install（已存在 package-lock.json 时使用 npm ci）');
const cliPkg = JSON.parse(readFileSync(cliPkgPath,'utf8'));
const cliBin = resolve(dirname(cliPkgPath), typeof cliPkg.bin === 'string' ? cliPkg.bin : cliPkg.bin.cap);
function run(args) {
  const r = spawnSync(process.execPath, args, {cwd:root,stdio:'inherit'});
  if (r.error) throw r.error;
  if (r.status !== 0) process.exit(r.status || 1);
}
run([resolve(root,'scripts/verify-web.mjs')]);
if (!existsSync('android')) run([cliBin,'add','android']);
if (!existsSync('android/app/build.gradle') || !existsSync('android/gradlew')) {
  throw new Error('android/ 不完整；请删除生成目录 android/，再执行 npm run android:prepare。源码在 native/android/ 中。');
}
const buildPath = resolve(root,'android/app/build.gradle');
let gradle = readFileSync(buildPath,'utf8');
assert(gradle.includes(`namespace "${cfg.appId}"`) || gradle.includes(`namespace '${cfg.appId}'`), 'Unexpected Gradle namespace');
assert(gradle.includes(`applicationId "${cfg.appId}"`) || gradle.includes(`applicationId '${cfg.appId}'`), 'Unexpected applicationId');
// Copy our source-controlled native files over the pinned Capacitor template.
cpSync(resolve(root,'native/android'),resolve(root,'android'),{recursive:true,force:true});
// Keep APK version in sync with package.json. 1.3.0 -> 10300; 1.3.1 -> 10301.
const [major,minor,patch] = pkg.version.split('.').map(Number);
const versionCode = major*10000+minor*100+patch;
assert(Number.isInteger(versionCode)&&versionCode>0&&minor<100&&patch<100);
assert(/\bversionCode\s+\d+/.test(gradle)&&/\bversionName\s+["'][^"']+["']/.test(gradle));
gradle = gradle.replace(/\bversionCode\s+\d+/,`versionCode ${versionCode}`).replace(/\bversionName\s+["'][^"']+["']/,`versionName "${pkg.version}"`);
writeFileSync(buildPath,gradle);
if (process.platform!=='win32') chmodSync('android/gradlew',0o755);
run([cliBin,'sync','android']);
const publicDir = resolve(root,'android/app/src/main/assets/public');
const original = readFileSync(resolve(root,cfg.webDir,'index.html'));
assert(original.equals(readFileSync(resolve(publicDir,'index.html'))), 'Packaged web asset differs from source');
const synced = JSON.parse(readFileSync(resolve(root,'android/app/src/main/assets/capacitor.config.json'),'utf8'));
assert(!synced.server?.url, 'Synced config contains remote URL');
assert(existsSync(resolve(root,'android/app/src/main/java',cfg.appId.replaceAll('.','/'),'FengxiHeadingPlugin.java')));
console.log('PASS: generated Android platform, native overlay, synced assets and version');
