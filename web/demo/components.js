// Drawing primitives and shared UI. The proposal uses original Android brand resources.
const paths = {
  arrow:'M4 12h16m-7-7 7 7-7 7', open:'M5 19 19 5M6 5h13v13',
  back:'M20 12H4m7 7-7-7 7-7', down:'m6 9 6 6 6-6', right:'m9 5 7 7-7 7',
  close:'m6 6 12 12M6 18 18 6',check:'m4 12 5 5L20 6',add:'M5 12h14M12 5v14',
  refresh:'M20.5 10a8.5 8.5 0 1 0-.8 6M21 4v6h-6',
  pin:'M19.6 10c0 5-7.6 11.5-7.6 11.5S4.4 15 4.4 10a7.6 7.6 0 1 1 15.2 0ZM14.5 10a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0Z',
  pump:'M3 21h13M5 21V5q0-2 2-2h6q2 0 2 2v16M8 7h4v3H8zM15 13h1q2 0 2 2v1.5a1.6 1.6 0 0 0 3.2 0V9l-3.4-3.4M19 7v2.2q0 1 1 1h1',
  save:'M5 5a2.5 2.5 0 0 1 2.5-2.5h9A2.5 2.5 0 0 1 19 5v15.2q0 1.4-1.2.7L12 17l-5.8 3.9q-1.2.7-1.2-.7Z',
  settings:'M9.6 4.2 10.3 2h3.4l.7 2.2 3 1.7 2.3-.4 1.7 3-1.6 1.8v3.4l1.6 1.8-1.7 3-2.3-.4-3 1.7-.7 2.2h-3.4l-.7-2.2-3-1.7-2.3.4-1.7-3 1.6-1.8v-3.4L2.6 8.5l1.7-3 2.3.4ZM15.2 12a3.2 3.2 0 1 1-6.4 0 3.2 3.2 0 0 1 6.4 0Z',
  route:'M3.6 10.2 21 3l-7.2 17.4-2.6-7.6z',
  fuel:'M12 2S4.8 9.6 4.8 14.2a7.2 7.2 0 1 0 14.4 0C19.2 9.6 12 2 12 2ZM8.5 14.5q.4 2.8 3 3.2',
  radius:'M12 5V2m0 20v-3M2 12h3m14 0h3M20 12a8 8 0 1 1-16 0 8 8 0 1 1 16 0ZM14.5 12a2.5 2.5 0 1 1-5 0 2.5 2.5 0 0 1 5 0Z',
  brand:'M3 10v9a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-9M2 8l2.5-5h15L22 8c0 4-5 4-5 0 0 4-5 4-5 0 0 4-5 4-5 0 0 4-5 4-5 0ZM9 21v-6h6v6',
  sort:'m3 8 4-4 4 4M7 4v16M13 16l4 4 4-4M17 4v16',
  map:'m2.5 5.5 6.3-2.3 6.4 2.3 6.3-2.3v15.3l-6.3 2.3-6.4-2.3-6.3 2.3ZM8.8 3.2v15.3m6.4-13v15.3',
  calendar:'M5 5h14a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2ZM8 3v4m8-4v4M3 10h18',
  clock:'M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0ZM12 7v5l3 2',
  error:'M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0ZM12 7.4v5M12 16v.1',
  sun:'M17 12a5 5 0 1 1-10 0 5 5 0 1 1 10 0ZM12 1v2m0 18v2M1 12h2m18 0h2M4 4l1.5 1.5m13 13L20 20M4 20l1.5-1.5m13-13L20 4',
  moon:'M21 14.2A9.4 9.4 0 0 1 9.8 3 9.4 9.4 0 1 0 21 14.2Z',
  play:'M6 4q0-2 2-1l13 8q1.4 1 0 2L8 21q-2 1-2-1Z',
  compare:'M10 3H5q-2 0-2 2v14q0 2 2 2h5zM14 3h5q2 0 2 2v14q0 2-2 2h-5z',
  rise:'m5 15 7-8 7 8Z',fall:'m5 9 7 8 7-8Z',
  search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0Zm-2 5 6 6',
}
function icon(key, size=24, fill=false) {
  return `<svg class="icon" width="${size}" height="${size}" viewBox="0 0 24 24" aria-hidden="true" fill="${fill?'currentColor':'none'}" fill-rule="evenodd" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" stroke-width="2"><path d="${paths[key]}"/></svg>`
}
const mark = `<svg class="mark" viewBox="18 13 72 84" fill="currentColor" fill-rule="evenodd" aria-hidden="true"><path d="M50.2 17.4Q54 12 57.8 17.4C70 33 86 47 86 63A32 32 0 1 1 22 63C22 47 38 33 50.2 17.4ZM38 72Q36 76 41 74L54 68L67 74Q72 76 70 72L56 42Q54 38 52 42Z"/></svg>`
const wordmark = `<span class="wordmark">${mark}<b>주유주유소</b></span>`
const statusBar = `<div class="status" aria-hidden="true"><b>17:45</b><i></i><svg width="54" height="16" viewBox="0 0 54 16" fill="currentColor"><path d="M1 5Q9-1 17 5L9 15ZM20 14 32 2v12ZM40 3h3V1h5v2h3v12H40Z"/></svg></div>`
const catalog = {
  radius:['검색 반경','몇 km까지 찾을까요?',['3km','4km','5km']],
  fuel:['유종','주변과 관심에 함께 적용돼요.',['휘발유','경유','고급휘발유','등유','LPG']],
  brand:['주유소 브랜드','주변에 표시할 브랜드를 고르세요.',['전체','SK에너지','GS칼텍스','현대오일뱅크','S-OIL','알뜰','E1','SK가스','자가상표']],
  sort:['정렬 기준','주변 목록의 순서를 정하세요.',['거리순','가격순']],
  map:['길찾기 앱','주유소를 누르면 이 앱이 열려요.',['티맵','카카오맵','네이버지도']]
}
const brands = ['ALL','SKE','GSC','HDO','SOL','RTX','E1G','SKG','ETC']
const fuels = ['GASOLINE','DIESEL','PREMIUM_GASOLINE','KEROSENE','LPG']
const group = code => ['RTO','RTX','NHO'].includes(code)?'RTX':code
function logo(code) {
  const key=group(code)
  return `<span class="logo"><img src="../../core/designsystem/src/main/res/drawable-nodpi/ic_${key.toLowerCase()}.png" alt="${catalog.brand[2][brands.indexOf(key)]}"></span>`
}
const choice = (s,key) => catalog[key][2][s[key]]
const won = n => n.toLocaleString('ko-KR')+'원'
const price = (n,unit='원') => `<span class="price"><b>${n.toLocaleString('ko-KR')}</b><span>${unit}</span></span>`
function delta(n) {
  if(n==null || !n)return `<span class="delta neutral">${n===0?'변동 없음':'이력 없음'}</span>`
  const up=n>0
  return `<span class="delta ${up?'up':'dn'}" aria-label="${Math.abs(n)}원 ${up?'상승':'하락'}">${icon(up?'rise':'fall',13,true)}${Math.abs(n)}원</span>`
}
function query(s,watch=false) {
  const fuel=fuels[s.fuel]
  const items=(watch?s.saved:Object.keys(seed)).map(id=>{
    const station=seed[id], [value,change,radii=[]]=station.prices[fuel]||[]
    return {...station,id,value,change,radii,brand:station.brands?.[fuel]||station.brand}
  })
  if(watch)return s.watchPrice ? items.sort((a,b)=>(a.value??Infinity)-(b.value??Infinity)) : items
  return items.filter(i=>i.radii.includes(s.radius+3)&&(!s.brand||group(i.brand)===brands[s.brand]))
    .sort((a,b)=>(s.sort && a.value-b.value)||a.meters-b.meters)
}
function average(items){
  const priced=items.filter(i=>i.value)
  return priced.length?Math.round(priced.reduce((sum,i)=>sum+i.value,0)/priced.length):null
}
// Sample timestamps demonstrate the production presentation without requesting live data.
const demoAge=id=>({A0009861:'15분 전',A0009835:'어제'})[id]
function stationRow(i,s,watch=false) {
  const saved=s.saved.includes(i.id)
  return `<div class="station ${watch?'watched':''}">
    <button class="stationInfo" data-do="go:${i.id}" title="${choice(s,'map')} 길찾기 미리보기">
      ${logo(i.brand)}
      <span class="metrics">
        <span class="priced">${i.value?price(i.value)+delta(i.change):'<strong>가격 정보 없음</strong>'}</span>
        <span class="stationName">${i.name}</span>
        ${watch&&i.value&&demoAge(i.id)?`<small class="priceAge">${demoAge(i.id)} 확인</small>`:''}
      </span>
      ${s.located?`<span class="distance">${watch?'':icon('route',14,true)}${(i.meters/1000).toFixed(1)}km</span>`:''}
    </button>
    <button class="bookmark" data-do="save:${i.id}" aria-pressed="${saved}" aria-label="${i.name} 관심 ${saved?'해제':'저장'}">${icon('save',24,saved)}</button>
  </div>`
}
const tabs = [['near','주변','pump'],['watch','관심','save'],['prefs','설정','settings']]
function navigation(s) {
  return `<nav class="tabs" aria-label="주요 화면" ${s.sheet?'inert':''}>${tabs.map(([key,title,glyph])=>`<button data-do="tab:${key}" aria-label="${title}" title="${title}" ${key===s.tab?'aria-current="page"':''}><span>${icon(glyph,26,s.tab===key)}</span></button>`).join('')}</nav>`
}
function filters(s) {
  return `<div class="filters">${['fuel','radius','brand'].map(k=>`<button data-do="sheet:${k}" aria-label="${catalog[k][0]} ${choice(s,k)}" aria-haspopup="dialog"><span>${k==='brand'&&!s.brand?'전체 브랜드':choice(s,k)} ${icon('down',15)}</span></button>`).join('')}</div>`
}
function options(s,key){
  const locked=s.case==='saving'
  return `<div class="opts" role="group" aria-label="${catalog[key][0]}">${catalog[key][2].map((name,index)=>{
    const active=s[key]===index
    return `<button class="opt" aria-pressed="${active}" ${locked?'disabled':''} data-do="pick:${key}:${index}">
      ${key==='brand'&&index?logo(brands[index]):''}
      <span>${name}</span>
      ${active?(locked?'<small>저장 중</small><i class="spin"></i>':`<i class="tick">${icon('check',16)}</i>`):''}
    </button>`
  }).join('')}</div>`
}
function sheet(s){
  const key=s.sheet
  return `<div class="scrim" data-do="dismiss"><section class="sheet" role="dialog" aria-modal="true" aria-label="${catalog[key][0]}" data-do="noop">
    <div class="bar"><h2>${catalog[key][0]}</h2><button data-do="dismiss" aria-label="닫기">${icon('close')}</button></div>
    ${options(s,key)}</section></div>`
}
