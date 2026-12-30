const paths = {
  back: '<path d="M15 5l-7 7 7 7"/>', grip: '<path d="M5 9h14M5 15h14"/>',
  dots: '<path d="M12 5h.01M12 12h.01M12 19h.01" stroke-width="3"/>',
  heart: '<path fill="currentColor" d="M12 21s-8.5-5.3-8.5-11.4A4.6 4.6 0 0 1 12 6.800a4.600 4.600 0 0 1 8.500 2.800C20.500 15.700 12 21 12 21z"/>',
  trash: '<path d="M5 7h14M10 7V4h4v3M7 7l1 13h8l1-13"/>', save: '<path d="M4 6h12M4 11h12M4 16h7M18 13v8M14 17h8"/>',
  clear: '<path d="M4 6h16M4 11h9M4 16h7M15 14l6 6M21 14l-6 6"/>',
  previous: '<path d="M19 5L9 12l10 7zM5 5v14"/>', skip: '<path d="M5 5l10 7-10 7zM19 5v14"/>',
  play: '<path d="M7 5l12 7-12 7z"/>', pause: '<path d="M8 5v14M16 5v14" stroke-width="3.500"/>',
  list: '<path d="M9 6h12M9 12h12M9 18h12M4 6h.01M4 12h.01M4 18h.01"/>',
  home: '<path d="M3 11l9-7 9 7M5.500 9.500V20h13V9.500M10 20v-6h4v6"/>', library: '<path d="M5 4v16M10 4v16M14 5l5 15"/>',
  gear: '<circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M2 12h3M19 12h3M4.900 4.900l2.100 2.100M17 17l2.100 2.100M4.900 19.100L7 17M17 7l2.100-2.100"/>',
};
const icon = (name, size = 24) => `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${paths[name]}</svg>`;
const safe = text => String(text).replace(/[&<>"]/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]);
const known = [
  ['Dark Lighthouse', 'Marea Baja · Lu Ferreyra', 1, 252, 0], ['Pier 3', 'Marea Baja', 1, 218, 1], ['Paper Engine', 'Hotel Transistor', 2, 161, 0],
  ['Southeaster', 'Marea Baja', 1, 301, 1], ['Slow River', 'Río Quieto', 3, 244, 0], ['Lost Tape', 'Hotel Transistor', 8, null, 0],
  ['Zenith', 'Nadir Club', 4, 372, 0], ['Letters to the Port', 'Marea Baja · Tomás Ibarra', 1, 234, 0], ['Cold Station', 'Los Cuarzos', 6, 199, 1],
  ['Harbor Lights', 'Lu Ferreyra', 5, 287, 0], ['Last Bus Home', 'Nadir Club · Los Cuarzos', 9, 226, 0], ['Fog', 'Marea Baja', 1, 167, 0],
].map(([title, artist, pic, seconds, favorite], id) => ({ id, title, artist, pic, seconds, favorite, gone: seconds === null }));
const taken = ['favorites', 'road trip', 'sunday morning'];
const clock = seconds => `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`;
const amount = n => `${n.toLocaleString('en')} ${n === 1 ? 'song' : 'songs'}`;
const length = seconds => {
  const minutes = Math.max(1, Math.round(seconds / 60));
  return minutes < 60 ? `${minutes} min` : `${Math.floor(minutes / 60)} h ${minutes % 60} min`;
};
const names = {
  song: 'Dark Lighthouse radio', radio: 'Iron Tide radio', artist: 'Marea Baja radio', genre: 'Doom Metal radio',
  album: 'Iron Tide', playlist: 'Road trip', mix: 'Because you played Fog', long: 'Tracks', repeat: 'Iron Tide', mixed: 'Queue', last: 'Iron Tide',
};
const poses = {
  queue: 'Queue: the songs left, their length and the time they end under the title',
  'queue-dragging': 'Queue: a song being moved',
  'queue-options': 'The options of the queue, from the bottom, headed by what the queue was made from',
  'queue-swipe': 'Queue: a song being swiped to the left',
  'queue-undo': 'Queue: the song is out: the notice, with Undo',
};

function phone(root, pose) {
  let s, timer;
  const start = kind => {
    const songs = known.map(song => ({ ...song }));
    s = { kind, songs: kind === 'last' ? songs.slice(0, 1) : songs, more: kind === 'long' ? 5929 : 0, elapsed: 95, playing: true, open: null, toast: null, ends: kind !== 'repeat' && !names[kind].endsWith(' radio') };
    if (pose === 'queue-options') s.open = { menu: true };
    if (pose === 'queue-dragging' && s.songs[3]) s.held = s.songs[3].id;
    if (pose === 'queue-undo' && s.songs[2]) { remove(2); clearTimeout(timer); }
    draw();
    if (pose === 'queue-swipe') {
      const lane = root.querySelector('[data-row="2"]');
      lane?.classList.add('moving');
      lane?.querySelector('.song').style.setProperty('transform', 'translateX(-150px)');
    }
  };
  const left = () => s.songs.reduce((sum, song) => sum + (song.seconds || 0), 0) - s.elapsed + s.more * 241;
  const total = () => `${amount(s.songs.length + s.more)} · ${length(left())}`;
  const ending = () => !s.ends ? '∞' : left() < 86400
    ? 'Ends at ' + new Date(Date.now() + left() * 1000).toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' }) : '';
  const line = () => [total(), ending()].filter(Boolean).join(' · ');
  const say = (text, undo) => { clearTimeout(timer); s.toast = { text, undo }; timer = setTimeout(() => { s.toast = null; draw(); }, 6000); };
  const remove = place => {
    const [song] = s.songs.splice(place, 1);
    s.open = null;
    say('Removed from the queue.', () => s.songs.splice(Math.min(place, s.songs.length), 0, song));
    draw();
  };
  const jump = place => { s.songs.splice(0, place); s.elapsed = 0; s.playing = true; draw(); };
  const next = () => { const place = s.songs.findIndex((song, i) => i && !song.gone); if (place > 0) jump(place); };
  const acts = {
    remove, jump, next,
    play: () => { s.playing = !s.playing; draw(); },
    menu: () => { s.open = { menu: true }; draw(); },
    shut: () => { s.open = null; draw(); },
    save: () => { s.open = { save: true, name: '' }; draw(); root.querySelector('input').focus(); },
    keep: () => {
      const name = root.querySelector('input').value.trim();
      if (!name) return;
      if (taken.includes(name.toLowerCase())) { s.open = { save: true, name, wrong: true }; return draw(); }
      s.open = null; say(`${name} saved.`); draw();
    },
    clear: () => {
      const rest = s.songs.splice(1), { more, ends } = s;
      Object.assign(s, { more: 0, ends: true, open: null });
      say('Queue cleared.', () => { s.songs.push(...rest); s.more = more; s.ends = ends; });
      draw();
    },
    undo: () => { s.toast.undo(); s.toast = null; clearTimeout(timer); draw(); },
  };
  const button = (act, name, body, more = '') => `<button data-act="${act}" aria-label="${safe(name)}" ${more}>${body}</button>`;
  const nothing = () => (s.songs.length < 2 ? 'disabled' : '');
  const row = (song, place) => {
    const tools = !place ? '' : `<span class="mark">${song.favorite ? icon('heart', 16) : ''}</span>`
      + `<span class="time">${song.gone ? '' : clock(song.seconds)}</span>`
      + `<button class="tool grip" aria-label="Move ${safe(song.title)}">${icon('grip', 20)}</button>`;
    return `<div class="lane" data-row="${place}"><div class="under">Remove${icon('trash', 20)}</div>
      <div class="song ${place ? '' : 'now'} ${song.gone ? 'gone' : ''} ${s.held === song.id ? 'held' : ''}"><span class="pic pic${song.pic}"></span>
      <div class="two-lines"><div class="t">${safe(song.title)}</div><div class="s">${safe(song.artist)}</div></div>${tools}</div></div>`;
  };
  const top = () => `<div class="names"><h1>Queue</h1><small data-live></small></div>${button('menu', 'Queue options', icon('dots'), 'class="icon"')}`;
  const over = () => {
    if (!s.open) return '';
    const scrim = '<div class="scrim" data-act="shut"></div>';
    if (s.open.menu) return `${scrim}<div class="sheet"><h2 style="padding-bottom:2px">${safe(names[s.kind])}</h2><small style="padding:0 24px 12px;font-size:13px;color:var(--muted)">${total()}</small>${button('save', 'Save as playlist', icon('save') + 'Save as playlist', 'class="item"')}${button('clear', 'Clear queue', icon('clear') + 'Clear queue', `class="item" ${nothing()}`)}</div>`;
    return `${scrim}<div class="ask"><h2>Save as playlist</h2><label class="field"><span>Name</span><input value="${safe(s.open.name)}"></label>
      ${s.open.wrong ? '<div class="wrong">You already have a playlist with that name.</div>' : ''}<div>${button('shut', 'Cancel', 'Cancel')}${button('keep', 'Create', 'Create')}</div></div>`;
  };
  function live() { root.querySelector('[data-live]').textContent = line(); }
  function draw() {
    const from = root.querySelector('.scroll')?.scrollTop || 0;
    root.innerHTML = `<div class="phone"><div class="bar"><a class="icon" href="#now-playing" aria-label="Back">${icon('back')}</a>${top()}</div>
      <div class="scroll"><div class="pad" style="gap:4px"><h2 class="head">Now playing</h2>${row(s.songs[0], 0)}
      ${s.songs.length > 1 ? '<h2 class="head">Up next</h2>' : ''}
      ${s.songs.slice(1).map((song, i) => row(song, i + 1)).join('')}</div></div>
      <div class="mini"><span class="pic pic${s.songs[0].pic}" style="width:48px;height:48px;border-radius:8px;margin-right:12px"></span><div class="two-lines"><div class="t">${safe(s.songs[0].title)}</div><div class="s">${safe(s.songs[0].artist)}</div></div>
      <span class="icon">${icon('previous')}</span>${button('play', 'Play or pause', icon(s.playing ? 'pause' : 'play'), 'class="icon"')}${button('next', 'Next', icon('skip'), 'class="icon"')}</div>
      <div class="nav">${[['home', 'Home'], ['library', 'Library'], ['list', 'Playlists'], ['gear', 'Settings']].map(([name, text]) => `<span>${icon(name, 22)}${text}</span>`).join('')}</div>
      ${s.toast ? `<div class="toast" role="status"><span>${safe(s.toast.text)}</span>${s.toast.undo ? button('undo', 'Undo', 'Undo') : ''}</div>` : ''}${over()}</div>`;
    root.querySelector('.scroll').scrollTop = from;
    live();
  }
  let moved = false;
  root.addEventListener('click', event => {
    if (moved) { moved = false; return; }
    const target = event.target.closest('[data-act]');
    if (target) return target.disabled || acts[target.dataset.act](Number(target.dataset.place));
    if (event.target.closest('.grip')) return;
    const place = Number(event.target.closest('[data-row]')?.dataset.row);
    if (place && !s.songs[place].gone) jump(place);
  });
  root.addEventListener('keydown', event => { if (event.key === 'Enter' && event.target.matches('input')) acts.keep(); });
  root.addEventListener('pointerdown', event => {
    moved = false;
    const lane = event.target.closest('[data-row]');
    const place = Number(lane?.dataset.row);
    if (!place) return;
    if (event.target.closest('.grip')) {
      let at = place;
      s.held = s.songs[place].id;
      draw();
      const move = ({ clientY }) => {
        const lanes = [...root.querySelectorAll('[data-row]')].slice(1);
        const over = lanes.find(one => { const box = one.getBoundingClientRect(); return clientY >= box.top && clientY <= box.bottom; });
        const to = Number(over?.dataset.row);
        if (!to || to === at) return;
        s.songs.splice(to, 0, s.songs.splice(at, 1)[0]);
        at = to; moved = true; draw();
      };
      const drop = () => { removeEventListener('pointermove', move); s.held = null; draw(); };
      addEventListener('pointermove', move);
      addEventListener('pointerup', drop, { once: true });
      return;
    }
    const card = lane.querySelector('.song'), x = event.clientX;
    let by = 0;
    const move = ({ clientX }) => {
      by = Math.min(0, clientX - x);
      if (Math.abs(clientX - x) < 8 && !moved) return;
      moved = true;
      lane.classList.add('moving');
      card.style.transform = `translateX(${by}px)`;
    };
    const finish = () => {
      removeEventListener('pointermove', move);
      removeEventListener('pointerup', finish);
      removeEventListener('pointercancel', finish);
      if (by < -110) {
        lane.style.height = lane.offsetHeight + 'px';
        lane.style.transition = 'height .15s .18s, opacity .15s .18s';
        card.style.transition = 'transform .18s ease-in';
        card.style.transform = 'translateX(-100%)';
        requestAnimationFrame(() => { lane.style.height = 0; lane.style.opacity = 0; });
        return setTimeout(() => remove(place), 340);
      }
      card.style.transition = 'transform .15s';
      card.style.transform = '';
      lane.classList.remove('moving');
    };
    addEventListener('pointermove', move);
    addEventListener('pointerup', finish);
    addEventListener('pointercancel', finish);
  });
  setInterval(() => {
    if (s.playing && ++s.elapsed >= s.songs[0].seconds) { s.elapsed = s.songs[0].seconds; if (s.songs.length > 1) next(); else s.playing = false; }
    live();
  }, 1000);
  return start;
}

const starts = Object.entries(poses).flatMap(([pose, text]) => {
  const figure = document.createElement('figure');
  figure.id = pose;
  figure.innerHTML = `<figcaption>${text}</figcaption><div class="frame dark"></div><div class="frame light"></div>`;
  document.getElementById('queue-phones').append(figure);
  return [...figure.querySelectorAll('.frame')].map(frame => phone(frame, pose));
});
const choice = document.getElementById('queue-kind');
const restart = () => starts.forEach(start => start(choice.value));
choice.onchange = restart;
restart();
if (location.hash.startsWith('#queue')) document.querySelector(location.hash)?.scrollIntoView();
