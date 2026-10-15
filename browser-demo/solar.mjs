// Approximate apparent solar time, based on NOAA General Solar Position Calculations.
// https://gml.noaa.gov/grad/solcalc/solareqns.PDF
export const SAMPLE = Object.freeze({latitude:35.9132, longitude:-79.0558});
export const DEFAULTS = Object.freeze({local:false, utc:false, home:false, mean:false, seconds:true, homeZone:'Asia/Shanghai',theme:'light',textSize:'standard'});
export function equationOfTime(date) {
  const y = date.getUTCFullYear();
  const days = (Date.UTC(y+1,0,1)-Date.UTC(y,0,1))/86400000;
  const day = Math.floor((date.getTime()-Date.UTC(y,0,1))/86400000)+1;
  const hour = date.getUTCHours()+date.getUTCMinutes()/60+date.getUTCSeconds()/3600;
  const g=2*Math.PI/days*(day-1+(hour-12)/24);
  return 229.18*(0.000075+0.001868*Math.cos(g)-0.032077*Math.sin(g)-0.014615*Math.cos(2*g)-0.040849*Math.sin(2*g));
}
export function solarTimes(date, longitude) {
  if (!Number.isFinite(date.getTime()) || !Number.isFinite(longitude) || longitude < -180 || longitude > 180) throw new RangeError('Invalid date or longitude');
  const eot=equationOfTime(date), longitudeMinutes=longitude*4;
  return {eot,longitudeMinutes,mean:new Date(date.getTime()+longitudeMinutes*60000),apparent:new Date(date.getTime()+(longitudeMinutes+eot)*60000)};
}
export function formatTime(date, zone='UTC', seconds=true) {
  return new Intl.DateTimeFormat('en-GB',{timeZone:zone,hour:'2-digit',minute:'2-digit',...(seconds?{second:'2-digit'}:{}),hourCycle:'h23'}).format(date);
}
export function formatDate(date,zone='UTC') {
  return new Intl.DateTimeFormat('en-US',{timeZone:zone,weekday:'short',month:'short',day:'numeric'}).format(date);
}
export function zoneLabel(date,zone) {
  return new Intl.DateTimeFormat('en-US',{timeZone:zone,timeZoneName:'short'}).formatToParts(date).find(p=>p.type==='timeZoneName').value;
}
export function offsetMinutes(date,zone) {
  const p=Object.fromEntries(new Intl.DateTimeFormat('en-GB',{timeZone:zone,year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',second:'2-digit',hourCycle:'h23'}).formatToParts(date).map(x=>[x.type,x.value]));
  return (Date.UTC(+p.year,+p.month-1,+p.day,+p.hour,+p.minute,+p.second)-Math.floor(date.getTime()/1000)*1000)/60000;
}
export function duration(minutes) {
  const total=Math.round(Math.abs(minutes)*60), h=Math.floor(total/3600),m=Math.floor(total%3600/60),s=total%60;
  return (minutes<0?'−':'+')+(h?`${h}h `:'')+`${m}m ${String(s).padStart(2,'0')}s`;
}
export function readPreferences(raw) {
  try {
    const p=JSON.parse(raw), result={...DEFAULTS};
    if(!p || typeof p!=='object') return result;
    for(const k of ['local','utc','home','mean','seconds']) if(typeof p[k]==='boolean') result[k]=p[k];
    if(typeof p.homeZone==='string') {
      try { new Intl.DateTimeFormat('en-US',{timeZone:p.homeZone}); result.homeZone=p.homeZone; } catch { /* Keep other valid choices. */ }
    }
    if(['light','dark','system'].includes(p.theme)) result.theme=p.theme;
    if(['standard','large'].includes(p.textSize)) result.textSize=p.textSize;
    return result;
  } catch { return {...DEFAULTS}; }
}
export function validCoordinates(latitude,longitude) {
  return Number.isFinite(latitude)&&latitude>=-90&&latitude<=90&&Number.isFinite(longitude)&&longitude>=-180&&longitude<=180;
}
export function zoneOffsetLabel(date,zone) {
  const offset=offsetMinutes(date,zone),absolute=Math.abs(offset);
  return `UTC${offset<0?'−':'+'}${String(Math.floor(absolute/60)).padStart(2,'0')}:${String(absolute%60).padStart(2,'0')}`;
}
export function calendarDayDifference(date,zone,referenceDate,referenceZone) {
  const day=d=>Object.fromEntries(d);
  const parts=(d,z)=>day(new Intl.DateTimeFormat('en-GB',{timeZone:z,year:'numeric',month:'numeric',day:'numeric'}).formatToParts(d).map(p=>[p.type,p.value]));
  const a=parts(date,zone),b=parts(referenceDate,referenceZone);
  return Math.round((Date.UTC(+a.year,+a.month-1,+a.day)-Date.UTC(+b.year,+b.month-1,+b.day))/86400000);
}
// The next local apparent-solar noon (upper meridian transit), not sunrise or maximum altitude.
// Solve UTC = apparent solar noon - longitude correction - equation of time.
export function nextSolarNoon(date,longitude) {
  const current=solarTimes(date,longitude).apparent;
  let target=Date.UTC(current.getUTCFullYear(),current.getUTCMonth(),current.getUTCDate(),12);
  function solve(value) {
    let instant=value-longitude*240000;
    for(let i=0;i<4;i++) instant=value-longitude*240000-equationOfTime(new Date(instant))*60000;
    return instant;
  }
  let instant=solve(target);
  if(instant<=date.getTime()) instant=solve(target+86400000);
  return new Date(instant);
}
