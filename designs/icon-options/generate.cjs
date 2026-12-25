const fs = require('fs');
const dir='designs/icon-options';
const shape=[
'M54 24 C69 28 81 40 82 55 L78 72 C74 53 63 41 46 37 Z',
'M45 30 C62 34 75 46 77 64 L72 77 C68 57 56 46 37 43 Z',
'M37 37 C54 40 69 52 72 72 L67 79 C62 62 49 53 30 53 Z',
'M31 47 C47 46 62 57 67 77 L61 79 C54 65 43 61 27 66 Z',
'M28 61 C40 55 54 61 62 77 C49 70 37 72 28 80 C24 76 24 68 28 61 Z'];
const cyber=[
['Neon Circuit','#080b19',['#00f5ea','#ff29cf','#ffee27','#ff7831','#fc306b'],'circuit'],
['Night Runner','#0b0d17',['#f9ff36','#ffdd00','#ff334f','#f735a3','#03e6ef'],'slash'],
['Laser Edge','#101022',['#00eaff','#685cff','#fc2ce1','#fd315d','#ffde41'],'outline'],
['Glitch Shift','#0b0a17',['#01fff1','#25d2f8','#fd37c9','#f43960','#ffd732'],'glitch'],
['Chrome Grid','#101529',['#e2f9ff','#62eaff','#e8eaf4','#b043f2','#ff4ea4'],'grid'],
['Toxic Signal','#101700',['#dcff21','#9dff16','#00eac6','#04bee9','#fa45ae'],'circuit'],
['Electric Sunset','#170d20',['#01f5f2','#b148f8','#ff46c5','#ff5d50','#ffbe19'],'sun'],
['Neon Blueprint','#091325',['#0bf4ff','#24b9ff','#45dff4','#fc50d4','#f3f76a'],'outline']];
const holo=[
['Prism Glass','#15162b',['#76fbff','#86c6ff','#d3a3ff','#ffb6e8','#96f9f2'],'glass'],
['Opal','#20203a',['#d7ffff','#a9e9ff','#d9b6ff','#ffaed9','#c7f8e5'],'spark'],
['Iridescent Chrome','#101a2a',['#e9ffff','#71f8f4','#a69dff','#ff92d7','#c8f8ff'],'chrome'],
['Hologram Beam','#071d2b',['#6cfff1','#20e2ff','#74adff','#c199ff','#f6a9fa'],'beam'],
['Pearl Aurora','#25304b',['#b9fff2','#91e9ff','#c4b7ff','#ffbee4','#fff0f9'],'spark'],
['Spectrum Foil','#18182b',['#9ffff5','#7dcaff','#bb9dff','#ff9bc9','#fef3b3'],'foil'],
['Crystal Light','#182339',['#c7fffd','#9ae7ff','#b1baff','#f7b9ff','#dcf8ff'],'crystal'],
['Midnight Holo','#0a1025',['#65f4ff','#6499ff','#c780ff','#ff82de','#b0ffeb'],'glass']];
function icon(item,index,group){
 let [name,bg,c,style]=item, paths='';
 let defs=`<linearGradient id="bg" x2="1" y2="1"><stop stop-color="${bg}"/><stop offset="1" stop-color="${group==='holo'?'#33405d':'#11131f'}"/></linearGradient><linearGradient id="shine" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#fff" stop-opacity=".9"/><stop offset=".30" stop-color="#fff" stop-opacity="0"/><stop offset=".58" stop-color="#fff" stop-opacity=".38"/><stop offset="1" stop-color="#fff" stop-opacity="0"/></linearGradient>`;
 let back='';
 if(style==='circuit') back=`<path d="M11 31H22L29 38 M12 76H20L26 70 M74 22H86V33 M80 70L87 77H95" stroke="${c[0]}" stroke-width="1.5" fill="none" opacity=".65"/><g fill="${c[1]}"><circle cx="11" cy="31" r="2"/><circle cx="12" cy="76" r="2"/><circle cx="86" cy="33" r="2"/><circle cx="95" cy="77" r="2"/></g>`;
 if(style==='slash') back=`<path d="M9 75L28 56 M77 25L96 6 M83 87L99 71" stroke="#f7ec1a" stroke-width="4" opacity=".55"/><path d="M13 20H33 M75 89H95" stroke="#00efff" stroke-width="2"/>`;
 if(style==='grid') back=`<path d="M0 77H108 M0 86H108 M0 95H108 M13 108L43 70 M35 108L48 70 M73 108L60 70 M95 108L65 70" stroke="#fe39c8" stroke-width=".7" opacity=".45"/>`;
 if(style==='sun') back=`<circle cx="55" cy="55" r="39" fill="none" stroke="#ff5ac1" stroke-width="2" opacity=".55"/><path d="M8 74H24 M84 74H100" stroke="#00eefa" stroke-width="2"/>`;
 if(style==='beam') back=`<path d="M24 4L9 104 M84 4L99 104" stroke="#62fcff" stroke-width="5" opacity=".13"/><path d="M10 88H98" stroke="#5ffff5" opacity=".45"/>`;
 if(style==='crystal') back=`<path d="M54 9L96 54 54 99 12 54Z" stroke="#a2f7ff" stroke-width="1.5" fill="none" opacity=".5"/>`;
 if(style==='glitch') back=`<path d="M14 33H30 M76 44H94 M11 69H23 M80 74H97" stroke="#00f9ff" stroke-width="3"/><path d="M15 37H26 M82 48H98 M10 73H20" stroke="#fa3fb5" stroke-width="2"/>`;
 shape.forEach((d,i)=>{ paths+=`<path d="${d}" fill="${c[i]}" ${style==='outline'?'stroke="#e4ffff" stroke-width=".9"':''}/>`; });
 if(group==='holo') paths+=shape.map(d=>`<path d="${d}" fill="url(#shine)"/>`).join('');
 if(style==='foil'||style==='chrome') paths+=`<path d="M28 55Q48 48 70 71 M39 37Q59 39 77 62" fill="none" stroke="#fff" stroke-width="1.2" opacity=".8"/>`;
 if(style==='spark'||style==='glass'||style==='crystal') paths+=`<path d="M79 21l1.8 5.2L86 28l-5.2 1.8L79 35l-1.8-5.2L72 28l5.2-1.8Z M27 27l.9 2.7L30.5 30l-2.6 1L27 34l-1-3-2.5-1 2.5-.3Z" fill="#fff" opacity=".95"/>`;
 if(style==='outline') paths+=`<path d="M45 30C62 34 75 46 77 64 M31 47C47 46 62 57 67 77" stroke="#fff" stroke-width="1.3" fill="none"/>`;
 return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108"><defs>${defs}</defs><rect width="108" height="108" rx="27" fill="url(#bg)"/>${back}<g transform="translate(-5 -5) scale(1.11)">${paths}</g></svg>`;
}
for (const [group,items] of [['cyberpunk',cyber],['holo',holo]]) {items.forEach((item,i)=>fs.writeFileSync(`${dir}/${group}-${i+1}.svg`,icon(item,i,group)));}
const section=(title,arr,group)=>`<h2>${title}</h2><div class="grid">${arr.map((it,i)=>`<div class="card"><img src="${group}-${i+1}.svg"><div class="label"><b>${group==='holo'?'H':'C'}${i+1}</b><span>${it[0]}</span></div></div>`).join('')}</div>`;
fs.writeFileSync(`${dir}/choices.html`,`<!doctype html><html><head><meta charset="utf-8"><style>*{box-sizing:border-box}body{margin:0;padding:34px 42px;background:#0c1020;color:#f5f6ff;font:16px Segoe UI,sans-serif}h1{margin:0 0 8px;font-size:28px}p{margin:0 0 26px;color:#aeb8cd}h2{margin:24px 0 15px;font-size:22px}.grid{display:grid;grid-template-columns:repeat(4,1fr);gap:14px}.card{background:#171e32;border:1px solid #303c56;border-radius:15px;padding:13px;display:flex;align-items:center;gap:14px}.card img{width:98px;height:98px;border-radius:24px}.label{display:flex;flex-direction:column;gap:5px}.label b{color:#fff;font-size:20px}.label span{font-size:14px;color:#c2cde0}</style></head><body><h1>Chromora · launcher icon concepts</h1><p>Each option uses Chromora’s layered mark. Choose one C and one H.</p>${section('Cyberpunk',cyber,'cyberpunk')}${section('Holo',holo,'holo')}</body></html>`);
