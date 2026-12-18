// Pure JavaScript, no network or runtime dependencies.
// Approximate solar calculation, not an official Kemenag timetable.
const CITIES = [
  {name:'Purbalingga',lat:-7.39,lon:109.36,tz:7,zone:'WIB'},
  {name:'Purwokerto',lat:-7.43,lon:109.25,tz:7,zone:'WIB'},
  {name:'Yogyakarta',lat:-7.80,lon:110.37,tz:7,zone:'WIB'},
  {name:'Semarang',lat:-6.97,lon:110.42,tz:7,zone:'WIB'},
  {name:'Jakarta',lat:-6.18,lon:106.83,tz:7,zone:'WIB'},
  {name:'Surabaya',lat:-7.26,lon:112.75,tz:7,zone:'WIB'},
  {name:'Denpasar',lat:-8.65,lon:115.22,tz:8,zone:'WITA'},
  {name:'Makassar',lat:-5.15,lon:119.43,tz:8,zone:'WITA'},
  {name:'Jayapura',lat:-2.53,lon:140.72,tz:9,zone:'WIT'}
];
const NAMES=['Subuh','Zuhur','Asar','Maghrib','Isya'];
const DAY=86400000, MIN=60000, DEG=Math.PI/180;
function pad(n){return ('0'+n).slice(-2)}
function hhmm(min){return pad(Math.floor(min/60))+':'+pad(min%60)}
function civilDay(epoch,city){return new Date(epoch+city.tz*3600000).toISOString().slice(0,10)}
function addDay(day,delta){return new Date(Date.parse(day+'T00:00:00Z')+delta*DAY).toISOString().slice(0,10)}
function solar(epoch){
  // Solar apparent longitude/declination; Julian centuries from J2000.
  const T=(epoch/DAY+2440587.5-2451545)/36525;
  const L=(280.46646+T*(36000.76983+T*.0003032))%360;
  const M=(357.52911+T*(35999.05029-.0001537*T))*DEG;
  const e=.016708634-T*(.000042037+.0000001267*T);
  const C=Math.sin(M)*(1.914602-T*(.004817+.000014*T))+
          Math.sin(2*M)*(.019993-.000101*T)+Math.sin(3*M)*.000289;
  const omega=(125.04-1934.136*T)*DEG;
  const lambda=(L+C-.00569-.00478*Math.sin(omega))*DEG;
  const ob=(23+(26+(21.448-T*(46.815+T*(.00059-T*.001813)))/60)/60+.00256*Math.cos(omega))*DEG;
  const decl=Math.asin(Math.sin(ob)*Math.sin(lambda));
  const y=Math.tan(ob/2)**2, lr=L*DEG;
  const eq=4/DEG*(y*Math.sin(2*lr)-2*e*Math.sin(M)+4*e*y*Math.sin(M)*Math.cos(2*lr)-.5*y*y*Math.sin(4*lr)-1.25*e*e*Math.sin(2*M));
  return {decl,eq};
}
function localMidnight(day,city){return Date.parse(day+'T00:00:00Z')-city.tz*3600000}
function schedule(day,city,correction){
  const mid=localMidnight(day,city), sol=solar(mid+12*3600000), lat=city.lat*DEG;
  const noon=720-4*city.lon-sol.eq+city.tz*60;
  function offset(alt){
    const v=(Math.sin(alt*DEG)-Math.sin(lat)*Math.sin(sol.decl))/(Math.cos(lat)*Math.cos(sol.decl));
    if(v < -1 || v > 1) throw Error('Sudut matahari tidak tersedia');
    return Math.acos(v)/DEG*4;
  }
  const asrAltitude=Math.atan(1/(1+Math.tan(Math.abs(lat-sol.decl))))/DEG;
  const raw=[noon-offset(-20),noon,noon+offset(asrAltitude),noon+offset(-.833),noon+offset(-18)];
  const adjustment=Number(correction)||0;
  return raw.map((x,i)=>{
    const minute=Math.ceil(x)+2+adjustment;
    if(minute<0||minute>=1440)throw Error('Waktu di luar hari lokal');
    return {name:NAMES[i],minute,time:hhmm(minute),epoch:mid+minute*MIN,day};
  });
}
function snapshot(epoch,city,correction){
  const day=civilDay(epoch,city), today=schedule(day,city,correction);
  let next=today.find(x=>x.epoch>epoch);
  if(!next)next=schedule(addDay(day,1),city,correction)[0];
  const sec=Math.max(0,Math.ceil((next.epoch-epoch)/1000));
  return {day,today,next,seconds:sec,countdown:pad(Math.floor(sec/3600))+':'+pad(Math.floor(sec/60)%60)+':'+pad(sec%60),
    tomorrow:next.day!==day};
}
function safeAlarm(epoch,now){
  // system.alarm takes watch-local clock (not selected city time).
  // Only submit future alarms within 24h; never silently set a daily repeat.
  if(epoch<=now||epoch-now>=DAY)throw Error('Alarm harus dalam 24 jam berikutnya');
  const at=new Date(epoch);
  return {hour:at.getHours(),minute:at.getMinutes()};
}
function upcomingAlarms(now,city,correction){
  const day=civilDay(now,city);
  return schedule(day,city,correction).concat(schedule(addDay(day,1),city,correction))
    .filter(x=>x.epoch-now>=60000&&x.epoch-now<DAY).slice(0,5);
}
function extraTimes(day,city,correction){
  const s=schedule(day,city,correction);
  const mid=localMidnight(day,city),sol=solar(mid+12*3600000),lat=city.lat*DEG;
  const noon=720-4*city.lon-sol.eq+city.tz*60;
  const v=(Math.sin(-.833*DEG)-Math.sin(lat)*Math.sin(sol.decl))/(Math.cos(lat)*Math.cos(sol.decl));
  if(v < -1 || v > 1)throw Error('Syuruq tidak tersedia');
  const minute=Math.floor(noon-Math.acos(v)/DEG*4)+Number(correction||0);
  const imsak=s[0].minute-10;
  return [{name:'Imsak',time:hhmm(imsak),minute:imsak},s[0],{name:'Syuruq',time:hhmm(minute),minute},...s.slice(1)];
}
export { extraTimes,CITIES, NAMES, civilDay, addDay, schedule, snapshot, safeAlarm, upcomingAlarms };
