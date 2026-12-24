// Web-only exercises. All station data comes from the same demo seed as the phone.
const carKey='gasstation.web.car.v1', logKey='gasstation.web.receipts.v1'
const car=readLocal(carKey)
const calc={
  fuel:Number.isInteger(car?.fuel)&&fuels[car.fuel]?car.fuel:0,
  litres:[20,40,60].includes(car?.litres)?car.litres:40,
  efficiency:Number.isFinite(car?.efficiency)&&car.efficiency>=1&&car.efficiency<=100?car.efficiency:12,
  mode:'range',optionsOpen:false,stops:[], extra:['',''], route:'', watchId:'', section:'compare'
}
const routes=[
  {name:'강남역 → 예술의전당', stops:[['A0009907',0.3],['A0009906',0.6],['A0009974',1.4]]},
  {name:'강남역 → 반포대교', stops:[['A0000866',0.4],['A0009905',1.1],['A0010207',1.6]]}
]
const calcTabs={compare:'두 곳 비교',trend:'가격 추이와 알림',book:'주유 기록'}
function calculator(){
  return `<section class="wrap calc">
    ${heading('주유 계산실','주유비를 비교하고 기록해 보세요.')}
    <nav class="subnav" aria-label="주유 계산실 메뉴">${Object.entries(calcTabs).map(([key,label])=>`<button data-section="${key}">${label}</button>`).join('')}</nav>
    <div id="workbench"></div>
  </section>`
}
function field(title,name,value,attrs=''){
  return `<label>${title}<input type="number" inputmode="decimal" name="${name}" value="${value}" ${attrs}></label>`
}
function fuelSelect(){
  return `<label>유종<select name="fuel">${catalog.fuel[2].map((name,i)=>`<option value="${i}" ${calc.fuel===i?'selected':''}>${name}</option>`).join('')}</select></label>`
}
function stationOptions(list,current,nameOnly=false){
  return list.map(item=>`<option value="${item.id}" ${item.id===current?'selected':''}>${item.name}${nameOnly&&item.id===current?'':' · '+won(item.value)}</option>`).join('')
}
function candidates(){
  const rows=query({...scene(),fuel:calc.fuel,radius:2,sort:1})
  if(!calc.route)return rows
  return routes[Number(calc.route)].stops.map(([id])=>rows.find(item=>item.id===id)).filter(Boolean)
}
function choosePair(mode=calc.mode){
  const rows=candidates().sort((a,b)=>a.value-b.value||a.meters-b.meters)
  if(mode==='custom'&&calc.stops.length===2&&calc.stops.every(id=>rows.some(item=>item.id===id))){
    calc.extra=calc.stops.map(detour)
    return
  }
  const cheapest=rows[0]
  const others=rows.slice(1)
  const highest=others.find(item=>item.value===rows.at(-1).value)
  const next=mode==='near'?others.sort((a,b)=>a.meters-b.meters)[0]:highest
  calc.mode=mode==='near'?'near':'range'
  calc.stops=[next?.id,cheapest?.id]
  calc.extra=calc.stops.map(id=>detour(id))
}
function detour(id){
  if(calc.route==='')return ''
  return routes[Number(calc.route)].stops.find(([key])=>key===id)?.[1]??''
}
const stationLabel=i=>i?'두 번째 주유소':'첫 번째 주유소'
function comparisonDesk(){
  const rows=candidates()
  const custom=calc.mode==='custom'
  const scope=calc.route===''?'강남역 반경 5km':routes[calc.route].name
  return `<div class="deskInputs carControls">
      ${fuelSelect()}
      <div class="fillAmount">주유량${volumeButtons(calc.litres,'fill')}</div>
      <label class="pairMode">비교 기준<select name="mode">
        <option value="range" ${calc.mode==='range'?'selected':''}>최고가와 최저가</option>
        <option value="near" ${calc.mode==='near'?'selected':''}>가까운 곳과 최저가</option>
        <option value="custom" ${custom?'selected':''}>직접 선택</option>
      </select></label>
      <button class="carOptions" aria-expanded="${calc.optionsOpen}" aria-controls="carOptions">
        ${icon('settings',18)} 연비·경로${icon('down',18)}
      </button>
    </div>
    <div id="carOptions" class="deskInputs" ${calc.optionsOpen?'':'hidden'}>
      ${field('평균 연비 (km/L)','efficiency',calc.efficiency,'required min="1" max="100" step="0.1"')}
      <label>경로<select name="route"><option value="">전체 주유소</option>
        ${routes.map((r,i)=>`<option value="${i}" ${calc.route===String(i)?'selected':''}>${r.name}</option>`).join('')}</select></label>
      <button class="deskButton" data-calc="car">${icon('save',18)} 내 차 설정 저장</button>
      <p class="localNote" role="status"></p>
    </div>
    ${rows.length<2?'<p class="emptyCalc">비교할 주유소가 부족해요. 연비·경로에서 전체 주유소를 선택하거나 유종을 바꿔 주세요.</p>':
      `<div class="comparison">
        <section id="difference" aria-live="polite"></section>
        <div class="pairCalc">${calc.stops.map((id,i)=>{
          const item=rows.find(x=>x.id===id)
          const role=custom?stationLabel(i):i?'최저가':calc.mode==='range'?'최고가':'가까운 곳'
          return `<article>
            <div class="stationChoice">${logo(item.brand)}
              <select name="stop${i}" aria-label="${stationLabel(i)} 변경">${stationOptions(rows,id,true)}</select>
            </div>
            <div class="stationCost">
              <div><span>${role} · ${(item.meters/1000).toFixed(1)}km</span><b>${won(item.value)}<small>/L</small></b></div>
              <div id="cost${i}"></div>
            </div>
            <div class="costBar" aria-hidden="true"><div></div></div>
          </article>`
        }).join('')}</div>
      </div>
      <details class="detours" ${calc.extra.some(x=>x!=='')?'open':''}>
        <summary>이동 연료비까지 비교하기${icon('down',20)}</summary>
        <p>평균 연비 <span id="efficiencyValue">${calc.efficiency}</span>km/L 기준이에요. 두 곳의 추가 거리를 입력하세요. 우회하지 않는 곳은 0을 입력하세요.</p>
        <div class="extraFields">${calc.extra.map((distance,i)=>field(stationLabel(i)+' (km)','extra'+i,distance,'placeholder="예: 0.5" min="0" max="999" step="0.1"')).join('')}</div>
      </details>
      <details><summary>계산 방법${icon('down',20)}</summary>
        <p>주유비는 리터당 가격에 주유량을 곱한 금액이에요. 이동 연료비는 추가 거리를 평균 연비로 나눈 뒤 리터당 가격을 곱해 원 단위로 반올림해요. 시간과 통행료는 제외해요.</p>
        <p>거리는 강남역에서의 직선거리예요. 가까운 곳은 최저가 주유소를 제외한 나머지 중 가장 가까운 곳이에요. 경로별 추가 거리는 가상의 예시예요.</p>
      </details>`}
    <div class="deskFoot"><small>${scope} · ${rows.length}곳 · 2026. 4. 18. 예시 가격</small>
      <button class="jump" data-calc="defaults">${icon('refresh',16)} 내 차 설정과 비교 초기화</button></div>`
}
const tripCost=(km,efficiency,price)=>Math.round(km/efficiency*price)
function calculate(){
  const result=main.querySelector('#difference')
  if(!result)return
  const rows=candidates()
  const stops=calc.stops.map(id=>rows.find(item=>item.id===id))
  const valid=[...main.querySelectorAll('.calc input')].every(input=>input.validity.valid)
  const withTrip=valid&&calc.extra.every(x=>x!=='')
  const drive=stops.map((item,i)=>withTrip?tripCost(Number(calc.extra[i]),calc.efficiency,item.value):0)
  const totals=stops.map((item,i)=>item.value*calc.litres+drive[i])
  const maxCost=Math.max(...totals)
  totals.forEach((total,i)=>{
    const cost=document.querySelector('#cost'+i)
    const bar=cost.closest('article').querySelector('.costBar div')
    cost.innerHTML=`<span>${withTrip?won(total-drive[i])+' + 이동 '+won(drive[i]):calc.litres+'L 주유비'}</span><b>${won(total)}</b>`
    bar.style.width=total/maxCost*100+'%'
    bar.classList.toggle('lowerCost',total<maxCost)
  })
  if(!valid){result.textContent='연비는 1~100, 추가 주행거리는 0~999 범위에서 소수 첫째 자리까지 입력해 주세요.';return}
  if(calc.stops[0]===calc.stops[1]){result.textContent='같은 주유소를 선택했어요. 다른 한 곳을 골라 주세요.';return}
  const perLitre=stops[0].value-stops[1].value
  const fuelGap=perLitre*calc.litres
  const gap=totals[0]-totals[1]
  const winner=gap>0?1:0
  const scope=calc.route===''?'강남역 반경 5km':routes[calc.route].name
  let reminder=''
  if(!withTrip&&calc.extra.some(x=>x!==''))reminder='두 곳의 거리를 모두 입력하면 이동 연료비도 반영돼요.'
  if(withTrip&&perLitre&&Math.sign(perLitre)!==Math.sign(gap)){
    reminder=`주유비만 보면 ${stationLabel(perLitre>0?1:0)}가 더 저렴해요.`
  }
  result.innerHTML=`<div class="estimate">
      <span>${scope} · ${rows.length}곳 예시 가격</span>
      <h2>${calc.litres}L ${withTrip?'최종 비용':'주유비'} 차이</h2>
      <strong class="${Math.abs(gap)>=100000?'largeGap':''}">${Math.abs(gap).toLocaleString('ko-KR')}<span>원</span></strong>
      <div class="unitGap">리터당 ${won(Math.abs(perLitre))} 차이${withTrip?' · 주유비 차이 '+won(Math.abs(fuelGap)):' · 이동 연료비 제외'}</div>
    </div>
    ${art('station')}
    <div class="winner">${gap?`더 저렴한 곳 <b>${stops[winner].name}</b>`:'두 곳의 비용이 같아요.'}
      ${reminder?`<div>${reminder}</div>`:''}</div>`
}
function trendDesk(){
  const stored=readLocal(prefKey)
  const s=scene('watch')
  if(remember&&typeof stored==='string')applyPreferences(s,new URLSearchParams(stored))
  s.fuel=calc.fuel
  const saved=query(s,true).filter(item=>item.value)
  const rows=saved.length?saved:query({...s,radius:2,brand:0,sort:1})
  const item=rows.find(x=>x.id===calc.watchId)||rows[0]
  calc.watchId=item.id
  const current=item.value, prior=current-(item.change||0)
  const key='gasstation.web.goal.'+calc.fuel+'.'+item.id
  const goal=readLocal(key)
  const goalPrice=Number.isInteger(goal)&&goal>0&&goal<=9999?goal:''
  const widgetRows=[item,...rows.filter(row=>row!==item)].slice(0,3)
  const change=item.change
  const movement=change==null?'이전 가격 없음':change===0?'변동 없음':`${Math.abs(change)}원 ${change>0?'상승':'하락'}`
  return `<div class="deskInputs trendControls">
      ${fuelSelect()}
      <label>${saved.length?'관심 주유소':'주변 주유소'}<select name="watchId">${stationOptions(rows,item.id)}</select></label>
      ${goLabel('관심 목록 체험','try/watch/day')}
    </div>
    <div class="resultBand"><div><span>${choice(s,'fuel')} · 현재 가격</span><h2>${item.name}</h2></div>
      <strong>${won(current)}<span>/L</span></strong></div>
    <div class="trendGrid">
      <section><h2>가격 변동</h2>
        <div class="movement ${change>0?'higher':change<0?'lower':''}">${change?icon(change>0?'rise':'fall',19,true):''}${movement}</div>
        ${change==null?'<p>가격이 한 번만 기록됐어요.</p>':`<div class="priceHistory"><span>직전 <b>${won(prior)}</b></span>${icon('arrow',18)}<span>현재 <b>${won(current)}</b></span></div>`}
        <small>2026. 4. 18. 기준 예시 가격과 변동액이에요.</small>
      </section>
      <section><h2>목표 가격 알림</h2>
        <form id="targetForm" data-key="${key}" data-price="${current}">
          ${field('목표 가격 (원/L)','goal',goalPrice,'required min="1" max="9999" step="1" placeholder="예: 1980"')}
          <button class="deskButton">목표 설정</button>
          <button type="button" class="jump" data-calc="clearGoal" ${goalPrice?'':'hidden'}>해제</button>
        </form>
        <p role="status" id="goalStatus">${goalPrice?goalText(current,goalPrice):''}</p>
        <small>목표는 이 브라우저에 저장돼요. 실시간 알림 없이 이 화면에서만 도달 여부를 확인할 수 있어요.</small>
      </section>
    </div>
    <details><summary>홈 화면 위젯 미리보기${icon('down',20)}</summary>
      <div class="widget">${wordmark}<p>${choice(s,'fuel')} · 데모 가격</p>
        ${widgetRows.map(row=>`<div><span>${row.name}</span><b>${won(row.value)}</b></div>`).join('')}
      </div>
      <p>웹 전용 미리보기예요. 휴대폰에는 설치되지 않아요.</p>
    </details>
    <div class="deskFoot"><small>${saved.length?(remember?'이 기기에 저장한 관심 목록이에요.':'예시 관심 목록이에요. 체험 도구에서 기억하기를 켜면 내 관심 목록을 볼 수 있어요.'):'관심 주유소에 가격이 없어 주변 주유소를 표시해요.'}</small></div>`
}
const goalText=(value,target)=>value<=target?`목표 도달! 현재 ${won(value)}으로 목표 가격 이하예요.`:`목표까지 리터당 ${won(value-target)} 더 내려야 해요.`
function receipts(){
  const data=readLocal(logKey)
  return Array.isArray(data)?data.filter(r=>/^\d{4}-\d{2}-\d{2}$/.test(r?.date)&&typeof r.date==='string'&&Number.isFinite(r.amount)&&r.amount>0&&Number.isInteger(r.price)&&r.price>0):[]
}
const padDate=n=>String(n).padStart(2,'0')
function todayKey(){
  const now=new Date()
  return `${now.getFullYear()}-${padDate(now.getMonth()+1)}-${padDate(now.getDate())}`
}
function koreanDate(key){
  const [year,month,day]=key.split('-').map(Number)
  return `${year}년 ${month}월${day?' '+day+'일':''}`
}
function dateControl(name,value){
  return `<div class="dateControl"><span id="${name}Label">${name==='date'?'주유일':'조회 월'}</span>
    <input type="hidden" name="${name}" value="${value}">
    <button type="button" data-picker="${name}" aria-labelledby="${name}Label ${name}Value" aria-haspopup="dialog">
      <span id="${name}Value">${koreanDate(value)}</span>${icon('calendar',19)}
    </button>
  </div>`
}
function setDateKey(input,key){
  input.value=key
  document.querySelector('#'+input.name+'Value').textContent=koreanDate(key)
  if(input.name==='month')renderReceipts()
}
function openCalendar(input){
  const dialog=main.querySelector('#calendar')
  const today=todayKey()
  const monthOnly=input.name==='month'
  let [year,month]=input.value.split('-').map(Number)
  let months=monthOnly
  function draw(){
    const key=year+'-'+padDate(month)
    const name=months?'연도':'달'
    const label=months?year+'년':koreanDate(key)
    const first=months?0:new Date(year,month-1,1).getDay()
    const count=months?12:new Date(year,month,0).getDate()
    const atEnd=!monthOnly&&(months?year>=Number(today.slice(0,4)):key>=today.slice(0,7))
    const options=Array.from({length:count},(_,i)=>{
      const value=months?year+'-'+padDate(i+1):key+'-'+padDate(i+1)
      const selected=input.value.startsWith(value)
      const future=!monthOnly&&value>today.slice(0,value.length)
      return `<button data-pick="${value}" aria-label="${koreanDate(value)}" aria-pressed="${selected}" ${future?'disabled':''}>${i+1}${months?'월':''}</button>`
    }).join('')
    dialog.innerHTML=`<div class="calendarHead">
        <h2 id="calendarTitle">${monthOnly?'조회 월 선택':'주유일 선택'}</h2>
        <button data-step="close" aria-label="닫기">${icon('close',21)}</button>
      </div>
      <div class="calendarNav">
        <button data-step="-1" aria-label="이전 ${name}" ${year===1000&&(months||month===1)?'disabled':''}>${icon('right',19)}</button>
        ${months?`<b aria-live="polite">${label}</b>`:`<button data-step="months" aria-label="${label} 월 변경">${label} ${icon('down',17)}</button>`}
        <button data-step="1" aria-label="다음 ${name}" ${atEnd||year===9999?'disabled':''}>${icon('right',19)}</button>
      </div>
      <div class="calendarGrid ${months?'months':'days'}">
        ${months?'':Array.from('일월화수목금토',d=>`<span>${d}</span>`).join('')}
        ${'<span></span>'.repeat(first)}${options}
      </div>
      <button class="calendarToday" data-step="today">${monthOnly?'이번 달':'오늘'}</button>`
  }
  function choose(key){
    setDateKey(input,key)
    dialog.close()
  }
  dialog.onkeydown=e=>{
    if(!e.target.hasAttribute('data-pick'))return
    const columns=months?3:7
    const move={ArrowLeft:-1,ArrowRight:1,ArrowUp:-columns,ArrowDown:columns}[e.key]
    if(!move)return
    e.preventDefault()
    const cells=[...dialog.querySelectorAll('[data-pick]')]
    cells[cells.indexOf(e.target)+move]?.focus()
  }
  dialog.onclick=e=>{
    const button=e.target.closest('button')
    if(!button)return
    const {step,pick}=button.dataset
    if(step==='close'){dialog.close();return}
    if(step==='today'){choose(monthOnly?today.slice(0,7):today);return}
    if(pick){
      if(monthOnly||!months){choose(pick);return}
      month=Number(pick.slice(5))
      months=false
    }else if(step==='months')months=true
    else if(months)year+=Number(step)
    else{
      const next=new Date(year,month-1+Number(step),1)
      year=next.getFullYear()
      month=next.getMonth()+1
    }
    draw()
    const nav=dialog.querySelector(`[data-step="${step}"]:enabled`)
    const selected=dialog.querySelector('[aria-pressed=true]')
    const target=nav||selected||dialog.querySelector('[data-pick]:enabled')
    target.focus()
  }
  draw()
  dialog.showModal()
  dialog.querySelector('[aria-pressed=true]')?.focus()
}
function bookDesk(){
  const today=todayKey()
  return `<form id="receiptForm" class="deskInputs">
      ${dateControl('date',today)}
      ${field('주유량 (L)','amount',calc.litres,'required min="0.01" max="999" step="0.01"')}
      ${field('단가 (원/L)','price','','required min="1" max="9999" step="1" placeholder="예: 1980"')}
      <button class="deskButton">${icon('add',18)} 기록 추가</button>
    </form>
    <div class="resultBand">${dateControl('month',today.slice(0,7))}
      <div id="monthTotal" aria-live="polite"></div></div>
    <div id="receipts"></div>
    <div class="deskFoot"><small>주유 기록은 이 브라우저에만 저장돼요.</small></div>
    <dialog id="calendar" aria-labelledby="calendarTitle" closedby="any"></dialog>`
}
function renderReceipts(){
  const month=main.querySelector('[name=month]').value
  const list=receipts().map((r,i)=>({...r,i,total:Math.round(r.amount*r.price)})).filter(r=>r.date.slice(0,7)===month).sort((a,b)=>b.date.localeCompare(a.date))
  const litres=list.reduce((sum,r)=>sum+r.amount,0).toLocaleString('ko-KR',{maximumFractionDigits:2})
  document.querySelector('#monthTotal').innerHTML=month?`<span>주유 ${list.length}건 · ${litres}L</span><strong>${won(list.reduce((sum,r)=>sum+r.total,0))}</strong>`:''
  document.querySelector('#receipts').innerHTML=list.length?`<h2>주유 내역</h2>${list.map(r=>`<div class="receipt">
      <span>${koreanDate(r.date)}</span><span>${r.amount}L × ${won(r.price)}</span><b>${won(r.total)}</b>
      <button data-remove="${r.i}" aria-label="${koreanDate(r.date)} 기록 삭제">삭제</button>
    </div>`).join('')}`:`<div class="emptyBook">${icon('pump',32)}<h2>${month?'이달의 주유 기록이 없어요':'조회할 월을 선택하세요'}</h2>
      ${month?'<p>영수증의 주유량과 단가를 입력하면 월별 합계를 볼 수 있어요.</p>':''}</div>`
}
function drawDesk(){
  main.querySelectorAll('[data-section]').forEach(b=>b.setAttribute('aria-pressed',b.dataset.section===calc.section))
  document.querySelector('#workbench').innerHTML=({compare:comparisonDesk,trend:trendDesk,book:bookDesk})[calc.section]()
  if(calc.section==='compare')calculate()
  if(calc.section==='book')renderReceipts()
}
function initCalculator(){
  const picked=new URLSearchParams(location.hash.split('?')[1])
  const fuel=fuelCodes.indexOf(picked.get('fuel'))
  const id=picked.get('station')
  if(fuel>=0&&Object.hasOwn(seed,id)&&seed[id].prices[fuels[fuel]]){
    Object.assign(calc,{section:'compare',fuel,route:''})
    if(['20','40','60'].includes(picked.get('litres')))calc.litres=Number(picked.get('litres'))
    choosePair('range')
    if(!calc.stops.includes(id)){calc.stops[0]=id;calc.mode='custom'}
  }
  if(!calc.stops.length)choosePair()
  drawDesk()
  const root=main.querySelector('.calc')
  root.onclick=e=>{
    const button=e.target.closest('button')
    if(!button||button.closest('dialog'))return
    if(button.dataset.picker){openCalendar(root.querySelector('[name="'+button.dataset.picker+'"]'));return}
    const {section,do:cmd,calc:action,remove}=button.dataset
    if(button.classList.contains('carOptions')){
      if(calc.optionsOpen&&!root.querySelector('[name=efficiency]').reportValidity())return
      calc.optionsOpen=!calc.optionsOpen
      button.setAttribute('aria-expanded',calc.optionsOpen)
      root.querySelector('#carOptions').hidden=!calc.optionsOpen
      return
    }
    if(section){
      calc.section=section
    }else if(cmd?.startsWith('fill:'))calc.litres=Number(cmd.split(':')[1])
    else if(action==='car'){
      if(!root.querySelector('[name=efficiency]').reportValidity())return
      const {fuel,litres,efficiency}=calc
      root.querySelector('.localNote').textContent=writeLocal(carKey,{fuel,litres,efficiency})?'이 기기에 계산실의 유종, 주유량, 연비를 저장했어요.':'저장 공간을 사용할 수 없어요.'
      return
    }else if(action==='defaults'){
      writeLocal(carKey,null)
      Object.assign(calc,{fuel:0,litres:40,efficiency:12,route:'',mode:'range',optionsOpen:false})
      choosePair()
    }else if(action==='clearGoal'){
      if(!writeLocal(root.querySelector('#targetForm').dataset.key,null)){
        root.querySelector('#goalStatus').textContent='목표를 해제하지 못했어요. 브라우저 저장 설정을 확인하세요.'
        return
      }
    }
    else if(remove!==undefined){
      const list=receipts()
      list.splice(Number(remove),1)
      if(writeLocal(logKey,list))renderReceipts()
      else root.querySelector('#receipts').textContent='삭제하지 못했어요. 브라우저 저장 설정을 확인하세요.'
      return
    }else return
    drawDesk()
    if(action==='clearGoal')root.querySelector('[name=goal]').focus({preventScroll:true})
    if(cmd)root.querySelector('[data-do="'+cmd+'"]')?.focus({preventScroll:true})
    if(action)root.querySelector('[data-calc="'+action+'"]')?.focus({preventScroll:true})
  }
  root.oninput=e=>{
    const {name,value}=e.target
    if(name==='efficiency'){
      calc.efficiency=Number(value)
      const display=root.querySelector('#efficiencyValue')
      if(display)display.textContent=value||'–'
    }
    if(name.startsWith('extra'))calc.extra[Number(name.at(-1))]=value
    calculate()
  }
  root.onchange=e=>{
    const {name,value}=e.target
    if(name==='mode'){
      if(value==='custom')calc.mode='custom'
      else choosePair(value)
    }else if(name==='fuel'||name==='route'){
      calc[name]=name==='fuel'?Number(value):value
      choosePair()
    }else if(name.startsWith('stop')){
      const i=Number(name.at(-1))
      calc.mode='custom'
      calc.stops[i]=value
      calc.extra[i]=detour(value)
    }else if(name==='watchId')calc.watchId=value
    else return
    drawDesk()
    root.querySelector('[name="'+name+'"]')?.focus({preventScroll:true})
  }
  root.onsubmit=e=>{
    e.preventDefault()
    const form=e.target
    if(form.id==='targetForm'){
      const goal=Number(form.elements.goal.value)
      const saved=writeLocal(form.dataset.key,goal)
      if(saved)form.querySelector('[data-calc=clearGoal]').hidden=false
      root.querySelector('#goalStatus').textContent=saved?goalText(Number(form.dataset.price),goal):'목표를 저장하지 못했어요.'
    }else{
      const {date,price,amount}=form.elements
      const list=[...receipts(),{date:date.value,price:Number(price.value),amount:Number(amount.value)}]
      if(!writeLocal(logKey,list)){root.querySelector('#receipts').textContent='저장 공간을 사용할 수 없어요.';return}
      setDateKey(root.querySelector('[name=month]'),date.value.slice(0,7))
      amount.defaultValue=amount.value
      form.reset()
    }
  }
}
