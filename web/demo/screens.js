const groups = [
  ['주요 화면', {near:'주변 주유소',watch:'관심 주유소',prefs:'설정',splash:'시작 화면'}],
  ['빠른 선택', {fuelMenu:'유종 선택',radiusMenu:'반경 선택',brandMenu:'브랜드 선택',distance:'거리순'}],
  ['설정 상세', {radius:'검색 반경',fuel:'유종',brand:'주유소 브랜드',sort:'정렬 기준',map:'길찾기 앱',saving:'저장 중',saveFail:'저장 실패',prefFail:'설정 읽기 실패'}],
  ['위치 확인', {permission:'위치 권한 요청',denied:'권한 거부',gps:'위치 서비스 꺼짐',approx:'대략적인 위치',locWait:'위치 확인 지연',locFail:'위치 확인 실패',noAddress:'주소 미확인'}],
  ['가격 조회', {loading:'처음 불러오기',refresh:'목록 갱신 중',empty:'검색 결과 없음',stale:'이전 가격 표시',timeout:'서버 응답 지연',failure:'조회 실패',observe:'목록 변경 확인 실패',cachedEmpty:'이전 결과가 빈 목록',lost:'저장된 목록 없음',readFail:'검색 조건 읽기 실패',mapFail:'지도 연결 실패',toggleFail:'관심 저장 실패',single:'결과 한 곳',tie:'공동 최저가'}],
  ['관심과 설정', {noSaved:'관심 비어 있음',missing:'일부 가격 없음',noPrice:'전체 가격 없음',watchLoad:'관심 불러오기',watchFail:'관심 조회 실패',removeFail:'관심 해제 실패',prefLoad:'설정 불러오기'}]
]
const titles=Object.assign({},...groups.map(g=>g[1]))
const pages=Object.keys(titles)
const blocked=['permission','denied','gps','locWait','locFail','readFail','loading']
const notices={
  saveFail:'저장 실패 · 다시 선택해 주세요.',
  mapFail:'지도 앱 설치를 확인해 주세요.',
  toggleFail:'관심 변경 실패 · 다시 눌러 주세요.',
  removeFail:'관심 해제 실패 · 다시 눌러 주세요.'
}
function scene(id='near') {
  const s={tab:'near',case:id,detail:'',sheet:'',message:notices[id]||'',located:!blocked.includes(id),
    radius:0,fuel:0,brand:0,sort:1,map:0,litres:40,watchPrice:false,undo:null,saved:['A0000866','A0009861','A0009906','A0009835','DEMO-RTO-001']}
  if(['watch','noSaved','missing','noPrice','watchLoad','watchFail','removeFail'].includes(id))s.tab='watch'
  if(['prefs','prefLoad','prefFail','saving','saveFail',...Object.keys(catalog)].includes(id))s.tab='prefs'
  if(Object.hasOwn(catalog,id))s.detail=id
  if(['saving','saveFail'].includes(id))s.detail='fuel'
  if(id==='saving')s.fuel=1
  if(id.endsWith('Menu'))s.sheet=id.slice(0,-4)
  if(['near','distance','prefs'].includes(id))s.saved=[]
  if(id==='near'||id==='prefs')s.sort=0
  if(id==='missing')s.fuel=1
  if(id==='single'||id==='noPrice')s.fuel=4
  if(id==='distance')s.sort=0
  if(['empty','cachedEmpty'].includes(id))s.brand=6
  if(id==='tie'){s.brand=2;s.sort=1}
  return s
}
const art = (name,cls='')=>`<img class="art ${cls}" alt="" src="assets/${name}.webp">`
const bar=(title,act='')=>`<div class="bar"><h2>${title}</h2>${act}</div>`
const retry='다시 시도'
const guides={
  permission:['location','위치 권한이 필요해요','주변 주유소까지 거리를 계산해요.','위치 권한 요청','allow'],
  denied:['location','위치 권한이 필요해요','앱 설정에서 위치를 허용해 주세요.','앱 설정 열기','allow'],
  gps:['location','위치 서비스가 꺼져 있어요','주변 검색을 위해 위치를 켜 주세요.','위치 설정 열기','allow'],
  locWait:['location','위치 확인이 늦어지고 있어요','GPS와 인터넷 연결을 확인하세요.',retry],
  locFail:['location','현재 위치를 찾지 못했어요','위치 권한과 설정을 확인하세요.',retry],
  readFail:['error','검색 조건을 읽지 못했어요','잠시 후 다시 시도해 주세요.',retry],
  timeout:['clock','응답이 늦어지고 있어요','잠시 후 다시 검색해 주세요.',retry],
  failure:['error','가격을 불러오지 못했어요','인터넷 연결을 확인해 주세요.',retry],
  lost:['error','목록을 확인할 수 없어요','목록을 다시 불러와 주세요.',retry],
  empty:['search','조건에 맞는 주유소가 없어요','반경을 넓히거나 필터를 바꿔 보세요.','조건 초기화','clear'],
  noSaved:['bookmark','저장한 주유소가 없어요','주변에서 북마크를 눌러 저장하세요.','주변 주유소 보기','tab:near'],
  watchFail:['error','관심 목록을 불러오지 못했어요','잠시 후 다시 시도해 주세요.',retry],
  prefFail:['error','설정을 불러오지 못했어요','잠시 후 다시 시도해 주세요.',retry],
}
function guide(key) {
  const [symbol,title,body,label,act='retry']=guides[key]
  return `<section class="guide">${paths[symbol]?`<span class="bigIcon">${icon(symbol,42)}</span>`:art(symbol)}
    <h2>${title}</h2><p>${body}</p><button class="primary" data-do="${act}">${label}</button></section>`
}
const alerts={
  approx:['radius','대략적인 위치 기준이에요','정확한 위치를 허용하면 오차가 줄어요.'],
  stale:['clock','저장된 가격이에요','마지막 갱신 4월 18일 17:45'],
  observe:['error','목록 변경을 확인하지 못했어요','이전 가격을 표시해요.'],
  cachedEmpty:['error','목록 변경을 확인하지 못했어요','이전 결과 0곳'],
  refresh:['refresh','가격 확인 중','기존 가격을 먼저 보여드려요.']
}
function alertLine(key){
  const [symbol,title,body]=alerts[key]
  return `<div role="status" class="notice ${symbol}">${key==='refresh'?'<i class="spin"></i>':icon(symbol,20)}
    <div><b>${title}</b><p>${body}</p></div>${symbol==='error'?`<button data-do="retry">${retry}</button>`:''}</div>`
}
function loading(text) {
  return `<div class="busy" role="status"><i class="spin"></i>${text}</div><div class="skeleton" aria-hidden="true">${'<div><i></i><b></b></div>'.repeat(5)}</div>`
}
function summary(s,items){
  const low=Math.min(...items.map(i=>i.value))
  const avg=average(items),tie=items.filter(i=>i.value===low).length>1
  const target=items.filter(i=>i.value===low).sort((a,b)=>a.meters-b.meters||a.id.localeCompare(b.id))[0]
  return `<button class="lowest" data-do="jump:${target.id}" title="최저가 주유소로 이동">
    <span class="summary"><span>
    <span class="fuelLabel">${choice(s,'fuel')} ${tie?'공동 ':''}최저가</span>
    ${price(low,'원/L')}
    ${items.length===1?'<span class="avg">검색 결과 1곳</span>':`<span class="avg">평균 ${won(avg)}${avg>low?`<b>${won(avg-low)} 저렴</b>`:''}</span>`}
    </span>${art('station')}</span>
    <span class="cheapest">${target.name}<span class="trip">${(target.meters/1000).toFixed(1)}km ↓</span></span>
  </button>
  ${items.length>1?`<button class="volume" data-do="volume"><b>${s.litres}L 변경<span class="saving">평균 대비 ${won((avg-low)*s.litres)} 절약</span></b><span>이동 비용 제외</span></button>`:''}`
}
function nearby(s) {
  const items=query(s)
  const refreshButton=`<button class="refreshBtn" data-do="refresh" aria-label="새로고침" ${s.case==='refresh'?'disabled':''}>${icon('refresh',22)}</button>`
  if(s.case==='loading')return bar('주변 주유소')+loading('주변 주유소를 찾고 있어요')
  if(guides[s.case]&&s.case!=='empty')return bar('주변 주유소')+guide(s.case)
  const area=s.case==='noAddress'?'현재 위치 주변':s.case==='approx'?'서울 강남구':'서울특별시 역삼동'
  return `<div class="sunlit">
    ${bar(`<span class="location">${icon('pin',22,true)}${area}</span>`,refreshButton)}
    <p class="example">데모 가격 · 4월 18일 기준</p>
    ${items.length?summary(s,items):''}
  </div><div class="paper">
    <div class="quickFilters">${filters(s)}</div>
    ${alerts[s.case]?alertLine(s.case):''}
    ${items.length?`<div class="sortbar"><b>주변 ${items.length}곳</b><button data-do="sort" aria-label="${choice(s,'sort')} · ${s.sort?'거리':'가격'}순으로 전환">${icon('sort',16)}${choice(s,'sort')}</button></div>
      <div class="rows">${(s.preview?items.slice(0,6):items).map(i=>stationRow(i,s)).join('')}</div>`:guide('empty')}
  </div>`
}
function watchlist(s) {
  const items=query(s,true)
  const avg=average(items)
  const priced=items.filter(i=>i.value!=null).length
  const old=items.filter(i=>i.value&&demoAge(i.id)).length
  const head=bar(`관심 주유소 <span class="count">${items.length}</span>`,
    items.length>1?`<button class="watchSort" data-do="watchSort" aria-label="${s.watchPrice?'가격순 · 저장순':'저장순 · 가격순'}으로 전환">${icon('sort',16)}${s.watchPrice?'가격순':'저장순'}</button>`:'')
  if(s.case==='watchLoad')return bar('관심 주유소')+loading('관심 주유소를 불러오고 있어요')
  if(s.case==='watchFail')return bar('관심 주유소')+guide('watchFail')
  if(!items.length)return head+guide('noSaved')
  return head+`<section class="watchSummary">
    <div><strong>${choice(s,'fuel')} 평균</strong>
    ${avg?price(avg,'원/L'):'<b>가격 정보 없음</b>'}
    <span class="coverage">${priced ? (priced===items.length?'':items.length+'곳 중 ')+priced+'곳 기준 · 데모 2분 전':'데모 가격'}${old?' · 이전 가격 '+old+'곳':''}</span></div>${art('bookmark')}
    </section><div class="rows">${items.map(i=>stationRow(i,s,true)).join('')}</div>`
}
function preference(s,key){
  return `<button class="pref" data-do="detail:${key}">${icon(key,22)}<b>${catalog[key][0]}</b><span>${choice(s,key)}</span>${icon('right',18)}</button>`
}
function settings(s) {
  if(s.detail) {
    const key=s.detail
    return `<div class="bar detail"><button aria-label="뒤로가기" data-do="back" ${s.case==='saving'?'disabled':''}>${icon('back')}</button>
      <h2>${catalog[key][0]}</h2></div><p class="explain">${catalog[key][1]}</p>${options(s,key)}`
  }
  if(s.case==='prefLoad')return bar('설정')+loading('설정을 불러오고 있어요')
  if(s.case==='prefFail')return bar('설정')+guide('prefFail')
  return bar('설정')+`<div class="preferences">${[['주변 검색','radius','fuel','brand'],['목록 표시','sort'],['외부 지도','map']].map(([group,...keys])=>`
    <section><h3>${group}</h3>${keys.map(k=>preference(s,k)).join('')}</section>`).join('')}
    <div class="footbrand">${wordmark}</div></div>`
}
function screen(s,dark=false,large=false){
  const splash=s.case==='splash'
  const showNav=!s.detail&&!splash
  return `<div class="app ${dark?'dark':''} ${large?'large':''} ${splash?'splash':''} ${s.tab}" lang="ko">
    ${statusBar}
    <div class="scroller" ${s.sheet?'inert':''}>
      ${splash?`<button data-do="tab:near" class="splashLogo" aria-label="주유주유소 시작">${wordmark}</button>`:
      s.tab==='watch'?watchlist(s):s.tab==='prefs'?settings(s):nearby(s)}
    </div>
    ${showNav?navigation(s):''}
    <div class="gesture" aria-hidden="true"></div>
    ${s.sheet?sheet(s):''}
    ${s.message?`<div class="snack" role="status"><span>${s.message}</span>${s.undo?'<button class="undo" data-do="undo">실행 취소</button>':''}<button data-do="dismiss" aria-label="닫기">${icon('close',18)}</button></div>`:''}
  </div>`
}
