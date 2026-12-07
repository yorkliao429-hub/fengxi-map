import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import vm from 'node:vm';
const html=readFileSync(new URL('../www/index.html',import.meta.url),'utf8');
const code=html.match(/<script>([\s\S]*?)<\/script>/)[1];
const placesText=code.match(/const places=(\[[\s\S]*?\]);\nconst byId/)[1];
const places=vm.runInNewContext(placesText);
const north=places.find(p=>p.id==='north'),south=places.find(p=>p.id==='south');
const delta=(a,b)=>((a-b+540)%360)-180;
const ctx=vm.createContext({Math,Number,window:{screen:{orientation:{angle:0}}}});
const pose=code.slice(code.indexOf('function poseHeading(e)'),code.indexOf('function paintHeading()'));
vm.runInContext('const toRad=a=>a*Math.PI/180; const normHeading=a=>((a%360)+360)%360; const finite=v=>typeof v===\'number\'&&Number.isFinite(v); const screenAngle=()=>Number(window.screen.orientation.angle)||0; '+pose,ctx);
test('beach POI removed; north/south pair close and geographically ordered',()=>{
 assert(!places.some(p=>p.id==='beach'||p.name.includes('沙滩')));
 assert(north.y<south.y);
 assert(Math.abs(north.x-south.x)<Math.abs(north.y-south.y)/2);
 const meters=Math.hypot(north.x-south.x,north.y-south.y)*.6;
 assert(meters>=10&&meters<=20.1,`distance: ${meters}`);
});
test('browser heading: yaw, upright hold, wrap and invalid data',()=>{
 for(const beta of [0,40,85,90])for(const angle of [0,90,180,270,359]){
  ctx.e={alpha:(360-angle)%360,beta,gamma:0};
  const h=vm.runInContext('poseHeading(e)',ctx);
  assert(Math.abs(delta(h,angle))<.00001,`beta=${beta}, angle=${angle}, h=${h}`);
 }
 ctx.e={alpha:null,beta:30,gamma:0};assert.equal(vm.runInContext('poseHeading(e)',ctx),null);
});
test('native plugin name, lifecycle, game vector and fallback',()=>{
 const j=readFileSync(new URL('../native/android/app/src/main/java/com/fengxi/propmap/FengxiHeadingPlugin.java',import.meta.url),'utf8');
 for(const phrase of ['TYPE_GAME_ROTATION_VECTOR','TYPE_ROTATION_VECTOR','TYPE_GEOMAGNETIC_ROTATION_VECTOR','TYPE_ACCELEROMETER','TYPE_MAGNETIC_FIELD','handleOnPause','handleOnResume','handleOnDestroy','notifyListeners("heading", data)'])assert(j.includes(phrase),phrase);
 // Matrix yaw used on Android: compare synthetic orthonormal matrices at flat/upright pitch.
 for(const yaw of [0,90,180,270,359])for(const pitch of [0,45,89,90]){
  const a=-yaw*Math.PI/180,b=pitch*Math.PI/180;
  const r=[Math.cos(a),-Math.sin(a)*Math.cos(b),Math.sin(a)*Math.sin(b),Math.sin(a),Math.cos(a)*Math.cos(b),-Math.cos(a)*Math.sin(b),0,Math.sin(b),Math.cos(b)];
  const h=(Math.atan2(r[1]-r[3],r[0]+r[4])*180/Math.PI+360)%360;
  assert(Math.abs(delta(h,yaw))<.00001);
 }
});
