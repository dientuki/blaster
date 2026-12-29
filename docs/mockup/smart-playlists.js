const paths = {
  x: '<path d="M6 6l12 12M18 6L6 18"/>',
  back: '<path d="M15 5l-7 7 7 7"/>',
  next: '<path d="M9 5l7 7-7 7"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  minus: '<path d="M5 12h14"/>',
  check: '<path d="M5 12l5 5 9-10"/>',
  import: '<path d="M12 16V4M7 9l5-5 5 5M4 15v5h16v-5"/>',
  share: '<circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><path d="M8.6,10.5 l6.8,-4 M8.6,13.5 l6.8,4"/>',
  dots: '<path d="M12 5h.01M12 12h.01M12 19h.01" stroke-width="3"/>',
  smart: '<path d="M12 5A2.700 2.700 0 0 0 6.800 5.200 2.800 2.800 0 0 0 3.600 9.600 2.700 2.700 0 0 0 3.600 14.800 2.700 2.700 0 0 0 6.600 19 2.800 2.800 0 0 0 12 19zM12 5a2.700 2.700 0 0 1 5.200.2 2.800 2.800 0 0 1 3.200 4.400 2.700 2.700 0 0 1 0 5.200 2.700 2.700 0 0 1-3 4.200A2.800 2.800 0 0 1 12 19M7 12a2.500 2.500 0 0 0 2-2.500M17 12a2.500 2.500 0 0 1-2-2.500"/>',
  hand: '<path d="M18 11V6a2 2 0 0 0-4 0v4V4a2 2 0 0 0-4 0v6.500V6a2 2 0 0 0-4 0v8M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.800 0-4.500-.9-6-2.300l-3.600-3.600a2 2 0 0 1 2.800-2.800L7 15"/>',
  grip: '<path d="M5 9h14M5 15h14"/>',
  list: '<path d="M9 6h12M9 12h12M9 18h12M4 6h.01M4 12h.01M4 18h.01"/>',
  heart: '<path d="M12 20C5 15 3 12 3 8.500A4.500 4.500 0 0 1 12 7a4.500 4.500 0 0 1 9 1.500C21 12 19 15 12 20z"/>',
  previous: '<path d="M19 5L9 12l10 7zM5 5v14"/>',
  skip: '<path d="M5 5l10 7-10 7zM19 5v14"/>',
  play: '<path d="M7 5l12 7-12 7z"/>',
  pause: '<path d="M8 5v14M16 5v14" stroke-width="3.5"/>',
  shuffle: '<path d="M4 7h3l9 10h4M4 17h3l3-3.300M13 10.300L16 7h4M18 4.500L20.500 7 18 9.500M18 14.500l2.500 2.500-2.500 2.500"/>',
  tag: '<path d="M4 4h8l8 8-8 8-8-8zM8 8h.01"/>',
  person: '<circle cx="12" cy="8" r="4"/><path d="M4 21c0-5 4-7 8-7s8 2 8 7"/>',
  calendar: '<path d="M4 6h16v14H4zM4 10h16M8 3v4M16 3v4"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',
  bars: '<path d="M5 20v-6M12 20V5M19 20v-9"/>',
  search: '<circle cx="11" cy="11" r="6"/><path d="M16 16l4 4"/>',
  edit: '<path d="M4 20l1-5L16 4l4 4L9 19z"/>',
  trash: '<path d="M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13"/>',
  radio: '<circle cx="12" cy="12" r="2"/><path d="M8 8a6 6 0 0 0 0 8M16 8a6 6 0 0 1 0 8M5 5a10 10 0 0 0 0 14M19 5a10 10 0 0 1 0 14"/>',
  home: '<path d="M3 11l9-7 9 7M5.500 9.500V20h13V9.500M10 20v-6h4v6"/>',
  library: '<path d="M5 4v16M10 4v16M14 5l5 15"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.900 4.900l2.100 2.100M17 17l2.100 2.100M4.900 19.100L7 17M17 7l2.100-2.100"/>',
};
const icon = (name, size = 24) => `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name]}</svg>`;
const safe = text => String(text).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]);

const albums = [
  ['Iron Tide', ['Marea Baja'], 2004, ['Metal', 'Doom Metal'], 1, 900],
  ['Iron Tide, Live', ['Marea Baja'], 2006, ['Metal', 'Live'], 5, 700],
  ['Fourteen Floors', ['Hotel Transistor'], 1998, ['Punk', 'Rock'], 2, 640],
  ['Into the Hills', ['Río Quieto'], 2011, ['Folk', 'Acoustic'], 3, 520],
  ['Apogee', ['Nadir Club'], 2019, ['Electronic', 'Ambient'], 4, 200],
  ['Fog Harbor', ['Lu Ferreyra'], 2022, ['Jazz', 'Ambient'], 5, 60],
  ['Los Cuarzos', ['Los Cuarzos'], 1987, ['Rock', 'New Wave'], 6, 1200],
  ['Low Tide', ['Marea Baja', 'Lu Ferreyra'], 2015, ['Doom Metal', 'Metal', 'Ambient'], 7, 330],
  ['Paper Sun', ['Hotel Transistor'], 2001, ['Punk', 'Metal'], 8, 610],
  ['Night Bus', ['Nadir Club', 'Los Cuarzos'], 2024, ['Electronic', 'New Wave'], 9, 20],
  ['Basement Tapes', ['Hotel Transistor'], 2003, ['Punk', 'Live'], 2, 45],
  ['Blue Bicycle', ['Río Quieto'], 2025, ['Folk', 'Rock'], 5, 9],
];
const first = ['Dark', 'Paper', 'Salt', 'Cold', 'Second', 'Broken', 'Silver', 'Long', 'Empty'];
const last = ['Lighthouse', 'Engine', 'Avenue', 'Winter', 'Signal', 'Harvest', 'Mirror', 'Station', 'Parade', 'Garden', 'Hour'];
let seed = 7;
const random = () => (seed = seed * 16807 % 2147483647) / 2147483647;
const songs = albums.flatMap(([album, artist, year, genre, pic, added], a) => Array.from({ length: 11 }, (_, i) => {
  const times = random() < .3 ? 0 : Math.floor(random() ** 2 * 24) + 1;
  return { album, artist, year, genre, pic, added, title: `${first[(a + i) % first.length]} ${last[(a * 5 + i * 3) % last.length]}`,
    times, heard: times ? Math.floor(random() ** 1.4 * Math.min(added, 400)) : null, favorite: random() < .2, draw: random() };
}));
const names = key => [...new Set(songs.flatMap(song => song[key]))].sort((a, b) => a.localeCompare(b));
const has = (key, name) => songs.filter(song => song[key].includes(name)).length;
const amount = n => `${n} ${n === 1 ? 'song' : 'songs'}`;

const things = {
  genre: { name: 'Genre', icon: 'tag', make: () => ({ op: 'is', v: [] }) },
  artist: { name: 'Artist', icon: 'person', make: () => ({ op: 'is', v: [] }) },
  year: { name: 'Year', icon: 'calendar', ops: { is: 'is', before: 'before', after: 'after' }, spans: [1980, 1990, 2000, 2010, 2020], make: () => ({ op: 'after', n: 2000 }) },
  added: { name: 'Date added', icon: 'plus', ops: { last: 'in the last', older: 'before the last' }, spans: [7, 30, 90, 365], unit: 'days', make: () => ({ op: 'last', n: 30 }) },
  times: { name: 'Times heard', icon: 'bars', ops: { more: 'more than', fewer: 'fewer than', never: 'never' }, spans: [1, 5, 10, 20], unit: 'times', make: () => ({ op: 'more', n: 5 }) },
  heard: { name: 'Last heard', icon: 'clock', ops: { older: 'not in the last', last: 'in the last' }, spans: [7, 30, 90, 365], unit: 'days', make: () => ({ op: 'older', n: 90 }) },
  favorite: { name: 'Favorite', icon: 'heart', ops: { yes: 'Yes', no: 'No' }, make: () => ({ op: 'yes' }) },
};
const unit = (kind, n) => things[kind].unit ? ' ' + (n === 1 ? things[kind].unit.slice(0, -1) : things[kind].unit) : '';

function meets(song, { t, op, v, n }) {
  const value = song[t];
  switch (t) {
    case 'genre': case 'artist': return v.some(name => value.includes(name)) === (op === 'is');
    case 'year': return op === 'is' ? value === n : op === 'before' ? value < n : value > n;
    case 'added': return (value <= n) === (op === 'last');
    case 'times': return op === 'never' ? !value : op === 'more' ? value > n : value < n;
    case 'heard': return (value !== null && value <= n) === (op === 'last');
    case 'favorite': return value === (op === 'yes');
  }
}
const joined = (all, tests) => all ? tests.every(Boolean) : tests.some(Boolean);
const orders = {
  name: ['Name', (a, b) => a.title.localeCompare(b.title)],
  added: ['Last added first', (a, b) => a.added - b.added],
  times: ['Most heard first', (a, b) => b.times - a.times],
  heard: ['Longest unheard first', (a, b) => (b.heard ?? 9999) - (a.heard ?? 9999)],
  random: ['Random', (a, b) => a.draw - b.draw],
};
function found(list) {
  const groups = list.groups.filter(group => group.rules.length);
  if (!groups.length) return [];
  const all = songs.filter(song => joined(list.all, groups.map(group => joined(group.all, group.rules.map(rule => meets(song, rule))))));
  return all.sort(orders[list.order][1]).slice(0, list.limit || undefined);
}

function words(rule, form) {
  const { t, op, v, n } = rule;
  if (t === 'genre' || t === 'artist') {
    const several = v.length > 1;
    const verb = op === 'is' ? (several ? 'is any of ' : 'is ') : (several ? '<em>is none of</em> ' : '<em>is not</em> ');
    return verb + v.map(safe).join(', ');
  }
  if (t === 'favorite') return op === 'yes' ? 'Yes' : '<em>No</em>';
  if (op === 'never') return 'never';
  return `${things[t].ops[op]} ${n}${unit(t, n)}`;
}
const summary = list => list.groups.map(group => group.rules.map(rule => `${things[rule.t].name} ${words(rule)}`).join(group.all ? ' · ' : ' or ')).join(' · ');

const rule = (t, op, value) => ({ t, op, ...(Array.isArray(value) ? { v: value } : { n: value }) });
const list = (name, rules, more = {}) => ({ name, all: true, order: 'name', limit: 0, groups: [{ all: true, rules }], ...more });
const loud = () => list('Loud and forgotten', [rule('genre', 'is', ['Metal', 'Punk']), rule('genre', 'not', ['Live']), rule('heard', 'older', 90)]);
const added = () => list('New this month', [rule('added', 'last', 30)], { order: 'added' });
const most = () => list('Most heard', [rule('times', 'more', 0)], { order: 'times', limit: 50 });
const examples = [
  ['Not heard in a while', 'Last heard not in the last 90 days', () => list('Not heard in a while', [rule('heard', 'older', 90)], { order: 'heard' })],
  ['Added this month', 'Date added in the last 30 days', added],
  ['The 50 most heard', 'Most heard first, up to 50 songs', most],
  ['Favorites I forgot', 'Favorite, and not heard in 90 days', () => list('Favorites I forgot', [rule('favorite', 'yes'), rule('heard', 'older', 90)])],
];

const start = {
  b: { screen: 'edit', fresh: true, list: loud() },
  things: { screen: 'edit', fresh: true, list: list('Loud and forgotten', []), sheet: 'things', group: 0 },
  genres: { screen: 'edit', fresh: true, list: list('Loud and forgotten', []), draft: rule('genre', 'is', ['Metal', 'Punk']), scroll: 280 },
  without: { screen: 'edit', fresh: true, list: list('Loud and forgotten', loud().groups[0].rules.slice(0, 1)), draft: rule('genre', 'not', ['Live']), scroll: 168 },
  days: { screen: 'edit', fresh: true, list: list('Loud and forgotten', loud().groups[0].rules.slice(0, 2)), draft: rule('heard', 'older', 90) },
  times: { screen: 'edit', list: list('Worn out', [rule('times', 'more', 10)]), open: [0, 0] },
  order: { screen: 'edit', fresh: true, list: loud(), sheet: 'order' },
  create: { screen: 'lists', list: examples[3][2](), sheet: 'create' },
  empty: { screen: 'edit', fresh: true, list: list('', []) },
  genre: { screen: 'genre', list: list('Metal', [rule('genre', 'is', ['Metal'])]), sheet: 'genre' },
  detail: { screen: 'detail', list: loud() },
  discard: { screen: 'edit', list: loud(), asking: true },
  none: { screen: 'detail', list: list('Quiet metal', [rule('genre', 'is', ['Metal']), rule('genre', 'is', ['Acoustic'])]) },
  options: { screen: 'lists', list: loud(), sheet: 'options' },
};

const button = (act, inside, more = '') => `<button data-do="${act}" ${more}>${inside}</button>`;
const round = (act, name, label) => button(act, icon(name), `class="icon" aria-label="${label}"`);
const cover = (found, size, badge = '') => {
  const pics = [...new Set(found.map(song => song.pic))].slice(0, 4);
  const kind = ['', '', 'two', 'three', 'four'][pics.length];
  return `<div class="mosaic ${kind}" aria-hidden="true" style="width:${size}px;height:${size}px;border-radius:8px;display:flex;align-items:center;justify-content:center;color:var(--muted)">${pics.map(pic => `<span class="pic pic${pic}"></span>`).join('') || icon('smart')}${badge}</div>`;
};
const songRow = (song, options = true, handle = false) => `<div class="row" ${song.away ? 'style="opacity:.4"' : ''}><span class="pic pic${song.pic}" style="width:48px;height:48px;flex:none;border-radius:8px"></span><div class="two-lines"><div class="t">${song.title}</div><div class="s">${song.artist.join(', ')}</div></div>${song.favorite ? `<span style="color:var(--primary);display:flex"><svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor" role="img" aria-label="Favorite">${paths.heart}</svg></span>` : ''}<span style="font-size:13px;color:var(--muted)">${2 + Math.floor(song.draw * 4)}:${String(Math.floor(song.draw * 997) % 60).padStart(2, '0')}</span>${handle ? round('', 'grip', 'Move') : ''}${options ? round('', 'dots', 'Options') : ''}</div>`;
const segment = (act, choices, chosen) => `<div class="seg">${Object.entries(choices).map(([key, name]) => button(`${act}:${key}`, name, `class="${key === chosen ? 'on' : ''}" aria-pressed="${key === chosen}"`)).join('')}</div>`;

function ruleCard(app, g, r) {
  const one = app.list.groups[g].rules[r];
  return `<div class="rule">${button(`open:${g}:${r}`, `<small>${things[one.t].name}</small><span>${words(one)}</span>`, 'class="open"')}${round(`remove:${g}:${r}`, 'x', 'Remove rule')}</div>`;
}
function rules(app) {
  return `${app.list.groups[0].rules.map((_, r) => ruleCard(app, 0, r)).join('') || '<div style="color:var(--muted);font-size:15px;text-align:center;padding:20px 12px">Add a rule to say which songs you want. A song must meet all of them.</div>'}
    ${button('add:0', icon('plus', 20) + 'Add a rule', 'class="add"')}`;
}

const byHand = [['Chill', songs.filter((_, i) => i % 4 === 0)], ['Road', songs.filter((_, i) => i % 33 === 5)], ['Sunday', songs.filter((_, i) => i % 11 === 3)]].map(([name, songs], i) => ({ name, songs, i }));
const mark = (name, all) => `<div class="s">${icon(name, 18)}${amount(all.length)}</div>`;

const screens = {
  edit(app) {
    const n = found(app.list).length, any = app.list.groups.some(group => group.rules.length);
    return `<div class="bar">${round('leave', 'x', 'Close')}<h1 style="font-size:20px">${app.fresh ? 'New smart playlist' : 'Edit rules'}</h1>${button('save', 'Save', `class="pill" ${any && app.list.name.trim() ? '' : 'disabled'}`)}</div>
      <div class="scroll pad" data-scroll="edit"><label class="field"><span>Name</span><input data-type="name" value="${safe(app.list.name)}" autocomplete="off"></label>${rules(app)}
      <div class="tiles">${button('sheet:order', `<small>Order</small><b>${orders[app.list.order][0]}</b>`)}${button('sheet:order', `<small>Limit</small><b>${app.list.limit ? amount(app.list.limit) : 'None'}</b>`)}</div></div>
      ${button('sheet:songs', `<b>${any ? n : '–'}</b><span style="flex:1">${any ? (n === 1 ? 'song meets the rules' : 'songs meet the rules') : 'No rules yet'}</span>${n ? icon('next', 20) : ''}`, `class="count" ${n ? '' : 'disabled style="opacity:1"'}`)}`;
  },
  lists(app) {
    const smart = [app.list, added(), most()].map((one, i) => ({ name: one.name, songs: found(one), smart: true, i }));
    const line = one => `<div class="row">${button(`${one.smart ? 'detail' : 'manual'}:${one.i}`, `${cover(one.songs, 48)}<div class="two-lines"><div class="t">${safe(one.name)}</div>${mark(one.smart ? 'smart' : 'hand', one.songs)}</div>`, 'style="display:flex;align-items:center;gap:14px;flex:1;min-width:0"')}${round(one.smart ? `options:${one.i}` : '', 'dots', 'Options')}</div>`;
    const sorted = [...byHand, ...smart].sort((a, b) => a.name.localeCompare(b.name)).map(line).join('');
    const favorites = `<div class="row"><div class="mosaic four" style="width:48px;height:48px;border-radius:8px"><span class="pic pic1"></span><span class="pic pic3"></span><span class="pic pic4"></span><span class="pic pic2"></span><span class="heart"><svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor">${paths.heart}</svg></span></div><div class="two-lines"><div class="t">Favorites</div><div class="s">6 songs</div></div>${round('', 'dots', 'Options')}</div>`;
    return `<div class="bar"><span class="lead"><span class="appicon" role="img" aria-label="Blaster"></span></span><h1>Playlists</h1>${round('', 'import', 'Import a .m3u8 playlist')}${round('sheet:create', 'plus', 'New playlist')}</div>
      <div class="scroll pad" style="gap:4px" data-scroll="lists">${favorites}${sorted}</div>`;
  },
  detail(app) {
    const all = found(app.list);
    return `<div class="bar">${round('lists', 'back', 'Back')}<h1></h1>${round('', 'share', 'Export')}</div>
      <div class="pad" style="padding-top:0;flex:1;min-height:0"><div style="display:flex;gap:16px">${cover(all, 132)}<div style="flex:1;min-width:0;display:flex;flex-direction:column;gap:6px"><h1 style="margin:-5px 0 0;font-size:22px;line-height:26px">${safe(app.list.name)}</h1>${mark('smart', all)}<div style="display:flex;gap:8px;margin-top:auto">${button('', icon('play', 20) + 'Play', `class="pill" ${all.length ? '' : 'disabled'}`)}${button('', icon('shuffle', 20), `class="icon" aria-label="Shuffle" style="width:40px;height:40px;border:1px solid var(--line)" ${all.length ? '' : 'disabled'}`)}<span style="margin-left:auto"></span>${round('lists', 'trash', 'Delete playlist')}</div></div></div>
      ${button('edit', `<span style="flex:1">${summary(app.list)}</span><span class="icon" style="width:36px;height:36px">${icon('edit', 20)}</span>`, 'class="sum" aria-label="Edit rules"')}
      <div class="scroll" data-scroll="detail">${all.map((song, i) => songRow({ ...song, away: i === 2 })).join('') || '<div style="text-align:center;color:var(--muted);font-size:15px;padding:32px 8px">No song meets these rules.</div>'}</div></div>`;
  },
  manual(app) {
    const { name, songs } = byHand[app.made];
    return `<div class="bar">${round('lists', 'back', 'Back')}<h1></h1>${round('', 'share', 'Export')}</div>
      <div class="pad" style="padding-top:0;flex:1;min-height:0"><div style="display:flex;gap:16px">${cover(songs, 132)}<div style="flex:1;min-width:0;display:flex;flex-direction:column;gap:6px"><h1 style="margin:-5px 0 0;font-size:22px;line-height:26px">${name}</h1>${mark('hand', songs)}<div style="display:flex;gap:8px;margin-top:auto">${button('', icon('play', 20) + 'Play', 'class="pill"')}${button('', icon('shuffle', 20), 'class="icon" aria-label="Shuffle" style="width:40px;height:40px;border:1px solid var(--line)"')}<span style="margin-left:auto"></span>${round('lists', 'trash', 'Delete playlist')}</div></div></div>
      <div class="scroll" data-scroll="manual">${songs.map(song => songRow(song, true, true)).join('')}</div></div>`;
  },
  genre() {
    const metal = songs.filter(song => song.genre.includes('Metal'));
    return `<div class="bar">${round('', 'back', 'Back')}<h1>Metal</h1></div><div class="scroll pad" style="gap:4px" data-scroll="genre">${metal.map(song => songRow(song)).join('')}</div>`;
  },
};

const item = (act, name, text, more = '') => button(act, `${icon(name)}<span>${text}</span>${more}`, 'class="item"');
const sheets = {
  things: () => `<h2>Add a rule</h2>${Object.entries(things).map(([key, thing]) => item(`thing:${key}`, thing.icon, thing.name)).join('')}`,
  rule(app) {
    const { draft } = app, thing = things[draft.t];
    const foot = ok => `<div class="foot">${button('close', 'Cancel', 'style="color:var(--primary);font-size:15px;height:40px"')}${button('done', 'Done', `class="pill" ${ok ? '' : 'disabled'}`)}</div>`;
    if (draft.v) {
      const query = (app.query || '').toLowerCase(), all = names(draft.t).filter(name => name.toLowerCase().includes(query));
      const top = app.top || [], sorted = [...all.filter(name => top.includes(name)), ...all.filter(name => !top.includes(name))];
      return `<h2>${thing.name}</h2><div class="body">${segment('op', { is: 'Is any of', not: 'Is none of' }, draft.op)}
        <label class="field" style="display:flex;align-items:center;gap:10px;color:var(--muted)">${icon('search', 20)}<input data-type="query" value="${safe(app.query || '')}" placeholder="Search" aria-label="Search" autocomplete="off"></label></div>
        <div class="scroll" style="height:380px;flex:0 1 380px" data-scroll="values">${sorted.map(name => button(`value:${safe(name)}`, `<span class="box ${draft.v.includes(name) ? 'on' : ''}">${draft.v.includes(name) ? icon('check', 16) : ''}</span><span>${safe(name)}</span><span class="n">${amount(has(draft.t, name))}</span>`, `class="item" role="checkbox" aria-checked="${draft.v.includes(name)}"`)).join('') || '<div style="padding:24px;color:var(--muted);text-align:center">Nothing found.</div>'}</div>${foot(draft.v.length)}`;
    }
    const number = draft.op !== 'never' && draft.t !== 'favorite';
    return `<h2>${thing.name}</h2><div class="body">${segment('op', Object.fromEntries(Object.entries(thing.ops).map(([key, name]) => [key, name[0].toUpperCase() + name.slice(1)])), draft.op)}
      ${number ? `<div class="step" style="padding:8px 0">${button('n:-1', icon('minus'), 'aria-label="Less"')}<output>${draft.n}<span style="font-size:15px;color:var(--muted)">${unit(draft.t, draft.n)}</span></output>${button('n:1', icon('plus'), 'aria-label="More"')}</div>
      <div class="chips" style="justify-content:center">${thing.spans.map(n => button(`set:${n}`, n === 365 ? 'A year' : n, `class="${n === draft.n ? 'on' : ''}"`)).join('')}</div>` : ''}
      ${draft.t === 'heard' && draft.op === 'older' ? '<div style="font-size:13px;color:var(--muted)">Songs never heard are in too.</div>' : ''}</div>${foot(true)}`;
  },
  order: app => `<h2>Order and limit</h2>${Object.entries(orders).map(([key, [name]]) => button(`order:${key}`, `<span class="box round ${key === app.list.order ? 'on' : ''}">${key === app.list.order ? icon('check', 16) : ''}</span><span>${name}</span>`, `class="item" role="radio" aria-checked="${key === app.list.order}"`)).join('')}
    <h3>Limit</h3><div class="body" style="padding-top:4px"><div class="chips">${[0, 25, 50, 100].map(n => button(`limit:${n}`, n ? n : 'None', `class="${n === app.list.limit ? 'on' : ''}"`)).join('')}</div></div>
    <div class="foot">${button('close', 'Done', 'class="pill"')}</div>`,
  songs(app) {
    const all = found(app.list);
    return `<h2>${amount(all.length)}</h2><div class="scroll" style="padding:0 24px;height:480px;flex:0 1 480px" data-scroll="songs">${all.map(song => songRow(song, false)).join('')}</div>`;
  },
  create: () => `<h2>New</h2>${item('', 'hand', 'Playlist<small>You add the songs</small>')}${item('blank', 'smart', 'Smart playlist<small>You make rules, and it finds the songs</small>')}<h3>Start from an example</h3>${examples.map(([name, text], i) => item(`example:${i}`, 'smart', `${name}<small>${text}</small>`)).join('')}`,
  options: app => `<div style="display:flex;gap:14px;align-items:center;padding:4px 24px 14px;border-bottom:1px solid var(--line);margin-bottom:6px">${cover(found(app.list), 48)}<div><div class="t">${safe(app.list.name)}</div>${mark('smart', found(app.list))}</div></div>
    ${item('close', 'play', 'Play')}${item('close', 'shuffle', 'Shuffle')}${item('close', 'next', 'Play next')}${item('close', 'list', 'Add to queue')}${item('edit', 'smart', 'Edit rules')}${item('close', 'edit', 'Rename')}${item('close', 'share', 'Export')}${item('close', 'trash', 'Delete')}`,
  genre: () => `<div style="padding:4px 24px 14px;border-bottom:1px solid var(--line);margin-bottom:6px"><div class="t">Metal</div><div class="s">${amount(has('genre', 'Metal'))}</div></div>
    ${item('close', 'play', 'Play')}${item('close', 'shuffle', 'Shuffle')}${item('close', 'radio', 'Play genre radio')}${item('close', 'next', 'Play next')}${item('close', 'list', 'Add to queue')}${item('close', 'plus', 'Add to playlist')}${item('fromgenre', 'smart', 'New smart playlist')}`,
};

const nav = [['home', 'Home'], ['library', 'Library'], ['list', 'Playlists'], ['gear', 'Settings']];
const bottom = app => `<div class="mini"><span class="pic pic1" style="width:48px;height:48px;border-radius:8px;flex:none;margin-right:12px"></span><div class="two-lines"><div class="t">Dark Lighthouse</div><div class="s">Marea Baja · Lu Ferreyra</div></div>${round('', 'previous', 'Previous')}${round('', 'pause', 'Pause')}${round('', 'skip', 'Next')}</div><div class="nav">${nav.map(([name, text]) => `<span class="${text === (app.screen === 'genre' ? 'Library' : 'Playlists') ? 'on' : ''}">${icon(name, 22)}${text}</span>`).join('')}</div>`;

const apps = {};
function openRule(app, g, r) {
  app.at = [g, r];
  app.draft = structuredClone(app.list.groups[g].rules[r]);
  Object.assign(app, { sheet: 'rule', top: app.draft.v || [], query: '', scroll: 0 });
}
function draw(app) {
  app.frames.forEach(frame => {
    const kept = Object.fromEntries([...frame.querySelectorAll('[data-scroll]')].map(el => [el.dataset.scroll, el.scrollTop]));
    frame.innerHTML = `<div class="phone">${screens[app.screen](app)}${bottom(app)}${app.asking ? `<div class="scrim"></div><div class="ask" role="dialog" aria-label="Discard the changes?"><h2>Discard the changes?</h2><div>${button('discard', 'Discard')}${button('keep', 'Keep editing')}</div></div>` : app.sheet ? `<div class="scrim" data-do="close"></div><div class="sheet" role="dialog">${sheets[app.sheet](app)}</div>` : ''}</div>`;
    frame.querySelectorAll('[data-scroll]').forEach(el => { el.scrollTop = kept[el.dataset.scroll] ?? (el.dataset.scroll === 'values' ? app.scroll || 0 : 0); });
  });
}
const actions = {
  close: app => { app.sheet = null; },
  sheet: (app, name) => { app.sheet = name; },
  add: (app, g) => { app.group = +g; app.sheet = 'things'; },
  thing: (app, t) => { app.draft = { t, ...things[t].make() }; app.at = [app.group || 0, null]; Object.assign(app, { sheet: 'rule', top: [], query: '', scroll: 0 }); },
  open: (app, g, r) => openRule(app, +g, +r),
  remove: (app, g, r) => { app.list.groups[g].rules.splice(r, 1); },
  op: (app, op) => { app.draft.op = op; },
  value: (app, ...name) => {
    const value = name.join(':'), { v } = app.draft;
    app.draft.v = v.includes(value) ? v.filter(one => one !== value) : [...v, value];
  },
  n: (app, by) => { app.draft.n = Math.max(app.draft.t === 'times' ? 0 : 1, app.draft.n + +by); },
  set: (app, n) => { app.draft.n = +n; },
  done: app => { const [g, r] = app.at, { rules } = app.list.groups[g]; rules[r ?? rules.length] = app.draft; app.sheet = null; },
  order: (app, key) => { app.list.order = key; },
  limit: (app, n) => { app.list.limit = +n; },
  save: app => { app.screen = 'detail'; app.fresh = false; },
  leave: app => { if (JSON.stringify(app.list) === app.before) actions.discard(app); else app.asking = true; },
  keep: app => { app.asking = false; },
  discard: app => { app.list = JSON.parse(app.before); if (app.fresh) app.list = examples[3][2](); Object.assign(app, { screen: 'lists', asking: false, fresh: false }); },
  lists: app => { app.screen = 'lists'; },
  edit: app => { app.screen = 'edit'; app.sheet = null; app.before = JSON.stringify(app.list); },
  manual: (app, i) => { app.made = +i; app.screen = 'manual'; },
  detail: (app, i) => { app.list = [app.list, added(), most()][i]; app.screen = 'detail'; },
  options: (app, i) => { app.list = [app.list, added(), most()][i]; app.sheet = 'options'; app.fresh = false; },
  blank: app => { app.list = list('', []); app.screen = 'edit'; app.sheet = null; app.fresh = true; app.before = JSON.stringify(app.list); },
  example: (app, i) => { app.list = examples[i][2](); app.screen = 'edit'; app.sheet = null; app.fresh = true; app.before = JSON.stringify(app.list); },
  fromgenre: app => { app.screen = 'edit'; app.sheet = null; app.fresh = true; app.before = JSON.stringify(app.list); },
};
document.querySelectorAll('[data-app]').forEach(figure => {
  const app = apps[figure.dataset.app] = { ...start[figure.dataset.app] };
  if (app.open) openRule(app, ...app.open);
  if (app.draft && !app.open) Object.assign(app, { at: [0, null], sheet: 'rule' });
  app.before = JSON.stringify(app.fresh ? list('', []) : app.list);
  app.frames = ['dark', 'light'].map(theme => {
    const frame = document.createElement('div');
    frame.className = `frame ${theme}`;
    return frame;
  });
  figure.querySelector('figcaption').after(...app.frames);
  figure.addEventListener('click', event => {
    const target = event.target.closest('[data-do]');
    if (!target || !target.dataset.do) return;
    const [name, ...rest] = target.dataset.do.split(':');
    actions[name](app, ...rest);
    draw(app);
  });
  figure.addEventListener('input', event => {
    const { type } = event.target.dataset, caret = event.target.selectionStart, frame = event.target.closest('.frame');
    if (type === 'name') app.list.name = event.target.value; else app.query = event.target.value;
    draw(app);
    const again = frame.querySelector(`[data-type=${type}]`);
    again.focus();
    again.setSelectionRange(caret, caret);
  });
  draw(app);
});
