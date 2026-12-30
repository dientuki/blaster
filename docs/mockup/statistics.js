(() => {
const paths = {
  back: '<path d="M15 5l-7 7 7 7"/>',
  next: '<path d="M9 5l7 7-7 7"/>',
  bars: '<path d="M5 20v-6M12 20V5M19 20v-9"/>',
  previous: '<path d="M19 5L9 12l10 7zM5 5v14"/>',
  skip: '<path d="M5 5l10 7-10 7zM19 5v14"/>',
  pause: '<path d="M8 5v14M16 5v14" stroke-width="3.5"/>',
  home: '<path d="M3 11l9-7 9 7M5.500 9.500V20h13V9.500M10 20v-6h4v6"/>',
  library: '<path d="M5 4v16M10 4v16M14 5l5 15"/>',
  list: '<path d="M9 6h12M9 12h12M9 18h12M4 6h.01M4 12h.01M4 18h.01"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.900 4.900l2.100 2.100M17 17l2.100 2.100M4.900 19.100L7 17M17 7l2.100-2.100"/>',
};
const icon = (name, size = 24) => `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name]}</svg>`;
const button = (act, name, label, off) => `<button class="icon" ${act ? `data-act="${act}"` : ''} aria-label="${label}" ${off ? 'disabled' : ''}>${icon(name)}</button>`;

const albums = [
  ['Low Tide', ['Marea Baja', 'Lu Ferreyra'], ['Doom Metal', 'Metal', 'Ambient'], 7, 9],
  ['Apogee', ['Nina Saldívar'], ['Electronic', 'Ambient'], 4, 7],
  ['Fourteen Floors', ['Hotel Transistor'], ['Punk', 'Rock'], 2, 6],
  ['Los Cuarzos', ['Los Cuarzos'], ['Rock', 'New Wave'], 6, 5],
  ['Night Bus', ['Nina Saldívar', 'Los Cuarzos'], ['Electronic', 'New Wave'], 9, 4],
  ['Into the Hills', ['Río Quieto'], ['Folk', 'Acoustic'], 3, 3],
  ['Paper Sun', ['Hotel Transistor'], ['Punk', 'Metal'], 8, 3],
  ['Blue Bicycle', ['Monte Claro'], ['Folk', 'Rock'], 5, 2],
];
const first = ['Dark', 'Paper', 'Salt', 'Cold', 'Second', 'Broken', 'Silver', 'Long', 'Empty'];
const last = ['Lighthouse', 'Engine', 'Avenue', 'Winter', 'Signal', 'Harvest', 'Mirror', 'Station', 'Parade', 'Garden', 'Hour'];
const songs = albums.flatMap(([album, artists, genres, pic, weight], a) => Array.from({ length: 9 }, (_, i) => ({
  album, artists, genres, pic, weight: weight * (10 - i), title: `${first[(a + i) % 9]} ${last[(a * 5 + i * 3) % 11]}`,
})));
Object.assign(songs[20], { gone: true, title: 'rain-on-the-roof.opus' });

let seed = 11;
const random = () => (seed = seed * 16807 % 2147483647) / 2147483647;
const months = ['January', 'February', 'March', 'April', 'May', 'June', 'July', 'August', 'September', 'October', 'November', 'December'];
const START = 2025 * 12 + 8;
const NOW = 2026 * 12 + 11;
const amounts = [61, 84, 73, 120, 142, 95, 133, 88, 0, 107, 156, 171, 129, 148, 190, 212];
const heard = amounts.flatMap((amount, m) => {
  const liked = songs.map((song, i) => song.weight * (.3 + ((i * 31 + m * 17) % 23) / 12) * (1 + 2 * ((Math.floor(i / 9) + m) % 4 === 0)));
  const total = liked.reduce((a, b) => a + b);
  return Array.from({ length: amount }, () => {
    let left = random() * total;
    const at = liked.findIndex(weight => (left -= weight) <= 0);
    return { month: START + m, song: songs[Math.max(at, 0)] };
  });
});

const within = ({ span, at }) => ({ month }) => span === 'all' || (span === 'year' ? Math.floor(month / 12) === Math.floor(at / 12) : month === at);
const name = ({ span, at }) => span === 'all' ? 'All time' : span === 'year' ? `${Math.floor(at / 12)}` : `${months[at % 12]} ${Math.floor(at / 12)}`;
const kinds = {
  artists: ['Artists', song => song.gone ? [] : song.artists],
  albums: ['Albums', song => song.gone ? [] : [song.album]],
  genres: ['Genres', song => song.gone ? [] : song.genres],
  tracks: ['Tracks', song => [song.title + song.album]],
};
function most(kind, period) {
  const found = new Map();
  heard.filter(within(period)).forEach(({ song }, when) => kinds[kind][1](song).forEach(key => {
    const entry = found.get(key) ?? { key, song, times: 0 };
    found.set(key, { ...entry, times: entry.times + 1, when });
  }));
  return [...found.values()].sort((a, b) => b.times - a.times || b.when - a.when).slice(0, 50);
}
const total = period => heard.filter(within(period)).length;
const genrePics = { Metal: 8, 'Doom Metal': 7, Ambient: 4, Electronic: 9, Punk: 2, Rock: 5, 'New Wave': 6, Folk: 3, Acoustic: 3 };
const label = (kind, { key, song }) => kind === 'tracks' ? [song.title, song.gone ? '' : song.artists.join(' · ')] : kind === 'albums' ? [key, song.artists.join(' · ')] : [key, ''];
const number = n => n.toLocaleString('en');

function row(kind, entry, i, top) {
  const [title, under] = label(kind, entry);
  const gone = entry.song.gone;
  return `<button class="heard${gone ? ' gone' : ''}" ${gone ? '' : `data-act="${kind === 'tracks' ? 'play' : 'open'}" data-value="${title}" data-under="${under}" data-pic="${entry.song.pic}"`}>${
    top ? `<span class="length" style="width:${entry.times / top * 100}%"></span>` : ''}<span class="rank">${i + 1}</span>${
    `<span class="pic ${gone ? '' : `pic${kind === 'genres' ? genrePics[title] : entry.song.pic}`}" ${gone ? 'style="background-color:var(--container)"' : ''}></span>`}<span class="two-lines"><span class="t">${title}</span>${
    under ? `<span class="s">${under}</span>` : ''}</span><span class="n" aria-label="${entry.times} times">${number(entry.times)}</span></button>`;
}
const bar = (title, more = '') => `<div class="bar"><a class="icon" href="#settings" aria-label="Back">${icon('back')}</a><h1>${title}</h1>${more}</div>`;
const nothing = '<div class="nothing">Nothing heard in this period.</div>';

function step(app, by) {
  const next = app.span === 'year' ? app.at + by * 12 : app.at + by;
  return app.span === 'year' ? Math.floor(next / 12) < Math.floor(START / 12) || Math.floor(next / 12) > Math.floor(NOW / 12) ? null : Math.min(Math.max(next, START), NOW)
    : next < START || next > NOW ? null : next;
}
const spans = app => `<div class="seg" role="group" aria-label="Period">${[['month', 'Month'], ['year', 'Year'], ['all', 'All time']].map(([key, text]) =>
  `<button data-act="span" data-value="${key}" class="${app.span === key ? 'on' : ''}" aria-pressed="${app.span === key}">${text}</button>`).join('')}</div>`;
const stepper = app => app.span === 'all' ? '' : `<div class="stepper">${button('before', 'back', 'Earlier', step(app, -1) === null)}<b>${name(app)}</b>${button('after', 'next', 'Later', step(app, 1) === null)}</div>`;
const figures = app => { const times = total(app); return `<div class="totals" style="margin-top:${app.span === 'all' ? 12 : 0}px"><b>${number(times)}</b> ${times === 1 ? 'time' : 'times'} heard</div>`; };

const byList = app => `<div class="period">${spans(app)}${stepper(app)}</div>${figures(app)}`;
function byChart(app) {
  const year = Math.floor(app.at / 12);
  const all = app.span === 'all';
  const columns = all ? [2025, 2026].map(y => ({ text: y, at: y * 12 + 11, n: total({ span: 'year', at: y * 12 }), on: true }))
    : months.map((month, m) => ({ text: month[0], full: month, at: year * 12 + m, n: total({ span: 'month', at: year * 12 + m }), on: app.span === 'year' || app.at === year * 12 + m }));
  const top = Math.max(...columns.map(column => column.n));
  const times = total(app);
  const labelled = column => all || (app.span === 'year' ? column.n === top : column.on);
  return `<div class="period"><div class="stepper">${all ? '<b style="padding-left:12px">By year</b>' : `<div style="display:flex;align-items:center">${button('yearbefore', 'back', 'Year before', year <= 2025)}<b style="min-width:64px;text-align:center">${year}</b>${button('yearafter', 'next', 'Year after', year >= 2026)}</div>`}
    <button class="when${all ? ' on' : ''}" data-act="alltime" aria-pressed="${all}"><span style="padding-right:4px">All time</span></button></div></div>
    <div class="columns${all ? ' years' : ''}">${columns.map(({ text, full, at, n, on }) =>
      `<button data-act="column" data-value="${at}" class="${on && n ? 'on' : ''}" ${n ? '' : 'disabled style="opacity:1"'} aria-label="${full ?? text}: ${n} times" title="${full ?? text}: ${n} times">${n && labelled({ n, on }) ? `<small>${number(n)}</small>` : ''}<i style="height:${n ? Math.max(3, n / top * 88) : 1}px"></i><span>${text}</span></button>`).join('')}</div>
    <div class="line"><span style="color:var(--text);font-size:16px">${name(app)}</span><span>${number(times)} ${times === 1 ? 'time' : 'times'} heard</span></div>`;
}

const screens = {
  stats(app) {
    const list = most(app.kind, app);
    if (app.gone && app.kind === 'tracks') {
      const at = list.findIndex(({ song }) => song.gone);
      if (at >= 0) list.splice(at, 1);
      list.splice(2, 0, { song: songs[20], times: list[1].times });
    }
    return bar('Statistics', app.chart ? button('look', 'list', 'Show as list') : button('look', 'bars', 'Show as chart'))
      + `<div class="scroll">${app.chart ? byChart(app) : byList(app)}<div class="stabs stay">${Object.entries(kinds).map(([key, [text]]) =>
        `<button data-act="kind" data-value="${key}" class="${app.kind === key ? 'on' : ''}">${text}</button>`).join('')}</div>${
        list.length ? `<div style="padding-top:4px">${list.map((entry, i) => row(app.kind, entry, i, list[0].times)).join('')}</div>` : `<div style="height:300px;display:flex">${nothing}</div>`}</div>`;
  },
  failed: () => bar('Statistics') + '<div class="nothing">What you have heard could not be read.</div>',
};

const sections = [['home', 'Home'], ['library', 'Library'], ['list', 'Playlists'], ['gear', 'Settings']];
const under = (app, section) => `<div class="mini"><span class="pic pic${app.playing[2]}" style="width:48px;height:48px;border-radius:8px;flex:none;margin-right:12px"></span><div class="two-lines"><div class="t" style="white-space:nowrap">${app.playing[0]}</div><div class="s">${app.playing[1]}</div></div>${
  button('', 'previous', 'Previous')}${button('', 'pause', 'Pause')}${button('', 'skip', 'Next')}</div><div class="nav">${sections.map(([sign, text]) => `<span class="${text === section ? 'on' : ''}">${icon(sign, 22)}${text}</span>`).join('')}</div>`;
const start = {
  list: { screen: 'stats' }, chart: { screen: 'stats', chart: true }, scrolled: { screen: 'stats', kind: 'tracks', span: 'year', top: 400 }, alltime: { screen: 'stats', chart: true, kind: 'genres', span: 'all' },
  gone: { screen: 'stats', kind: 'tracks', gone: true }, empty: { screen: 'stats', at: START + 8 }, failed: {},
};
document.querySelectorAll('[data-stats]').forEach(figure => {
  const key = figure.dataset.stats;
  const app = { screen: key, span: 'month', at: NOW, kind: 'artists', playing: ['Dark Lighthouse', 'Marea Baja · Lu Ferreyra', 1], ...start[key] };
  const phones = ['dark', 'light'].map(theme => {
    const frame = document.createElement('div');
    frame.className = `frame ${theme}`;
    frame.innerHTML = '<div class="phone"></div>';
    figure.append(frame);
    return frame.firstChild;
  });
  const draw = keep => phones.forEach(phone => {
    const top = keep ? phone.querySelector('.scroll')?.scrollTop : 0;
    phone.innerHTML = screens[app.screen](app) + under(app, 'Settings') + (app.says ? `<div class="says" role="status">${app.says}</div>` : '');
    if (top) phone.querySelector('.scroll').scrollTop = top;
  });
  const acts = {
    span({ value }) { app.span = value; },
    before() { app.at = step(app, -1); },
    after() { app.at = step(app, 1); },
    yearbefore() { app.at -= 12; app.span = 'year'; },
    yearafter() { app.at += 12; app.span = 'year'; },
    alltime() { app.span = app.span === 'all' ? 'year' : 'all'; },
    column({ value }) {
      if (app.span === 'all') app.span = 'year';
      else app.span = app.span === 'month' && app.at === +value ? 'year' : 'month';
      app.at = +value;
    },
    kind({ value }) { app.kind = value; },
    look() { app.chart = !app.chart; },
    play({ value, under: artist, pic }) { app.playing = [value, artist, pic]; },
    open({ value }) {
      app.says = `${value} would open here.`;
      clearTimeout(app.timer);
      app.timer = setTimeout(() => { app.says = ''; draw(true); }, 1800);
    },
  };
  figure.addEventListener('click', event => {
    const target = event.target.closest('[data-act]');
    if (!target) return;
    const { act } = target.dataset;
    acts[act](target.dataset);
    draw(['play', 'open', 'span', 'before', 'after', 'column', 'yearbefore', 'yearafter', 'alltime', 'kind'].includes(act));
  });
  draw();
  if (app.top) phones.forEach(phone => new ResizeObserver((_, seen) => {
    if (!phone.offsetHeight) return;
    phone.querySelector('.scroll').scrollTop = app.top;
    seen.disconnect();
  }).observe(phone));
});
})();
