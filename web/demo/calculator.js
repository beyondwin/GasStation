// Web-only exercises. All station data comes from the same demo seed as the phone.
const carKey='gasstation.web.car.v1', logKey='gasstation.web.receipts.v1'
const car=readLocal(carKey)
const calc={
  fuel:Number.isInteger(car?.fuel)&&fuels[car.fuel]?car.fuel:1,
  litres:[20,40,60].includes(car?.litres)?car.litres:40,
  efficiency:Number.isFinite(car?.efficiency)&&car.efficiency>=1&&car.efficiency<=100?car.efficiency:12,
  stops:[], extra:['',''], route:'', watchId:'', section:'compare'
}
const routes=[
  {name:'강남역 → 예술의전당', stops:[['A0009907',0.3],['A0009906',0.6],['A0009974',1.4]]},
  {name:'강남역 → 반포대교', stops:[['A0000866',0.4],['A0009905',1.1],['A0010207',1.6]]}
]
const calcTabs={compare:'두 곳 비교',trend:'가격 추이와 알림',book:'주유 기록'}
function calculator(){
  return `<section class="wrap calc">
    <h1>더 멀리 갈 가치가 있을까?</h1>
    <p>강남역 주변 5km 예시 가격으로 계산해 보세요. 주유 계산실은 웹 전용 실험 기능입니다.</p>
    <nav aria-label="주유 계산실 메뉴">${Object.entries(calcTabs).map(([key,label])=>`<button data-section="${key}" aria-pressed="${key===calc.section}">${label}</button>`).join('')}</nav>
    <div id="workbench"></div>
  </section>`
}
function field(title,name,value,attrs=''){
  return `<label>${title}<input type="number" inputmode="decimal" name="${name}" value="${value}" ${attrs}></label>`
}
function fuelSelect(){
  return `<label>유종<select name="fuel">${catalog.fuel[2].map((name,i)=>`<option value="${i}" ${calc.fuel===i?'selected':''}>${name}</option>`).join('')}</select></label>`
}
function stationOptions(list,current){
  return list.map(item=>`<option value="${item.id}" ${item.id===current?'selected':''}>${item.name} · ${won(item.value)}</option>`).join('')
}
function candidates(){
  const rows=query({...scene(),fuel:calc.fuel,radius:2,sort:1})
  if(!calc.route)return rows
  return routes[Number(calc.route)].stops.map(([id])=>rows.find(item=>item.id===id)).filter(Boolean)
}
function choosePair(){
  const rows=candidates().sort((a,b)=>a.value-b.value||a.meters-b.meters)
  const local=rows.find(item=>item.meters<=3000)
  const a=local&&local!==rows[0]?local:rows.slice(1).sort((x,y)=>x.meters-y.meters)[0]||rows[0]
  calc.stops=[a?.id,rows[0]?.id]
  calc.extra=calc.stops.map(id=>detour(id))
}
function detour(id){
  if(calc.route==='')return ''
  return routes[Number(calc.route)].stops.find(([key])=>key===id)?.[1]??''
}
function comparisonDesk(){
  const rows=candidates()
  return `<div class="carControls">
    ${fuelSelect()}${volumeButtons(calc.litres,'fill')}
    ${field('평균 연비 (km/L)','efficiency',calc.efficiency,'required min="1" max="100" step="0.1"')}
    <button class="jump" data-calc="car">${icon('save',18)} 내 차 설정 저장</button>
    </div><p class="localNote" role="status"></p>
    <div class="routeChoices">
      <label>${icon('route',18)} 경로 주변<select name="route"><option value="">전체 주유소</option>
      ${routes.map((r,i)=>`<option value="${i}" ${calc.route===String(i)?'selected':''}>${r.name}</option>`).join('')}</select></label>
      <small>${calc.route===''?'직선거리와 실제 우회 거리는 달라요.':'후보와 추가 주행거리는 가상 경로 예시예요.'}</small>
    </div>
    ${rows.length<2?'<p class="emptyCalc">이 조건에서 비교할 두 곳을 찾지 못했어요. 전체 주유소를 선택하거나 유종을 바꿔 주세요.</p>':
      `<div id="difference" aria-live="polite"></div><div class="pairCalc">${calc.stops.map((id,i)=>{
        const item=rows.find(x=>x.id===id)
        return `<article>
          <label>${i?'두 번째 주유소':'첫 번째 주유소'}<select name="stop${i}">${stationOptions(rows,id)}</select></label>
          <div class="stationCost">${logo(item.brand)}<span><b>${won(item.value)}</b>/L</span><span>${(item.meters/1000).toFixed(1)}km</span></div>
          <p>${calc.litres}L 주유 금액 <b>${won(item.value*calc.litres)}</b></p>
          ${field('추가 주행거리 (km)','extra'+i,calc.extra[i],'placeholder="선택 입력" min="0" max="999" step="0.1"')}
          <small id="cost${i}"></small>
        </article>`
      }).join('')}</div>
      <details class="math"><summary>계산 방법 보기${icon('down',20)}</summary>주유 금액은 리터당 가격에 주유량을 곱합니다. 두 곳의 추가 주행거리를 모두 입력하면 각 거리 ÷ 연비 × 해당 주유소의 리터당 가격을 원 단위로 반올림해 더합니다. 평소 경로를 벗어나지 않으면 0을 입력하세요. 시간과 통행료는 제외합니다.</details>`}
    <button class="jump" data-calc="defaults">${icon('refresh',17)} 비교와 내 차 설정 초기화</button>`
}
const tripCost=(km,efficiency,price)=>Math.round(km/efficiency*price)
function calculate(){
  const result=main.querySelector('#difference')
  if(!result)return
  const rows=candidates()
  const stops=calc.stops.map(id=>rows.find(item=>item.id===id))
  const valid=[...main.querySelectorAll('.calc input')].every(input=>input.validity.valid)
  const withTrip=valid&&calc.extra.every(x=>x!=='')
  const totals=stops.map((item,i)=>{
    const extra=withTrip?tripCost(Number(calc.extra[i]),calc.efficiency,item.value):0
    document.querySelector('#cost'+i).textContent=withTrip?`이동 연료비 ${won(extra)} · 합계 ${won(item.value*calc.litres+extra)}`:''
    return item.value*calc.litres+extra
  })
  if(!valid){result.textContent='연비는 1~100, 추가 주행거리는 0~999 범위에서 소수 첫째 자리까지 입력해 주세요.';return}
  if(calc.stops[0]===calc.stops[1]){result.textContent='같은 주유소를 선택했어요. 다른 한 곳을 골라 주세요.';return}
  const gap=totals[0]-totals[1]
  const costs=stops.map((station,i)=>`<span>${(station.meters/1000).toFixed(1)}km <b>${won(totals[i])}</b></span>`)
  result.innerHTML=`<div class="totals">${costs.join(icon('compare',18))}</div><strong>${gap?(gap>0?'두 번째':'첫 번째')+'가 '+won(Math.abs(gap))+' 저렴해요.':'두 곳의 금액이 같아요.'}</strong>
    <span>${calc.litres}L 기준 · ${withTrip?'예상 이동 연료비 포함':'이동 비용 제외. 두 거리를 입력하면 이동 연료비도 더해요.'}</span>`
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
  const y=prior>current?[28,95]:prior===current?[65,65]:[95,28]
  return `<div class="trendGrid"><article>
    <div class="trendControls">${fuelSelect()}<label>${saved.length?'관심 주유소':'주변 주유소'}<select name="watchId">${stationOptions(rows,item.id)}</select></label></div>
    <p>${saved.length?(remember?'이 기기에 저장한 관심 목록입니다.':'체험 도구에서 기억하기를 켜면 내 관심 목록을 사용해요. 지금은 예시 목록이에요.'):'가격이 있는 관심 주유소가 없어 주변 후보를 보여드려요.'}</p>
    <h2>${item.name}</h2>
    <div class="chart">
      ${item.change==null?'이전 가격 이력이 없어요.':`<div><span>직전 ${won(prior)}</span><span>최근 ${won(current)}</span></div>
      <svg viewBox="0 0 400 125" role="img" aria-label="직전 대비 ${Math.abs(item.change)}원 ${item.change>0?'상승':item.change<0?'하락':'변동 없음'}">
        <path d="M16 115H384" stroke="#ccd0d4"/>
        <path d="M16 ${y[0]}L384 ${y[1]}" stroke="#17191c" stroke-width="4"/>
        ${y.map((v,i)=>`<circle cx="${i?384:16}" cy="${v}" r="9" stroke="#17191c" stroke-width="4" fill="#ffdc00"/>`).join('')}
      </svg>`}
      <small>데모 가격 · 2026. 4. 18. · 직전 대비 변동은 예시입니다.</small>
    </div>
    <form id="targetForm" data-key="${key}" data-price="${current}">${field('목표 가격 (원/L)','goal',goalPrice,'required min="1" max="9999" step="1" placeholder="1980"')}<button class="action">목표 설정</button>
    <button type="button" class="jump" data-calc="clearGoal">해제</button></form>
    <p role="status" id="goalStatus">${goalPrice?goalText(current,goalPrice):'설정한 가격 이하인지 이 화면에서 알려드려요.'}</p>
    <small>목표는 이 브라우저에 저장해요. 실시간 조회와 기기 알림은 제공하지 않아요.</small>
  </article><aside><h2>홈 화면 위젯 미리보기</h2>
    <div class="widget">${wordmark}<p>${choice(s,'fuel')} · 데모 가격</p>
      ${widgetRows.map(row=>`<div><span>${row.name}</span><b>${won(row.value)}</b></div>`).join('')}
    </div>
    <p>웹에서만 볼 수 있는 위젯 시안입니다. 휴대폰 홈 화면에는 설치되지 않아요.</p>
    ${goLabel('관심 목록 체험','try/watch/day')}</aside></div>`
}
const goalText=(value,target)=>value<=target?`목표 도달! 현재 ${won(value)}으로 목표 가격 이하예요.`:`목표까지 리터당 ${won(value-target)} 더 내려야 해요.`
function receipts(){
  const data=readLocal(logKey)
  return Array.isArray(data)?data.filter(r=>/^\d{4}-\d{2}-\d{2}$/.test(r?.date)&&typeof r.date==='string'&&Number.isFinite(r.amount)&&r.amount>0&&Number.isInteger(r.price)&&r.price>0):[]
}
function bookDesk(){
  const now=new Date()
  const today=new Date(now-now.getTimezoneOffset()*60000).toISOString().slice(0,10)
  return `<h2>이번 달, 얼마나 넣었나요?</h2>
    <p>영수증의 주유량과 단가를 입력하세요. 내역은 이 브라우저에만 저장됩니다.</p>
    <form id="receiptForm"><label>주유일<input required type="date" name="date" value="${today}" max="${today}"></label>
      ${field('주유량 (L)','amount',calc.litres,'min="0.01" max="999" step="0.01" required')}
      ${field('단가 (원/L)','price','','min="1" max="9999" step="1" required')}
      <button class="action">기록 추가</button>
    </form>
    <label class="month">조회 월<input type="month" name="month" value="${today.slice(0,7)}"></label>
    <div id="receipts" aria-live="polite"></div>`
}
function renderReceipts(){
  const month=main.querySelector('[name=month]').value
  const list=receipts().map((r,i)=>({...r,i,total:Math.round(r.amount*r.price)})).filter(r=>r.date.startsWith(month)).sort((a,b)=>b.date.localeCompare(a.date))
  document.querySelector('#receipts').innerHTML=`<h2>${list.length}건 · ${won(list.reduce((sum,r)=>sum+r.total,0))}</h2>
    ${list.length?list.map(r=>`<div><span>${r.date}</span><span>${r.amount}L × ${won(r.price)}</span><b>${won(r.total)}</b><button data-remove="${r.i}" aria-label="${r.date} 기록 삭제">삭제</button></div>`).join(''):'이 달에 등록한 주유 내역이 없어요.'}`
}
function drawDesk(){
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
    choosePair()
    if(!calc.stops.includes(id))calc.stops[0]=id
  }
  if(!calc.stops.length)choosePair()
  drawDesk()
  const root=main.querySelector('.calc')
  root.onclick=e=>{
    const button=e.target.closest('button')
    if(!button)return
    const {section,do:cmd,calc:action,remove}=button.dataset
    if(section){
      calc.section=section
      root.querySelectorAll('[data-section]').forEach(b=>b.setAttribute('aria-pressed',b===button))
    }else if(cmd?.startsWith('fill:'))calc.litres=Number(cmd.split(':')[1])
    else if(action==='car'){
      if(!root.querySelector('[name=efficiency]').reportValidity())return
      const {fuel,litres,efficiency}=calc
      root.querySelector('.localNote').textContent=writeLocal(carKey,{fuel,litres,efficiency})?'이 기기에 계산실의 유종, 주유량, 연비를 저장했어요.':'저장 공간을 사용할 수 없어요.'
      return
    }else if(action==='defaults'){
      writeLocal(carKey,null)
      Object.assign(calc,{fuel:1,litres:40,efficiency:12,route:''})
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
    if(cmd)root.querySelector('[data-do="'+cmd+'"]')?.focus({preventScroll:true})
    if(action)root.querySelector('[data-calc="'+action+'"]')?.focus({preventScroll:true})
  }
  root.oninput=e=>{
    const {name,value}=e.target
    if(name==='efficiency')calc.efficiency=Number(value)
    if(name.startsWith('extra'))calc.extra[Number(name.at(-1))]=value
    calculate()
  }
  root.onchange=e=>{
    const {name,value}=e.target
    if(name==='month'){renderReceipts();return}
    if(name==='fuel'||name==='route'){
      calc[name]=name==='fuel'?Number(value):value
      choosePair()
    }else if(name.startsWith('stop')){
      const i=Number(name.at(-1))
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
      root.querySelector('#goalStatus').textContent=writeLocal(form.dataset.key,goal)?goalText(Number(form.dataset.price),goal):'목표를 저장하지 못했어요.'
    }else{
      const {date,price,amount}=form.elements
      const list=[...receipts(),{date:date.value,price:Number(price.value),amount:Number(amount.value)}]
      if(!writeLocal(logKey,list)){root.querySelector('#receipts').textContent='저장 공간을 사용할 수 없어요.';return}
      root.querySelector('[name=month]').value=date.value.slice(0,7)
      price.value=''
      renderReceipts()
    }
  }
}
