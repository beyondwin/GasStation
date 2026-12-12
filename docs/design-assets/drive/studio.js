const main=document.querySelector('#main'), header=document.querySelector('#header')
const space=['intro','gallery','system','brand','try','compare']
const params=new URLSearchParams(location.search)
let dark=params.has('night'),large=false,filter=0,narrow=false
let active='near',state=scene(),timer,refreshTimer,scrollTop=0,lastPage
const route=()=>location.hash.slice(1).split('/')
const page=()=>space.includes(route()[0])?route()[0]:'intro'
const navItems=[['intro','앱 소개'],['gallery','화면 모음'],['system','컴포넌트'],['brand','브랜드']]
const startLink=`<a class="action" href="#try/near">${icon('play',16,true)} 직접 써보기</a>`
const goLabel=(name,link)=>`<a class="jump" href="#${link}">${name}${icon('arrow',19)}</a>`
function themeSwitch(){
  return `<button class="switch" data-do="theme" aria-pressed="${dark}" title="라이트·다크 전환">${icon(dark?'moon':'sun',19)}${dark?'다크':'라이트'}</button>`
}
function topbar(){
  return `<a class="brandLink" href="#intro">${wordmark}</a>
    <nav aria-label="시안 목차">${navItems.map(([k,l])=>`<a ${page()===k?'aria-current="page"':''} href="#${k}">${l}</a>`).join('')}</nav>
    ${page()==='intro'?'':startLink}`
}
function device(id,night=false){
  return `<div class="frame" inert>${screen(scene(id),night)}</div>`
}
function cover(){
  return `<div class="cover">
    <svg class="road" viewBox="0 0 1440 950" preserveAspectRatio="none" aria-hidden="true">
      <g stroke-width="260"><path id="curve" d="M280 1140C285 743 1264 957 1572 314"/></g>
      <use href="#curve" stroke="#fff" stroke-width="5" stroke-dasharray="50 38"/>
    </svg>
    <div class="spread">
      <div class="pitch">
        <h1>한눈에 가격,<br>한 번에 길찾기.</h1>
        <p>주변 최저가와 거리를 비교하고,<br>내가 넣을 주유량으로 차액을 확인하세요.</p>
        <div class="buttons">${startLink}<a class="jump" href="reports/index.html">Android 데모 화면${icon('arrow',19)}</a></div>
      </div>
      <div class="pair">
        <a href="#try/near" aria-label="주변 주유소 시안 체험">${device('near')}</a>
        <a href="#try/watch/night" aria-label="다크 모드 관심 주유소 시안 체험">${device('watch',true)}</a>
      </div>
    </div>
    <div class="coverFoot"><a href="#compare">기존 화면 비교 ↗</a><span>강남역 데모 데이터 · 2026. 4. 18.</span></div>
  </div>`
}
const heading=(title,sub,actions='')=>`<div class="heading"><div><h1>${title}</h1><p>${sub}</p></div>${actions}</div>`
function thumb(id,night=dark){
  return `<a class="thumb" href="#try/${id}/${night?'night':'day'}"><div class="mini">${device(id,night)}</div>
    <span>${titles[id]}${icon('open',17)}</span></a>`
}
function gallery(){
  return `<section class="wrap">${heading('화면 모음','화면을 선택하면 같은 상태에서 직접 조작할 수 있어요.',themeSwitch())}
  <div class="filterbar">${[...groups.map(g=>g[0]),'전체'].map((g,i)=>`<button data-do="group:${i}" aria-pressed="${filter===i}">${g}</button>`).join('')}</div>
  <div class="gallery">${(groups[filter]?Object.keys(groups[filter][1]):pages).map(id=>thumb(id)).join('')}</div></section>`
}
const anchors={
  near:'최저가 요약을 누르면 해당 행으로 이동합니다. 주유량을 눌러 20·40·60L 차액을 비교해 보세요.',
  watch:'저장순과 가격순을 전환할 수 있습니다. 북마크로 해제한 직후에는 실행 취소도 가능합니다.',
  prefs:'현재 값이 한 줄에 보입니다. 항목을 선택하면 해당 설정으로 들어갑니다.'
}
const textFor={
  splash:'화면을 누르면 주변 주유소로 이동합니다.',
  brand:'로고에 익숙하지 않은 사람도 고를 수 있도록 설정에서는 이름을 함께 씁니다.',
  single:'결과가 한 곳이면 비교할 대상이 없어 평균과 차액을 생략합니다.',
  tie:'최저가가 같은 곳이 여러 곳이면 공동 최저로 표시합니다.',
  stale:'가격을 지우지 않고 조회 시각을 함께 표시합니다.',
  missing:'평균은 가격이 있는 곳만 계산합니다. 선택한 유종의 기록이 없어도 해제할 수 있습니다.',
  noPrice:'가격을 확인하지 못한 곳은 0원으로 표시하지 않습니다.',
  cachedEmpty:'이전 조회 결과가 0곳인 경우에도 저장된 결과를 유지합니다.',
  approx:'위치가 대략적이면 거리의 정확도가 낮아질 수 있음을 알립니다.',
  saving:'저장 중에는 뒤로 가기와 재선택을 잠급니다. 다른 예시를 선택하면 잠금을 벗어납니다.',
}
function note(s){
  if(s.sheet)return '한 가지를 선택하면 목록과 설정에 동시에 반영됩니다. 바깥을 누르면 닫힙니다.'
  if(s.detail)return textFor[s.detail]||'선택하면 바로 저장하고 설정 화면으로 돌아갑니다.'
  return textFor[s.case]||guides[s.case]?.[2]||anchors[s.tab]
}
function scenarios(){
  return groups.map(([name,items])=>`<optgroup label="${name}">${Object.keys(items).map(id=>`<option value="${id}" ${id===active?'selected':''}>${titles[id]}</option>`).join('')}</optgroup>`).join('')
}
function lab(){
  return `<div class="lab">
    <aside class="tools"><a class="exit" href="#gallery" aria-label="체험 닫기">${icon("back",20)}</a><h1>시안 체험</h1>
    <div class="choose"><select aria-label="화면과 상태 선택" id="selector">${scenarios()}</select></div>
    <div class="toolRow">${themeSwitch()}<button class="switch" data-do="large" aria-label="글자 크기 전환" aria-pressed="${large}">가 ${large?'200':'100'}%</button>
    <button class="switch widthBtn" data-do="width" aria-label="화면 크기 전환" aria-pressed="${narrow}">${narrow?'360':'390'}dp</button></div>
    <p class="note">${note(state)}</p>
    <div class="tips"><div>${icon('route',19)}주유소 행을 눌러 길찾기</div><div>${icon('save',19)}북마크로 관심 저장과 해제</div><div>${icon('sort',19)}거리순과 가격순 전환</div></div>
    <small>강남역 데모 데이터로 동작합니다. 위치 권한과 지도 연결은 시뮬레이션이며 변경한 값은 새로고침하면 사라집니다.</small>
    <button class="reset" data-do="reset">${icon('refresh',16)}처음부터 다시 보기</button></aside>
    <div class="labstage"><div class="frame live ${narrow?'narrow':''}">${screen(state,dark,large)}</div></div>
    <div class="rail">${groups.map(([g,items])=>`<details ${items[active]?'open':''}><summary>${g}${icon('down',16)}</summary>
    ${Object.entries(items).map(([k,v])=>`<button data-do="state:${k}" ${k===active?'aria-current="page"':''}>${v}</button>`).join('')}</details>`).join('')}</div>
    </div>`
}
const originals=['populated','watchlist-five-rows','settings-overview']
const changes=[
  ['가격이 가장 먼저 보이게','위치와 최저가를 한 영역에 모았습니다. 정렬은 목록 제목 옆으로 옮기고, 모든 행에 반복되던 유종은 상단에 한 번만 표시합니다.'],
  ['저장한 곳을 같은 자리에서 비교','관심 목록도 주변과 같은 열에 가격과 거리를 둡니다. 확인 시각은 각 행에 남겨 가격을 언제 봤는지 알 수 있게 했습니다.'],
  ['설정은 현재 값부터','반복되던 설명을 상세 화면으로 옮겼습니다. 자주 쓰는 말로 이름을 바꾸고 현재 값을 오른쪽에 맞췄습니다.']
]
let comparison=0
function compare(){
  const id=tabs[comparison][0]
  return `<section class="wrap comparison">
    <div><h1>기존 화면 비교</h1>
      <div class="filterbar">${tabs.map(([key,label],i)=>`<button data-do="compare:${i}" aria-pressed="${comparison===i}">${label}</button>`).join('')}</div>
      <h2>${changes[comparison][0]}</h2><p>${changes[comparison][1]}</p>
      <small>기존 화면은 기능별 테스트 이미지입니다. 시스템 바와 하단 탭이 빠져 있으며 표시 데이터가 다릅니다.</small>
      ${goLabel('새 화면 체험','try/'+id)}
    </div>
    <figure><div class="mini"><img alt="기존 ${titles[id]}" src="originals/${originals[comparison]}.png"></div><figcaption>기존</figcaption></figure>
    <figure><div class="mini">${device(id)}</div><figcaption>제안</figcaption></figure>
  </section>`
}
function specimens() {
  const s=scene(),rows=query(s),watch=query(s,true)
  return [
    ['주변 주유소','행을 누르면 길찾기, 북마크를 누르면 관심에 저장합니다.',`<div class="sunlit">${bar(`<span class="location">${icon('pin',22,true)}강남역 2번 출구</span>`,icon('refresh',22))}${summary(s,rows)}</div><div class="paper">${filters(s)}<div class="sortbar"><b>주변 36곳</b><button>${icon('sort',16)}가격순</button></div><div class="rows">${rows.slice(0,2).map(i=>stationRow(i,s)).join('')}</div></div>`,'near'],
    ['관심 주유소','유종이 바뀌어도 저장한 곳과 마지막 확인 시각을 남깁니다.',bar('관심 주유소')+`<div class="rows">${stationRow(watch[1],s,true)}${stationRow({...watch[2],value:null},s,true)}</div>`,'missing'],
    ['가격과 변동','리터당 원 단위입니다. 색과 방향을 함께 써서 직전 확인 가격과 비교합니다.',`<div class="examples">${[6,-16,0,null].map(n=>`<div class="priced">${price(1968)+delta(n)}</div>`).join('')}</div>`,'near'],
    ['정유사 로고','원본 비율과 색상을 유지하고 알뜰 3종은 같은 이미지로 표시합니다.',`<div class="marks">${brands.slice(1).map(logo).join('')}</div>`,'brand'],
    ['탐색과 아이콘','주변·관심·설정 순서입니다. 위치 없이도 관심 목록과 가격을 볼 수 있습니다.',`<div class="marks">${['route','save','sort','refresh','radius','fuel','brand','map','search','pin','clock','error'].map(x=>icon(x)).join('')}</div>`+navigation(s)+navigation(scene('watch'))+navigation(scene('readFail')),'permission'],
    ['설정과 단일 선택','48dp 이상으로 누를 수 있게 하고, 선택한 값은 체크와 바탕색으로 구별합니다.',`<div class="preferences">${preference(s,'radius')}${preference(s,'brand')}</div><div class="bar detail"><button>${icon('back')}</button><h2>검색 반경</h2></div>${options(s,'radius')}`,'radius'],
    ['안내와 복구','이미 읽은 가격을 유지할 수 있으면 무엇이 달라졌는지 짧게 알립니다.',alertLine('refresh')+alertLine('stale')+alertLine('observe')+`<div class="snack">지도 앱을 열 수 없어요.<button>${icon('close',18)}</button></div>`,'observe'],
    ['빈 목록과 주요 행동','이유와 다음 행동 하나를 함께 보여줍니다.',guide('noSaved'),'noSaved'],
    ['로딩과 저장','가격이 없는 동안에는 숫자를 비워 두고, 저장하는 동안에는 중복 선택을 막습니다.',options({...s,case:'saving'},'sort')+loading('주변 주유소를 찾고 있어요'),'saving'],
  ]
}
function system(){
  return `<section class="wrap">${heading('컴포넌트','시안에 쓰인 실제 요소입니다. 각 예시를 누르면 해당 화면으로 이동합니다.',themeSwitch())}
  <div class="shelf">${specimens().map(([title,desc,html,id])=>`<article>
    <a href="#try/${id}/${dark?'night':'day'}"><h2>${title}${icon('open',18)}</h2><p>${desc}</p>
    <div inert class="sample ${dark?'dark':''}">${html}</div></a></article>`).join('')}</div>
  </section>`
}
function brand(){
  const palette=[['#FFDC00','주요 행동'],['#17191C','기본 글자'],['#FFFFFF','목록 바탕'],['#181A1E','야간 바탕'],['#CD3636','가격 상승'],['#1762CD','가격 하락']]
  return `<section class="wrap identity">${heading('주유주유소','기름 한 방울과 길찾기 화살표를 하나로 그렸습니다.')}
    <div class="logos"><div>${wordmark}</div><div><img src="assets/mark.svg" alt="앱 아이콘"></div></div>
    <div class="notes"><h2>가격을 읽고 바로 출발</h2><p>정차한 운전자가 가장 먼저 확인할 숫자에 가장 큰 자리를 줍니다. 저렴한 곳과 가까운 곳을 같은 행에서 비교하고, 행을 눌러 자주 쓰는 지도 앱으로 이어갑니다.</p></div>
    <div class="palette">${palette.map(([hex,name])=>`<div><div style="background:${hex}"></div><b>${name}</b><span>${hex}</span></div>`).join('')}</div>
    <div class="notes"><h2>낮에는 밝게, 밤에는 차분하게</h2><p>노랑은 가격을 읽는 출발점과 선택한 항목, 주요 행동에 씁니다. 밤에는 넓은 노란 면을 줄이고 검은 바탕 위에 가격만 밝게 남깁니다.</p></div>
    <div class="type">
      <div>${price(1968,'원/L')}<small>Manrope 800 · 최저가 49sp / 행 가격 29sp</small></div>
      <div><b>강남역 2번 출구</b><small>Pretendard · 제목 25sp / 본문 16sp / 보조 13sp</small></div>
    </div>
    <div class="notes"><h2>짧게 말하고, 근거를 남기기</h2><p>‘가장 좋은 주유소’ 대신 ‘휘발유 최저가’처럼 비교한 기준을 씁니다. 조회가 늦어지면 ‘저장된 가격을 보고 있어요’라고 알리고 마지막 갱신 시각을 붙입니다.</p></div>
    <div class="artLine">${['station','bookmark','location'].map(a=>art(a)).join('')}</div>
    <div class="notes"><h2>작은 주유소 한 채</h2><p>입체 그림은 가격 요약과 안내에만 둡니다. 주유소 행에는 실제 브랜드 로고를 써서 찾는 곳을 빠르게 구분할 수 있게 했습니다.</p></div>
    ${goLabel('컴포넌트 보기','system')}</section>`
}
function fit(){
  document.querySelectorAll('.mini,.pair>a,.labstage').forEach(el=>{
    const frame=el.querySelector('.frame')
    if(!frame)return
    const ratio=Math.min(el.clientWidth/frame.offsetWidth,el.clientHeight/frame.offsetHeight)
    frame.style.transform='scale('+ratio+')'
  })
}
function loadCase(id){
  clearTimeout(timer)
  clearTimeout(refreshTimer)
  active=titles[id]?id:'near'
  state=scene(active)
  scrollTop=0
}
function render(resetScroll=true){
  const section=page()
  if(lastPage==='try'&&section!=='try'){clearTimeout(timer);clearTimeout(refreshTimer)}
  lastPage=section
  document.body.className=section
  header.innerHTML=topbar()
  main.innerHTML=({intro:cover,gallery,try:lab,system,brand,compare})[section]()
  fit()
  if(resetScroll)window.scrollTo(0,0)
  main.querySelector('.live .scroller')?.scrollTo(0,scrollTop)
  if(section==='try' && !resetScroll)syncControls()
  const rail=main.querySelector('.rail')
  const current=rail?.querySelector('[aria-current]')
  if(current)rail.scrollTop=current.getBoundingClientRect().top-rail.getBoundingClientRect().top-80
}
function navigate(){
  const [,id,theme]=route()
  if(page()==='try'){
    loadCase(id)
    if(theme)dark=theme==='night'
    if(!theme) syncTheme()
  }
  render()
}
function update(reset=false){
  const el=document.querySelector('.live')
  if(!el)return
  const old=document.activeElement?.dataset.do
  scrollTop=reset?0:el.querySelector('.scroller').scrollTop
  el.innerHTML=screen(state,dark,large)
  el.querySelector('.scroller').scrollTop=scrollTop
  document.querySelector('.note').textContent=note(state)
  syncControls()
  if(state.sheet){
    el.querySelector('.tabs').inert=true
    el.querySelector('.sheet button')?.focus({preventScroll:true})
  }else if(old)el.querySelector('[data-do="'+old+'"]')?.focus({preventScroll:true})
}
function syncControls(){
  const id=state.sheet?state.sheet+'Menu':state.detail||state.case
  if(!titles[id])return
  document.querySelector('#selector').value=id
  document.querySelectorAll('.rail button').forEach(button=>{
    if(button.dataset.do==='state:'+id){
      button.setAttribute('aria-current','page')
      button.closest('details').open=true
    }else button.removeAttribute('aria-current')
  })
}
function syncTheme(){
  if(page()==='try')history.replaceState(null,'','#try/'+active+'/'+(dark?'night':'day'))
}
function switchCase(id){
  const target='#try/'+id+'/'+(dark?'night':'day')
  if(location.hash===target)navigate()
  else location.hash=target
}
function message(text){
  state.message=text
  update()
  timer=setTimeout(()=>{state.message='';state.undo=null;update()},state.undo?9000:3200)
}
function tab(key){
  clearTimeout(refreshTimer)
  if(state.tab==='near'&&!state.located)state.blocker=state.case
  if(state.tab==='near'&&key!=='near')state.litres=40
  state.tab=key
  state.case=key==='near'&&!state.located?state.blocker:key
  state.detail=''
  state.sheet=''
  state.message=''
  update(true)
}
function interact(cmd,key,value){
  const s=state
  if(cmd==='noop')return
  if(s.case==='saving'&&!['theme','large','width','reset','state'].includes(cmd))return
  if(['theme','large','width'].includes(cmd)){
    scrollTop=document.querySelector('.live .scroller')?.scrollTop||0
    if(cmd==='theme'){dark=!dark;syncTheme()}
    if(cmd==='large')large=!large
    if(cmd==='width')narrow=!narrow
    render(false)
    document.querySelector('[data-do="'+cmd+'"]')?.focus({preventScroll:true})
    return
  }
  clearTimeout(timer)
  const originalCase=s.case
  const removed=s.undo
  s.undo=null
  s.message=''
  switch(cmd){
    case 'group':filter=Number(key);render(false);break
    case 'compare':comparison=Number(key);render(false);break
    case 'state':switchCase(key);break
    case 'reset':large=false;narrow=false;dark=false;switchCase('near');break
    case 'dismiss':{
      const sheet=s.sheet
      s.sheet=''
      if(s.case.endsWith('Menu'))s.case='near'
      update()
      if(sheet)document.querySelector('.live [data-do="sheet:'+sheet+'"]')?.focus({preventScroll:true})
      break
    }
    case 'tab':tab(key);break
    case 'sheet':s.sheet=key;update();break
    case 'detail':s.detail=key;update(true);break
    case 'back':tab('prefs');break
    case 'pick':
      s[key]=Number(value)
      if(s.sheet){
        s.sheet=''
        s.case='near'
        update(true)
        document.querySelector('.live [data-do="sheet:'+key+'"]')?.focus({preventScroll:true})
      }else{
        s.case='saving';update()
        timer=setTimeout(()=>tab('prefs'),420)
      }
      break
    case 'clear':Object.assign(s,{fuel:0,radius:0,brand:0});tab('near');break
    case 'allow':s.located=true;tab('near');message('위치 확인 예시 · 서울특별시 역삼동');break
    case 'retry':if(s.tab==='near')s.located=true;tab(s.tab);break
    case 'sort':
      s.sort=1-s.sort
      if(['near','distance'].includes(s.case))s.case=s.sort?'near':'distance'
      update(true)
      break
    case 'refresh':
      s.case='refresh';update(true)
      clearTimeout(refreshTimer)
      refreshTimer=setTimeout(()=>{if(s.case==='refresh'){s.case=originalCase==='approx'?'approx':'near';update()}},1150)
      break
    case 'volume':
      s.litres=s.litres===60?20:s.litres+20
      update()
      break
    case 'jump':{
      update()
      const list=document.querySelector('.live .scroller')
      const row=list.querySelector('[data-do="go:'+key+'"]')
      if(!row)break
      const filters=list.querySelector('.quickFilters')
      const top=getComputedStyle(filters).position==='sticky'?filters.offsetHeight:0
      list.scrollTop+=row.getBoundingClientRect().top-list.getBoundingClientRect().top-top
      row.focus({preventScroll:true})
      break
    }
    case 'watchSort':s.watchPrice=!s.watchPrice;update(true);break
    case 'undo':
      if(removed&&!s.saved.includes(removed.id)){
        s.saved.splice(removed.index,0,removed.id)
        s.case='watch'
      }
      update()
      break
    case 'save':{
      const saved=s.saved.includes(key)
      if(saved&&s.tab==='watch')s.undo={id:key,index:s.saved.indexOf(key)}
      s.saved=saved?s.saved.filter(id=>id!==key):[key,...s.saved]
      if(s.tab==='watch'&&!s.saved.length)s.case='noSaved'
      message(saved?'관심 주유소에서 지웠어요.':'관심 주유소에 저장했어요.')
      break
    }
    case 'go':message(key.startsWith('DEMO-')?'예시 주유소는 길찾기를 지원하지 않아요':'길찾기 예시 · '+choice(s,'map')+'에서 '+seed[key].name+' 목적지 열기');break
  }
}
document.addEventListener('click',e=>{
  const target=e.target.closest('[data-do]')
  if(target)interact(...target.dataset.do.split(':'))
  const link=e.target.closest('a')
  if(link&&link.getAttribute('href')===location.hash)navigate()
})
document.addEventListener('change',e=>{if(e.target.id==='selector')switchCase(e.target.value)})
document.addEventListener('keydown',e=>{
  if(page()!=='try')return
  if(e.key==='Tab'&&state.sheet&&document.activeElement.closest('.sheet')){
    const buttons=document.querySelectorAll('.sheet button')
    const first=buttons[0],last=buttons[buttons.length-1]
    if(e.shiftKey&&document.activeElement===first){e.preventDefault();last.focus()}
    if(!e.shiftKey&&document.activeElement===last){e.preventDefault();first.focus()}
  }
  if(e.key!=='Escape')return
  if(state.sheet||state.message)interact('dismiss')
  else if(state.detail)interact('back')
  else if(state.tab!=='near')interact('tab','near')
  else location.hash='gallery'
})
let touch
document.addEventListener('touchstart',e=>{
  const el=e.target.closest('.live .near .scroller')
  touch=el&&!el.scrollTop&&el.querySelector('.sunlit')?e.touches[0].clientY:null
},{passive:true})
document.addEventListener('touchend',e=>{
  if(touch!=null&&e.changedTouches[0].clientY-touch>82)interact('refresh')
  touch=null
},{passive:true})
window.addEventListener('resize',fit)
window.addEventListener('hashchange',navigate)
navigate()
document.fonts.ready.then(fit)
