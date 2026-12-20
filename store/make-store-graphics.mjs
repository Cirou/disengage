// Compone icona, feature graphic e screenshot per il Play Store e per cirou.app.
// Uso: node store/make-store-graphics.mjs
// Le catture di partenza sono in artifacts/rawshots (emulatore a 1080x1920). Servono Edge e ffmpeg.
import { execFileSync } from 'node:child_process';
import { mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { pathToFileURL } from 'node:url';

const root = resolve(import.meta.dirname, '..');
const out = join(root, 'artifacts', 'store');
const edge = 'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe';
const font = pathToFileURL(resolve(root, '../cirou-studio/site/assets/fonts/urbanist.woff2'));
const work = join(tmpdir(), 'disengage-store');
mkdirSync(work, { recursive: true });

// Stesse forme di res/drawable/ic_foreground.xml.
const shapes = [...readFileSync(join(root, 'app/src/main/res/drawable/ic_foreground.xml'), 'utf8')
  .matchAll(/<path[^>]+>/g)].map(([path]) => {
  const get = (name, or) => path.match(new RegExp(`android:${name}="([^"]+)"`))?.[1] ?? or;
  return `<path d="${get('pathData')}" fill="${get('fillColor', 'none')}" stroke="${get('strokeColor', 'none')}" stroke-width="${get('strokeWidth', 0)}" stroke-linecap="${get('strokeLineCap', 'butt')}" stroke-linejoin="${get('strokeLineJoin', 'miter')}"/>`;
}).join('');
const logo = (size) => `<svg width="${size}" height="${size}" viewBox="18 18 72 72">${shapes}</svg>`;

const css = `@font-face{font-family:Urbanist;src:url("${font}");font-weight:100 900}
*{margin:0;box-sizing:border-box}html,body{overflow:hidden}body{font-family:Urbanist;color:#FAF7F1;background:#1F4D3F}`;

function render(file, width, height, body, extra = '', alpha = false) {
  const html = join(work, 'page.html');
  const raw = join(work, 'raw.png');
  rmSync(raw, { force: true });
  writeFileSync(html, `<!doctype html><meta charset="utf-8"><style>${css}body{width:${width}px;height:${height}px}${extra}</style>${body}`);
  // Finestra più alta del necessario: in headless una parte va persa per la cornice.
  execFileSync(edge, ['--headless=new', '--disable-gpu', '--hide-scrollbars', '--allow-file-access-from-files',
    `--user-data-dir=${join(work, 'profile')}`, '--force-device-scale-factor=1', `--window-size=${width},${height + 200}`,
    '--virtual-time-budget=3000', `--screenshot=${raw}`, pathToFileURL(html).href], { stdio: 'ignore' });
  execFileSync('ffmpeg', ['-v', 'error', '-y', '-i', raw, '-vf', `crop=${width}:${height}:0:0`,
    '-pix_fmt', alpha ? 'rgba' : 'rgb24', join(out, file)]);
  console.log(file);
}

mkdirSync(out, { recursive: true });
render('icon_512.png', 512, 512, logo(512), '', true);

const texts = {
  en: {
    tagline: 'A pause before you scroll',
    shots: [['w1', 'A pause before you scroll'], ['pick', 'Decide how long you stay'], ['home', 'One daily budget for all your apps'],
      ['rules', 'Stricter today, looser tomorrow'], ['priv', 'Everything stays on your phone']],
  },
  it: {
    tagline: 'Una pausa prima di scorrere',
    shots: [['w1', 'Una pausa prima di scorrere'], ['pick', 'Decidi tu quanto restare'], ['home', 'Un solo budget per tutte le app'],
      ['rules', 'Più severo subito, più morbido domani'], ['priv', 'Tutto resta sul tuo telefono']],
  },
};

for (const [lang, t] of Object.entries(texts)) {
  mkdirSync(join(out, 'screenshots', lang), { recursive: true });
  render(`feature_graphic_${lang}.png`, 1024, 500,
    `<main>${logo(330)}<div><h1>Disengage</h1><p>${t.tagline}</p></div></main>`,
    'main{height:100%;display:flex;align-items:center;justify-content:center;gap:24px;padding-right:40px}h1{font-size:112px;font-weight:800;letter-spacing:-2px;line-height:1.1}p{font-size:42px;font-weight:500;color:#DCE8DF}');
  t.shots.forEach(([src, caption], i) => render(
    `screenshots/${lang}/0${i + 1}_${src}.png`, 1080, 1920,
    `<h1>${caption}</h1><img src="${pathToFileURL(join(root, 'artifacts', 'rawshots', `${lang}_${src}.png`))}">`,
    `body{display:flex;flex-direction:column;align-items:center}h1{height:300px;width:960px;display:flex;align-items:center;justify-content:center;text-align:center;font-size:78px;font-weight:800;line-height:1.1;letter-spacing:-1px;text-wrap:balance}img{width:886px;height:1575px;border-radius:48px;box-shadow:0 12px 40px #0006}`,
  ));
}
