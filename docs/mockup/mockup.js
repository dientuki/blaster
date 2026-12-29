const root = document.documentElement;
const select = document.getElementById('theme');

function drawLight() {
  document.querySelectorAll('.frame.dark:not([data-fixed])').forEach(frame => {
    if (frame.nextElementSibling) return;
    const light = frame.cloneNode(true);
    light.classList.replace('dark', 'light');
    light.querySelectorAll('[name]').forEach(input => { input.name += '-light'; });
    light.querySelectorAll('[id]').forEach(({ id }) => {
      light.innerHTML = light.innerHTML.replaceAll(id, id + '-light');
    });
    frame.after(light);
  });
}

function remembered() {
  try { return localStorage.getItem('theme'); } catch { return null; }
}

function remember(theme) {
  try { localStorage.setItem('theme', theme); } catch { return; }
}

function show(theme) {
  if (theme !== 'dark') drawLight();
  root.dataset.theme = theme;
  select.value = theme;
  remember(theme);
  document.querySelectorAll('a[href*=".html"]').forEach(link => {
    const [page, place] = link.getAttribute('href').split('#');
    link.setAttribute('href', page.split('?')[0] + '?theme=' + theme + (place ? '#' + place : ''));
  });
}

const reloaded = performance.getEntriesByType('navigation')[0]?.type === 'reload';
const asked = new URLSearchParams(location.search).get('theme');
const wanted = (!reloaded && asked) || remembered() || asked;
show(['dark', 'light', 'both'].includes(wanted) ? wanted : 'dark');
select.onchange = () => show(select.value);
