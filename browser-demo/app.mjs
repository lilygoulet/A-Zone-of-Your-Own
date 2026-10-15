import {
  SAMPLE, DEFAULTS, equationOfTime, solarTimes, nextSolarNoon, formatTime,
  formatDate, zoneLabel, zoneOffsetLabel, offsetMinutes, duration,
  readPreferences, validCoordinates, calendarDayDifference
} from './solar.mjs';

const $ = id => document.getElementById(id);
const KEY = 'zone-solar-demo.preferences.v1';
const EXAMPLE_KEY = 'zone-solar-demo.example-session';
const FOCUS_KEY = 'zone-solar-demo.focus-view';
const CLOCK_KEYS = ['local', 'utc', 'home', 'mean'];
const deviceZone = Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
const colorScheme = matchMedia('(prefers-color-scheme: dark)');
const city = zone => zone.split('/').at(-1).replaceAll('_', ' ');
let prefs = {...DEFAULTS}, position = null, screen = 'welcome', draft = null;
let locationReturn = 'welcome', clockReturn = 'today', watchId = null, locationRequest = 0;
let toastTimer, storageWorks = true, savedBefore = false, waitingForLocation = false;
let lastLocationError = '', pausedLocation = false, cardSignature = '';
try {
  const raw = localStorage.getItem(KEY);
  prefs = readPreferences(raw);
  savedBefore = raw !== null;
} catch { storageWorks = false; }

function mark(id) { $(id).classList.add('done'); }
function toast(text) {
  $('toast').textContent = text;
  $('toast').classList.add('visible');
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => $('toast').classList.remove('visible'), 3200);
}
function persist(message = 'Saved') {
  try {
    localStorage.setItem(KEY, JSON.stringify(prefs));
    storageWorks = true;
    $('autosave-status').textContent = message;
    return true;
  } catch {
    storageWorks = false;
    $('autosave-status').textContent = 'Storage unavailable · Session only';
    toast('Changes apply for this session. Browser storage is unavailable.');
    return false;
  }
}
function rememberExample(enabled) {
  try {
    if (enabled) sessionStorage.setItem(EXAMPLE_KEY, 'chapel-hill');
    else sessionStorage.removeItem(EXAMPLE_KEY);
  } catch { /* The app can still run without session storage. */ }
}
function applyDisplay() {
  const dark = prefs.theme === 'dark' || (prefs.theme === 'system' && colorScheme.matches);
  $('solar-app').classList.toggle('dark', dark);
  $('solar-app').classList.toggle('large-text', prefs.textSize === 'large');
  $('pref-seconds').checked = prefs.seconds;
  $('pref-theme').value = prefs.theme;
  $('pref-text-size').value = prefs.textSize;
}
function show(next) {
  screen = next;
  for (const id of ['welcome', 'today', 'location', 'clock-settings', 'preferences']) $(id).hidden = id !== next;
  const titles = {welcome:'Solar Time', today:'Solar Time', location:'Your location', 'clock-settings':'Clock settings', preferences:'Preferences'};
  $('screen-title').textContent = titles[next];
  $('header-back').hidden = !['location', 'clock-settings'].includes(next);
  $('header-back').setAttribute('aria-label', next === 'location' ? 'Back from location' : 'Back from clock settings');
  $('settings-open').hidden = next !== 'today';
  $('clock-actions').hidden = next !== 'clock-settings';
  $('app-nav').hidden = !position;
  const onPreferences = next === 'preferences' || (next === 'location' && locationReturn === 'preferences') || (next === 'clock-settings' && clockReturn === 'preferences');
  $('today-nav').classList.toggle('active', !onPreferences);
  $('preferences-nav').classList.toggle('active', onPreferences);
  $('today-nav').setAttribute('aria-current', !onPreferences ? 'page' : 'false');
  $('preferences-nav').setAttribute('aria-current', onPreferences ? 'page' : 'false');
  document.querySelector('.app-scroll').scrollTop = 0;
  tick();
}
function placeName() {
  return position?.kind === 'sample' ? 'Chapel Hill · Example' : position?.kind === 'manual' ? position.label : 'Your device location';
}
function fixDescription() {
  if (!position) return 'Choose a location to start.';
  if (position.kind === 'sample') return 'Sample coordinates';
  if (position.kind === 'manual') return 'Manual coordinates';
  const age = Math.max(0, Math.floor((Date.now() - position.timestamp) / 1000));
  const state = age > 120 ? 'Stale / last known' : pausedLocation ? 'Updates paused' : lastLocationError ? 'Last known location' : 'Last device fix';
  return state + ' · ' + age + 's ago · accuracy ±' + Math.round(position.accuracy) + ' m';
}
function openLocation(manual = false) {
  locationReturn = screen === 'preferences' ? 'preferences' : position ? 'today' : 'welcome';
  $('manual-error').textContent = '';
  $('manual-location').open = manual;
  if (position?.kind === 'manual') {
    const form = $('location-form');
    form.elements.place.value = position.label;
    form.elements.latitude.value = position.latitude;
    form.elements.longitude.value = position.longitude;
  }
  show('location');
}
function stopLocation() {
  locationRequest++;
  if (watchId !== null) navigator.geolocation.clearWatch(watchId);
  watchId = null;
  waitingForLocation = false;
  for (const id of ['locate', 'location-device', 'refresh-location']) $(id).disabled = false;
  $('cancel-location').hidden = true;
}
function locationFeedback(message, error = false) {
  $('location-feedback').hidden = !message;
  $('location-message').textContent = message;
  $('location-feedback').classList.toggle('is-error', error);
}
function useSample(restoring = false) {
  stopLocation();
  pausedLocation = false;
  lastLocationError = '';
  position = {...SAMPLE, kind:'sample'};
  rememberExample(true);
  locationFeedback('');
  mark('step-location'); mark('step-clock');
  show('today');
}
function useDevice(resuming = false) {
  if (!resuming && screen !== 'location') openLocation();
  if (!navigator.geolocation) {
    locationFeedback('This browser cannot provide location. Choose the Chapel Hill example or enter coordinates.', true);
    return;
  }
  stopLocation();
  const request = locationRequest;
  waitingForLocation = true;
  pausedLocation = false;
  locationFeedback('Finding your location… If prompted, choose whether to allow location access.');
  for (const id of ['locate', 'location-device', 'refresh-location']) $(id).disabled = true;
  $('cancel-location').hidden = false;
  watchId = navigator.geolocation.watchPosition(fix => {
    if (request !== locationRequest) return;
    waitingForLocation = false;
    lastLocationError = '';
    position = {latitude:fix.coords.latitude, longitude:fix.coords.longitude, accuracy:fix.coords.accuracy, timestamp:fix.timestamp, kind:'device'};
    rememberExample(false);
    for (const id of ['locate', 'location-device', 'refresh-location']) $(id).disabled = false;
    $('cancel-location').hidden = true;
    locationFeedback('');
    mark('step-location'); mark('step-clock');
    if (screen === 'location' && !resuming) {
      show('today');
      toast('Location updated.');
    } else tick();
  }, err => {
    if (request !== locationRequest) return;
    lastLocationError = err.code === 1
      ? 'Location permission was denied. You can enable it in browser site settings, try the example, or enter coordinates.'
      : err.code === 3
        ? 'No location fix arrived in time. Retry device location, use the example, or enter coordinates.'
        : 'Your device could not provide a location. Retry, use the example, or enter coordinates.';
    stopLocation();
    locationFeedback(lastLocationError, true);
    if (screen !== 'location') toast('Location updates unavailable. Check your location source for details.');
    tick();
  }, {enableHighAccuracy:false, timeout:15000, maximumAge:60000});
}
function cancelClockSettings() {
  const changed = !!draft && (CLOCK_KEYS.some(k => draft[k] !== prefs[k]) || draft.homeZone !== prefs.homeZone);
  draft = null;
  show(clockReturn);
  if (changed) toast('Unsaved clock changes discarded.');
}
function openClockSettings() {
  if (!position) return;
  clockReturn = screen === 'preferences' ? 'preferences' : 'today';
  draft = {...prefs};
  const form = $('clock-form');
  for (const k of CLOCK_KEYS) form.elements[k].checked = draft[k];
  $('zone-search').value = '';
  $('local-zone').textContent = city(deviceZone) + ' · ' + zoneLabel(new Date(),deviceZone);
  $('storage-status').textContent = storageWorks ? '' : 'Storage unavailable. Changes apply for this session only.';
  mark('step-settings');
  if (savedBefore) {
    mark('step-reopen');
    $('persistence').textContent = 'Saved settings restored.';
  }
  updateDraft();
  show('clock-settings');
}
const favoriteZones = ['Asia/Shanghai','America/New_York','Europe/London','America/Los_Angeles','Asia/Tokyo','Asia/Kolkata','Asia/Kathmandu','Australia/Sydney','UTC'];
const aliases = {'Asia/Shanghai':'beijing china shanghai','Asia/Kolkata':'india delhi mumbai kolkata calcutta','Asia/Calcutta':'india delhi mumbai kolkata calcutta','Asia/Kathmandu':'nepal kathmandu katmandu','Asia/Katmandu':'nepal kathmandu katmandu','America/New_York':'chapel hill north carolina eastern new york','Europe/London':'united kingdom uk london','Asia/Tokyo':'japan tokyo'};
let allZones = favoriteZones;
try { allZones = [...new Set([...favoriteZones, ...Intl.supportedValuesOf('timeZone')])]; } catch { /* Curated zones work in older browsers. */ }
function renderZones() {
  const query = $('zone-search').value.trim().toLowerCase();
  const candidates = query ? allZones : [...new Set([draft.homeZone, ...favoriteZones])];
  const matches = candidates.filter(zone => (zone.replaceAll('_', ' ').toLowerCase() + ' ' + (aliases[zone] || '')).includes(query)).slice(0,8);
  $('zone-results').replaceChildren();
  $('zone-empty').hidden = !!matches.length;
  const now = new Date();
  for (const zone of matches) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'zone-result' + (zone === draft.homeZone ? ' selected' : '');
    button.setAttribute('aria-pressed', String(zone === draft.homeZone));
    button.setAttribute('aria-label', 'Choose ' + city(zone) + ' · ' + zone);
    const label = document.createElement('span');
    const name = document.createElement('strong'); name.textContent = city(zone);
    const detail = document.createElement('small'); detail.textContent = zone;
    label.append(name, detail);
    const time = document.createElement('time'); time.className = 'zone-time'; time.dataset.zone = zone; time.textContent = formatTime(now,zone,false);
    const selected = document.createElement('span'); selected.className='zone-check'; selected.textContent=zone === draft.homeZone ? '✓' : '';
    button.append(label, time, selected);
    button.addEventListener('click', () => {
      draft.homeZone = zone;
      $('home-setting-subtitle').textContent = city(zone);
      $('selected-home-name').textContent = city(zone);
      renderZones();
      updateDraft(false);
    });
    $('zone-results').append(button);
  }
}
function updateDraft(render = true) {
  const form = $('clock-form');
  for (const k of CLOCK_KEYS) draft[k] = form.elements[k].checked;
  const count = CLOCK_KEYS.filter(k => draft[k]).length;
  $('clock-count').textContent = count + ' / 4';
  $('home-picker').hidden = !draft.home;
  $('home-setting-subtitle').textContent = draft.home ? city(draft.homeZone) : 'Select a time zone';
  $('selected-home-name').textContent = city(draft.homeZone);
  const dirty = CLOCK_KEYS.some(k => draft[k] !== prefs[k]) || draft.homeZone !== prefs.homeZone;
  $('draft-status').textContent = dirty ? 'Unsaved changes' : '';
  if (render) renderZones();
  tick();
}
function openPreferences() {
  if (!position) return;
  applyDisplay();
  $('autosave-status').textContent = storageWorks ? 'Saved automatically' : 'Storage unavailable · Session only';
  mark('step-preferences');
  show('preferences');
}
function dayLabel(date, zone, now = new Date()) {
  const difference = calendarDayDifference(date, zone, now, deviceZone);
  return (difference === 1 ? 'Tomorrow · ' : difference === -1 ? 'Yesterday · ' : difference > 1 ? '+' + difference + ' days · ' : difference < -1 ? difference + ' days · ' : '') + formatDate(date, zone);
}
function renderCards(now, solar) {
  const definitions = [];
  if (prefs.local) definitions.push({id:'local',label:'Local time',date:now,zone:deviceZone,note:city(deviceZone)+' · '+zoneLabel(now,deviceZone)});
  if (prefs.utc) definitions.push({id:'utc',label:'UTC',date:now,zone:'UTC',note:'Coordinated Universal Time'});
  if (prefs.home) definitions.push({id:'home',label:'Home · '+city(prefs.homeZone),date:now,zone:prefs.homeZone,note:zoneLabel(now,prefs.homeZone)+' · '+zoneOffsetLabel(now,prefs.homeZone)});
  if (prefs.mean) definitions.push({id:'mean',label:'Mean solar',date:solar.mean,zone:'UTC',note:'UTC '+duration(solar.longitudeMinutes)});
  const signature = definitions.map(d => d.id).join('|');
  if (cardSignature !== signature || $('clocks').children.length !== definitions.length) {
    cardSignature = signature;
    $('clocks').replaceChildren();
    for (const d of definitions) {
      const card=document.createElement('div'); card.className='clock-card'; card.dataset.clock=d.id;
      const label=document.createElement('span'); label.className='label';
      const time=document.createElement('time');
      const note=document.createElement('small'); note.className='clock-note';
      const day=document.createElement('small'); day.className='clock-date';
      card.append(label,time,note,day); $('clocks').append(card);
    }
  }
  for (const d of definitions) {
    const card=$('clocks').querySelector('[data-clock="'+d.id+'"]');
    card.querySelector('.label').textContent=d.label;
    card.querySelector('time').textContent=formatTime(d.date,d.zone,prefs.seconds);
    card.querySelector('.clock-note').textContent=d.note;
    const dateLine=card.querySelector('.clock-date');
    dateLine.textContent=dayLabel(d.date,d.zone,now);
    dateLine.hidden=calendarDayDifference(d.date,d.zone,now,deviceZone)===0;
  }
  $('empty-clocks').hidden = !!definitions.length;
  $('customize').textContent = 'Edit';
  $('customize').hidden = !definitions.length;
  $('preference-clock-count').textContent = definitions.length ? definitions.length+' selected' : 'Choose clocks to compare';
}
function tick() {
  const now = new Date();
  $('system-time').textContent = formatTime(now, deviceZone, false);
  if (draft && screen === 'clock-settings') {
    $('home-preview').textContent = formatTime(now,draft.homeZone,false);
    $('selected-home-zone').textContent = zoneOffsetLabel(now,draft.homeZone)+' · '+dayLabel(now,draft.homeZone,now);
    for (const t of document.querySelectorAll('.zone-time')) t.textContent=formatTime(now,t.dataset.zone,false);
  }
  if (!position) return;
  const solar=solarTimes(now,position.longitude), civilOffset=offsetMinutes(now,deviceZone);
  const delta=solar.longitudeMinutes+solar.eot-civilOffset;
  $('today-date').textContent=formatDate(now,deviceZone);
  const source=position.kind==='sample'?'Example location':position.kind==='manual'?'Manual location':Date.now()-position.timestamp>120000?'Stale location':'Device location';
  $('source').textContent=source+' ›';
  $('source').classList.toggle('stale',position.kind==='device' && (Date.now()-position.timestamp>120000 || !!lastLocationError));
  $('solar-time').textContent=formatTime(solar.apparent,'UTC',prefs.seconds);
  $('solar-date').textContent=dayLabel(solar.apparent,'UTC',now);
  $('solar-date').hidden=calendarDayDifference(solar.apparent,'UTC',now,deviceZone)===0;
  $('location-name').textContent=placeName();
  $('coordinates').textContent=position.latitude.toFixed(5)+', '+position.longitude.toFixed(5);
  const seconds=solar.apparent.getUTCHours()*3600+solar.apparent.getUTCMinutes()*60+solar.apparent.getUTCSeconds();
  $('day-marker').style.left=Math.max(2,Math.min(98,seconds/864)).toFixed(2)+'%';
  $('difference').textContent=duration(Math.abs(delta)).replace(/^\+/,'')+' '+(delta<0?'behind':'ahead of')+' '+zoneLabel(now,deviceZone)+' ↗';
  $('location-status').textContent=fixDescription();
  $('location-status').hidden=position.kind!=='device';
  const noon=nextSolarNoon(now,position.longitude);
  const noonDay=calendarDayDifference(noon,deviceZone,now,deviceZone);
  $('solar-noon').textContent=formatTime(noon,deviceZone,false)+' '+zoneLabel(noon,deviceZone)+' · '+(noonDay===0?'Today':noonDay===1?'Tomorrow':formatDate(noon,deviceZone));
  $('calc-utc').textContent=formatTime(now);
  $('calc-longitude').textContent=duration(solar.longitudeMinutes);
  $('calc-eot').textContent=duration(solar.eot);
  const weekChange=solar.eot-equationOfTime(new Date(now.getTime()-7*86400000));
  $('season-note').textContent='The correction is '+duration(Math.abs(weekChange)).replace(/^\+/,'')+' '+(weekChange>=0?'larger':'smaller')+' than a week ago. Longitude stays the same.';
  $('civil-explanation').textContent='Local time: '+city(deviceZone)+' ('+zoneOffsetLabel(now,deviceZone)+'). Solar time does not follow daylight saving time.';
  renderCards(now,solar);
  $('location-current').hidden=false;
  $('current-place').textContent=placeName();
  $('current-coordinates').textContent=$('coordinates').textContent;
  $('current-fix').textContent=fixDescription()+(lastLocationError ? ' · Updates unavailable.' : '');
  $('refresh-location').hidden=position.kind!=='device';
  $('preference-place').textContent=placeName();
  $('preference-source').textContent=source;
}
function setFlow(n) {
  for (const k of [1,2]) {
    $('guide'+k).hidden=k!==n;
    $('flow'+k).classList.toggle('active',k===n);
    $('flow'+k).setAttribute('aria-pressed',String(k===n));
  }
}
$('sample').addEventListener('click',()=>useSample());
$('location-sample').addEventListener('click',()=>useSample());
$('locate').addEventListener('click',()=>useDevice());
$('location-device').addEventListener('click',()=>useDevice());
$('refresh-location').addEventListener('click',()=>useDevice());
$('cancel-location').addEventListener('click',()=>{stopLocation();locationFeedback('Location request canceled. Choose another source or retry.');});
$('manual-start').addEventListener('click',()=>openLocation(true));
$('source').addEventListener('click',()=>openLocation());
$('manage-location').addEventListener('click',()=>openLocation());
$('location-form').addEventListener('submit',event=>{
  event.preventDefault();
  const form=event.currentTarget;
  const latitude=form.elements.latitude.valueAsNumber,longitude=form.elements.longitude.valueAsNumber;
  if (!validCoordinates(latitude,longitude)) {
    $('manual-error').textContent='Enter a latitude from −90 to 90 and a longitude from −180 to 180.';
    const invalid=!Number.isFinite(latitude)||latitude < -90||latitude>90 ? form.elements.latitude : form.elements.longitude;
    invalid.setAttribute('aria-invalid','true'); invalid.focus(); return;
  }
  form.elements.latitude.removeAttribute('aria-invalid');form.elements.longitude.removeAttribute('aria-invalid');
  $('manual-error').textContent='';
  stopLocation();pausedLocation=false;lastLocationError='';
  position={latitude,longitude,label:form.elements.place.value.trim()||'Custom location',kind:'manual'};
  rememberExample(false);locationFeedback('');mark('step-location');mark('step-clock');show('today');toast('Location updated.');
});
for (const id of ['settings-open','customize','empty-clocks','preferences-clocks']) $(id).addEventListener('click',openClockSettings);
$('clock-form').addEventListener('change',()=>updateDraft());
$('zone-search').addEventListener('input',renderZones);
$('clock-form').addEventListener('submit',event=>{
  event.preventDefault();
  for (const k of CLOCK_KEYS) prefs[k]=draft[k];
  prefs.homeZone=draft.homeZone;draft=null;
  const saved=persist();mark('step-save');if(CLOCK_KEYS.some(k=>prefs[k]))mark('step-compare');
  show('today');toast(saved?'Clocks saved.':'Clocks updated for this session.');
});
$('clock-cancel').addEventListener('click',cancelClockSettings);
$('header-back').addEventListener('click',()=>{
  if(screen==='clock-settings')cancelClockSettings();
  else {if(waitingForLocation){stopLocation();locationFeedback('');}show(locationReturn);}
});
$('today-nav').addEventListener('click',()=>{if(screen==='clock-settings')draft=null;show('today');});
$('preferences-nav').addEventListener('click',()=>{if(screen==='clock-settings')draft=null;openPreferences();});
$('difference').addEventListener('click',()=>{
  $('calculation').open=true;
  const viewport=document.querySelector('.app-scroll');
  viewport.scrollTop+=$('calculation').getBoundingClientRect().top-viewport.getBoundingClientRect().top;
});
$('calculation').addEventListener('toggle',()=>{if($('calculation').open)mark('step-explain');});
$('pref-seconds').addEventListener('change',event=>{prefs.seconds=event.target.checked;persist();tick();});
$('pref-theme').addEventListener('change',event=>{prefs.theme=event.target.value;applyDisplay();persist();});
$('pref-text-size').addEventListener('change',event=>{prefs.textSize=event.target.value;applyDisplay();persist();});
colorScheme.addEventListener('change',applyDisplay);
$('reset-preferences').addEventListener('click',()=>$('reset-dialog').showModal());
$('confirm-reset-preferences').addEventListener('click',()=>{
  prefs={...DEFAULTS};draft=null;persist('Defaults restored');applyDisplay();$('reset-dialog').close();tick();toast('Defaults restored.');
});
$('flow1').addEventListener('click',()=>setFlow(1));$('flow2').addEventListener('click',()=>setFlow(2));
$('reopen').addEventListener('click',()=>location.reload());
$('present').addEventListener('click',()=>{
  const enabled=document.body.classList.toggle('focus');
  $('present').textContent=enabled?'Show demo guide':'Focus view';
  try{sessionStorage.setItem(FOCUS_KEY,String(enabled));}catch{}
});
$('reset').addEventListener('click',()=>{
  stopLocation();rememberExample(false);
  try{localStorage.removeItem(KEY);}catch{}
  prefs={...DEFAULTS};savedBefore=false;position=null;draft=null;cardSignature='';lastLocationError='';pausedLocation=false;
  for(const li of document.querySelectorAll('.guide-panel li'))li.classList.remove('done');
  $('persistence').textContent='';$('manual-error').textContent='';$('location-current').hidden=true;
  $('location-form').reset();$('calculation').open=false;locationFeedback('');applyDisplay();setFlow(1);show('welcome');toast('Rehearsal reset.');
});
document.addEventListener('visibilitychange',()=>{
  if(document.hidden){
    if(watchId!==null){
      const wasWaiting=waitingForLocation;
      pausedLocation=position?.kind==='device';
      stopLocation();
      if(wasWaiting)locationFeedback('Location request paused while you were away. Retry when ready.');
    }
  }
  else{
    tick();
    // Resume only when the browser still reports existing permission. Never prompt automatically.
    if(pausedLocation && position?.kind==='device' && navigator.permissions){
      navigator.permissions.query({name:'geolocation'}).then(result=>{
        if(result.state==='granted' && !document.hidden && position?.kind==='device')useDevice(true);
      }).catch(()=>{});
    }
  }
});
window.addEventListener('pagehide',stopLocation);
applyDisplay();
try{
  if(sessionStorage.getItem(FOCUS_KEY)==='true'){
    document.body.classList.add('focus');
    $('present').textContent='Show demo guide';
  }
}catch{}
if(savedBefore)$('persistence').textContent='Saved settings restored.';
let restoreExample=false;
try{restoreExample=sessionStorage.getItem(EXAMPLE_KEY)==='chapel-hill';}catch{}
if(restoreExample)useSample(true);else show('welcome');
setInterval(tick,1000);
