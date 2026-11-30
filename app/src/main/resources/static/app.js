const view = document.querySelector('#view');
const message = document.querySelector('#message');
let game = null, busy = false, fateNotice = false, names = ['Игрок 1','Игрок 2','Игрок 3'];
let roster = [], characterIds = [];
const esc = value => String(value ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
function tell(text='', error=false) { message.textContent=text; message.className=error?'error':''; }
async function api(path, options={}) {
  const response=await fetch('/api'+path,{...options,headers:{'Content-Type':'application/json',...options.headers}});
  if (!response.ok) { const error=await response.json().catch(()=>({})); throw new Error(error.message || `Ошибка HTTP ${response.status}`); }
  return response.status===204?null:response.json();
}
function navigate(path) { if(location.hash===path) route(); else location.hash=path; }
function home() { view.innerHTML=`<div class="hero"><p class="muted">Цифровой помощник настольной игры</p><h1>Волшебный БУМ</h1><p>Правила и счётчики партии в одном месте.</p></div><div class="panel"><h2>Новая партия</h2><p class="muted">3–8 игроков · выбор персонажей</p><a class="button primary" href="#new">Начать игру</a></div><div class="panel"><h2>Сохранённые партии</h2><p class="muted">Продолжите игру с того же места.</p><a class="button" href="#saved">Открыть партии</a></div><div class="panel"><h2>Правила игры</h2><a class="button" href="#rules">Читать правила</a></div>`; }
async function setup() {
  view.innerHTML='<h1>Новая партия</h1><p class="muted">Загрузка персонажей…</p>';
  const characters=await api('/characters');
  if(location.hash!=='#new')return;
  roster=characters; characterIds=names.map(()=>null);
  view.innerHTML=`<h1>Новая партия</h1><form id="setup" class="panel"><label>Количество игроков<select id="count">${Array.from({length:6},(_,i)=>`<option ${i+3===names.length?'selected':''}>${i+3}</option>`).join('')}</select></label><div id="names"></div><label>Первый ход<select id="first"></select></label><p class="muted">Расположите игроков по порядку вправо от первого места. Можно выбрать персонажей или оставить случайное распределение.</p><button class="primary" type="submit">Создать партию</button></form>`;
  renderNames();
}
function readNames(){return [...document.querySelectorAll('.name-input')].map(el=>el.value)}
function readCharacters(){return [...document.querySelectorAll('.character-select')].map(el=>el.value||null)}
function updateCharacterOptions(){
  characterIds=readCharacters();
  document.querySelectorAll('.character-select').forEach((el,i)=>{
    for(const option of el.options)option.disabled=!!option.value&&characterIds.some((id,j)=>j!==i&&id===option.value);
  });
}
function renderNames(){
  const first=document.querySelector('#first'), previous=first.value;
  document.querySelector('#names').innerHTML=names.map((name,i)=>`<div class="setup-player"><label>Игрок ${i+1}<input class="name-input" maxlength="40" required value="${esc(name)}"></label><label>Персонаж<select class="character-select"><option value="">Случайный персонаж</option>${roster.map(c=>`<option value="${esc(c.id)}" ${characterIds[i]===c.id?'selected':''}>${esc(c.name)}</option>`).join('')}</select></label></div>`).join('');
  first.innerHTML='<option value="">Случайный игрок</option>'+names.map((_,i)=>`<option value="${i}">Игрок ${i+1}</option>`).join('');
  first.value=previous!==''&&Number(previous)<names.length?previous:'';
  updateCharacterOptions();
}
function rules(){view.innerHTML=`<h1>Правила игры</h1><p><a class="button" href="rules.pdf" target="_blank" rel="noopener">Открыть оригинальный PDF</a></p><object class="pdf" data="rules.pdf" type="application/pdf"><p>В этом браузере используйте ссылку выше.</p></object>`;}
function winner(g){const alive=g.players.filter(p=>p.health>0);return alive.length===1?alive[0]:null;}
async function saved(){const games=await api('/games');view.innerHTML=`<h1>Сохранённые партии</h1><p class="muted">Партии доступны в этом браузере. Не удаляйте cookies сайта, если хотите продолжить игру.</p>${games.length?games.map(g=>`<div class="panel saved"><div><h2>${esc(g.players.map(p=>p.name).join(', '))}</h2><small>${esc(new Date(g.updatedAt).toLocaleString('ru-RU'))} · ${g.finished?'Завершена':'В процессе'}${g.finished&&winner(g)?' · Победитель: '+esc(winner(g).name):''}</small></div><a class="button" href="#game/${esc(g.id)}">Открыть</a><button class="danger" data-delete="${esc(g.id)}">Удалить</button></div>`).join(''):'<p class="muted">Пока нет сохранённых партий.</p>'}`;}
const actionButton=(title,type,seat=null,amount=null,disabled=false,css='')=>`<button class="${css}" data-type="${type}" ${seat===null?'':`data-seat="${seat}"`} ${amount===null?'':`data-amount="${amount}"`} ${disabled?'disabled':''}>${title}</button>`;
function playerCard(p,g){
  const disabled=g.finished, dead=p.health===0, bard=p.character.id==='bard';
  return `<article class="player ${g.currentSeat===p.seat?'current':''} ${dead?'dead':''}" style="--accent:${esc(p.character.color)}">
    <small class="player-name">${esc(p.name)}${g.currentSeat===p.seat?' <span class="turn-badge">Ходит</span>':''}</small><h3>${esc(p.character.name)}</h3>
    <div class="hp">${p.health}</div><div class="center muted">${dead?'Выбыл':'Здоровье'}</div>
    <div class="player-bottom">
    ${bard?`<div class="resource notes-resource"><div class="notes-heading"><span>Ноты</span><strong>${p.notes??0} / 8</strong></div><div class="notes-controls">${[-8,-5,-1,1].map(delta=>actionButton(delta>0?'+1':'−'+Math.abs(delta),'NOTES_DELTA',p.seat,delta,disabled||(delta<0?(p.notes??0)===0:(p.notes??0)>=8))).join('')}</div></div>`:''}
    <div class="health-controls">${actionButton('−2','HEALTH',p.seat,-2,disabled||dead)}${actionButton('−1','HEALTH',p.seat,-1,disabled||dead)}${actionButton('+1','HEALTH',p.seat,1,disabled||p.health>=20)}${actionButton('+2','HEALTH',p.seat,2,disabled||p.health>=20)}</div>
    <div class="controls player-actions">${actionButton('БУМ','BOOM',p.seat,null,disabled||dead)}${actionButton('Передать ход','SET_TURN',p.seat,null,disabled||dead||g.currentSeat===p.seat)}</div>
    </div>
  </article>`;
}
function boomDialog(seat){
  const p=game.players.find(p=>p.seat===seat), ronin=p.character.id==='ronin';
  const dialog=document.querySelector('#boom-dialog');
  const stepper=(label,id,value)=>`<div class="boom-row"><label for="${id}">${label}</label><div class="stepper"><button type="button" data-step="-1" data-for="${id}" aria-label="Уменьшить: ${label}">−</button><input id="${id}" type="number" min="0" max="20" step="1" required value="${value}"><button type="button" data-step="1" data-for="${id}" aria-label="Увеличить: ${label}">+</button></div></div>`;
  dialog.innerHTML=`<form id="boom-form" data-seat="${seat}"><h2>БУМ · ${esc(p.character.name)}</h2><p class="muted">${esc(p.name)}</p>${ronin?stepper('Понижение здоровья цели','boom-damage',5)+'<p class="muted">Цель — живой соперник с наибольшим здоровьем; при равенстве ближайший справа.</p>':stepper('Потеря здоровья соперников','boom-damage',2)}${stepper('Исцеление игрока','boom-healing',1)}<p class="muted">${ronin?'Возьмите 4 карты из стопки без урона.':'Возьмите 7 карт из стопки без урона.'} Счётчик судьбы не меняется.</p><div class="controls"><button type="button" data-cancel-boom>Отмена</button><button class="primary" type="submit">Подтвердить БУМ</button></div></form>`;
  dialog.showModal();
}
function renderGame(){view.closest('main').classList.add('game-layout');const g=game,w=winner(g),current=g.players.find(p=>p.seat===g.currentSeat);view.innerHTML=`<div class="turn"><h1>Партия</h1><small>${g.players.length} игроков · ${g.finished?'Завершена':'Автосохранение'}</small></div>${w?`<div class="panel"><h2>Победитель: ${esc(w.name)}</h2><p class="muted">${g.finished?'Результат сохранён.':'Если эффекты разрешены, завершите партию. При необходимости здоровье можно скорректировать.'}</p>${g.finished?actionButton('Возобновить','REOPEN'):actionButton('Завершить партию','FINISH',null,null,false,'primary')}</div>`:''}<div class="game-dashboard"><section class="panel center fate-panel"><div class="fate-label">СЧЁТЧИК СУДЬБЫ</div><div class="fate">${[1,2,3].map(n=>actionButton(n,'SET_FATE',null,n,g.finished,n===g.fate?'selected':'')).join('')}</div>${actionButton('Продвинуть счётчик судьбы','FATE',null,null,g.finished,'primary')}<div class="fate-notice ${fateNotice?'visible':''}" role="status" aria-live="polite">${fateNotice?'Возьмите карту судьбы!':''}</div></section><section class="panel turn turn-panel"><div class="turn-info"><div class="turn-label">Текущий ход</div><h2>${esc(current?.name??'Нет живых игроков')}</h2><div class="turn-direction">Направление: ${g.direction===1?'→ вправо':'← влево'}</div></div><div class="controls turn-controls">${actionButton('Сменить направление','REVERSE',null,null,g.finished)}${actionButton('Следующий ход','NEXT',null,null,g.finished,'primary')}</div></section></div><div class="grid player-grid" data-count="${g.players.length}">${g.players.map(p=>playerCard(p,g)).join('')}</div><p class="muted" style="margin-top:16px">Изменения сохраняются автоматически. Эффекты физических карт и индивидуальные модификаторы учитываются вручную.</p>${g.finished&&!w?actionButton('Возобновить','REOPEN'):''}<dialog id="boom-dialog" class="boom-dialog"></dialog>`;}
async function route(){view.closest('main').classList.remove('game-layout');tell();fateNotice=false; const hash=location.hash||'#home';try{if(hash==='#new')await setup();else if(hash==='#rules')rules();else if(hash==='#saved')await saved();else if(hash.startsWith('#game/')){game=await api('/games/'+encodeURIComponent(hash.slice(6)));renderGame();}else home();}catch(e){tell(e.message,true);view.innerHTML='<a class="button" href="#home">На главную</a>';}}
async function action(type,seat,amount,extra={}){if(busy)return;busy=true;try{const result=await api('/games/'+game.id+'/actions',{method:'POST',body:JSON.stringify({type,seat,amount,...extra})});game=result.game;if(type==='FATE'||type==='SET_FATE')fateNotice=result.fateTriggered;renderGame();tell(result.fateTriggered?'':result.notice);}catch(e){tell(e.message,true);renderGame();}finally{busy=false;}}
view.addEventListener('change',e=>{const el=e.target;if(el.id==='count'){names=readNames();characterIds=readCharacters();const count=Number(el.value);names=Array.from({length:count},(_,i)=>names[i]??`Игрок ${i+1}`);characterIds=Array.from({length:count},(_,i)=>characterIds[i]??null);renderNames();}else if(el.classList.contains('character-select'))updateCharacterOptions();else if(el.dataset.resource)action(el.dataset.resource,Number(el.dataset.seat),Number(el.value));});
view.addEventListener('submit',async e=>{if(e.target.id==='boom-form'){e.preventDefault();if(busy||!e.target.reportValidity())return;const seat=Number(e.target.dataset.seat), healing=Number(document.querySelector('#boom-healing').value), damage=Number(document.querySelector('#boom-damage').value);document.querySelector('#boom-dialog').close();action('BOOM',seat,healing,{damage});return;}if(e.target.id!=='setup')return;e.preventDefault();if(busy)return;busy=true;try{names=readNames();const first=document.querySelector('#first').value;game=await api('/games',{method:'POST',body:JSON.stringify({names,firstSeat:first===''?null:Number(first),characterIds:readCharacters()})});navigate('#game/'+game.id);}catch(err){tell(err.message,true);}finally{busy=false;}});
view.addEventListener('click',async e=>{const b=e.target.closest('button');if(!b||busy)return;if(b.hasAttribute('data-cancel-boom')){document.querySelector('#boom-dialog').close();return;}if(b.dataset.step){const input=document.getElementById(b.dataset.for);input.value=Math.max(0,Math.min(20,(Number(input.value)||0)+Number(b.dataset.step)));return;}if(b.dataset.delete){if(!confirm('Удалить эту партию?'))return;busy=true;try{await api('/games/'+b.dataset.delete,{method:'DELETE'});await saved();tell('Партия удалена.');}catch(err){tell(err.message,true);}finally{busy=false;}return;}let {type,seat,amount}=b.dataset;if(!type)return;seat=seat===undefined?null:Number(seat);amount=amount===undefined?null:Number(amount);if(type==='BOOM'){boomDialog(seat);return;}action(type,seat,amount);});
window.addEventListener('hashchange',route);route();
