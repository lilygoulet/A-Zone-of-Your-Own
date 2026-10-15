import test from 'node:test';
import assert from 'node:assert/strict';
import {solarTimes,offsetMinutes,readPreferences,formatTime,validCoordinates,nextSolarNoon,calendarDayDifference,zoneOffsetLabel} from './solar.mjs';

test('Chapel Hill October correction and longitude offset',()=>{
  const r=solarTimes(new Date('2026-10-12T16:00:00Z'),-79.0558);
  assert.ok(Math.abs(r.eot-13.71)<0.2);
  assert.ok(Math.abs(r.longitudeMinutes+316.2232)<0.0001);
});
test('Civil DST change leaves solar time continuous',()=>{
  const before=new Date('2026-03-08T06:59:00Z'),after=new Date('2026-03-08T07:01:00Z');
  assert.equal(offsetMinutes(before,'America/New_York'),-300);
  assert.equal(offsetMinutes(after,'America/New_York'),-240);
  const difference=solarTimes(after,-79).apparent-solarTimes(before,-79).apparent;
  assert.ok(Math.abs(difference-120000)<1000);
});
test('Fractional-hour zones are supported',()=>{
  const d=new Date('2026-10-12T16:00:00Z');
  assert.equal(offsetMinutes(d,'Asia/Kathmandu'),345);
  assert.equal(offsetMinutes(d,'Asia/Kolkata'),330);
});
test('Solar date rolls into the previous date at western longitude',()=>{
  const r=solarTimes(new Date('2026-10-12T01:00:00Z'),-79.0558);
  assert.equal(formatTime(r.mean),'19:43:46');
  assert.equal(r.mean.toISOString().slice(0,10),'2026-10-11');
});
test('Leap day works and invalid inputs are rejected',()=>{
  assert.ok(Number.isFinite(solarTimes(new Date('2028-02-29T12:00:00Z'),180).eot));
  assert.throws(()=>solarTimes(new Date(),181));
  assert.throws(()=>solarTimes(new Date('invalid'),0));
});
test('Malformed preferences recover and valid choices survive serialization',()=>{
  assert.equal(readPreferences('bad json').homeZone,'Asia/Shanghai');
  assert.equal(readPreferences('{"homeZone":"bad zone"}').homeZone,'Asia/Shanghai');
  assert.equal(readPreferences('{"utc":true,"seconds":false,"homeZone":"Asia/Kathmandu"}').homeZone,'Asia/Kathmandu');
  assert.equal(readPreferences('{"utc":true}').utc,true);
  assert.equal(readPreferences('{"seconds":false}').seconds,false);
  assert.equal(readPreferences('{"utc":true,"homeZone":"bad zone"}').utc,true);
  assert.equal(readPreferences('{"theme":"dark","textSize":"large"}').textSize,'large');
  assert.equal(readPreferences('{"theme":"bogus"}').theme,'light');
});
test('Manual coordinates validate boundaries and reject missing or out-of-range values',()=>{
  assert.ok(validCoordinates(-90,180));
  assert.ok(validCoordinates(90,-180));
  assert.ok(validCoordinates(0,0));
  assert.equal(validCoordinates(NaN,-79),false);
  assert.equal(validCoordinates(91,0),false);
  assert.equal(validCoordinates(35,-181),false);
});
test('Next solar noon is a future meridian transit across longitudes and date boundaries',()=>{
  for(const longitude of [-180,-79.0558,0,120,180]) {
    for(const instant of ['2026-10-12T01:00:00Z','2026-12-31T23:59:00Z','2028-02-29T12:00:00Z']) {
      const now=new Date(instant),noon=nextSolarNoon(now,longitude);
      assert.ok(noon>now);
      assert.ok(noon-now<25*3600000);
      const solar=solarTimes(noon,longitude).apparent;
      const timeOfDay=solar.getUTCHours()*3600000+solar.getUTCMinutes()*60000+solar.getUTCSeconds()*1000+solar.getUTCMilliseconds();
      assert.ok(Math.abs(timeOfDay-12*3600000)<=2);
    }
  }
});
test('Civil date differences and readable offsets handle tomorrow and fractional zones',()=>{
  const now=new Date('2026-10-15T01:00:00Z');
  assert.equal(calendarDayDifference(now,'Asia/Shanghai',now,'America/New_York'),1);
  assert.equal(zoneOffsetLabel(now,'Asia/Kathmandu'),'UTC+05:45');
  assert.equal(zoneOffsetLabel(now,'America/New_York'),'UTC−04:00');
});
