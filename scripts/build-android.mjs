import { spawnSync } from 'node:child_process';
import { resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { existsSync } from 'node:fs';
const root = resolve(dirname(fileURLToPath(import.meta.url)),'..');
function run(cmd,args,cwd,shell=false){const r=spawnSync(cmd,args,{cwd,stdio:'inherit',shell});if(r.error)throw r.error;if(r.status!==0)process.exit(r.status||1);}
run(process.execPath,[resolve(root,'scripts/prepare-android.mjs')],root);
const win=process.platform==='win32';
run(win?'gradlew.bat':'./gradlew',['assembleDebug','--no-daemon'],resolve(root,'android'),win);
const apk=resolve(root,'android/app/build/outputs/apk/debug/app-debug.apk');
if(!existsSync(apk))throw new Error('Debug APK not produced');
console.log('APK: '+apk);
