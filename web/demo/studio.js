const main=document.querySelector('#main'), header=document.querySelector('#header')
const space=['intro','gallery','system','brand','try','engineering','calculator']
const params=new URLSearchParams(location.search)
let dark=params.has('night'),large=false,filter=0,narrow=false
let galleryPosition
let active='near',state=scene(),timer,refreshTimer,scrollTop=0,lastPage
const route=()=>location.hash.slice(1).split('?')[0].split('/')
const page=()=>space.includes(route()[0])?route()[0]:'intro'
const startLink=`<a class="action" href="#try/near">${icon('play',16,true)} 직접 써보기</a>`
const goLabel=(name,link)=>`<a class="jump" href="#${link}">${name}${icon('arrow',19)}</a>`
function themeSwitch(){
  return `<button class="switch" data-do="theme" aria-pressed="${dark}" title="라이트·다크 전환">${icon(dark?'moon':'sun',19)}${dark?'다크':'라이트'}</button>`
}
function device(id,night=false){
  return `<div class="frame" inert>${screen({...scene(id),preview:true},night)}</div>`
}
const heading=(title,sub)=>`<div class="heading"><h1>${title}</h1><p>${sub}</p></div>`
function designHeading(sub,filters=''){
  const theme=`<div class="previewTheme" role="group" aria-label="미리보기 테마">
    <button data-do="theme:day" aria-pressed="${!dark}" aria-label="라이트">${icon('sun',17)}<span>라이트</span></button>
    <button data-do="theme:night" aria-pressed="${dark}" aria-label="다크">${icon('moon',17)}<span>다크</span></button>
  </div>`
  return heading('디자인',sub)+`<div class="designNav">${designMenu()}${page()==='brand'?'':theme}${filters}</div>`
}
function thumb(id){
  return `<a class="thumb" data-screen="${id}" href="#try/${id}/${dark?'night':'day'}">
    <span>${titles[id]}${icon('open',17)}</span>
    <div class="mini">${device(id,dark)}</div></a>`
}
function gallery(){
  const filters=`<div class="filterbar" role="group" aria-label="화면 분류">
    ${[...groups.map(g=>g[0]),'전체'].map((g,i)=>`<button data-do="group:${i}" aria-pressed="${filter===i}">${g}</button>`).join('')}
  </div>`
  const ids=groups[filter]?Object.keys(groups[filter][1]):pages
  return `<section class="wrap">${designHeading(`${pages.length}개 화면 중 하나를 골라 직접 써 보세요.`,filters)}
    <div class="galleryGrid">${ids.map(thumb).join('')}</div></section>`
}
const anchors={
  near:'최저가를 눌러 해당 주유소로 이동하세요.',
  watch:'저장순을 누르면 가격순으로 바뀝니다.',
  prefs:'바꿀 항목을 선택하세요.'
}
const textFor={
  splash:'화면을 누르면 주변 주유소로 이동합니다.',
  brand:'로고 옆에서 브랜드 이름을 확인하세요.',
  single:'한 곳만 찾으면 평균과 차액은 생략합니다.',
  tie:'여러 곳이 같은 최저가입니다.',
  stale:'가격을 지우지 않고 조회 시각을 함께 표시합니다.',
  missing:'가격이 있는 곳만 평균에 포함합니다.',
  noPrice:'가격이 없어도 목록에 남습니다.',
  cachedEmpty:'지난 검색에서도 결과가 없었습니다.',
  approx:'실제 거리와 차이가 날 수 있습니다.',
  saving:'다른 예시를 고르면 저장 화면을 나갑니다.',
}
function note(s){
  if(s.sheet)return '목록과 설정에 함께 적용됩니다.'
  if(s.detail)return textFor[s.detail]||'선택하면 바로 저장됩니다.'
  return textFor[s.case]||guides[s.case]?.[2]||anchors[s.tab]
}
function scenarios(){
  return groups.map(([name,items])=>`<optgroup label="${name}">${Object.keys(items).map(id=>`<option value="${id}" ${id===active?'selected':''}>${titles[id]}</option>`).join('')}</optgroup>`).join('')
}
function specimens() {
  const s=scene('watch'),rows=query(s),watch=query(s,true)
  return [
    ['주변 주유소','행을 누르면 길찾기, 북마크를 누르면 관심에 저장합니다.',`<div class="sunlit">${bar(`<span class="location">${icon('pin',22,true)}강남역 2번 출구</span>`,icon('refresh',22))}${summary(s,rows)}</div><div class="paper">${filters(s)}<div class="sortbar"><b>주변 36곳</b><button>${icon('sort',16)}가격순</button></div><div class="rows">${rows.slice(0,2).map(i=>stationRow(i,s)).join('')}</div></div>`,'near'],
    ['관심 주유소','선택한 유종의 가격이 없어도 저장한 곳은 남아요.',bar('관심 주유소')+`<div class="rows">${stationRow(watch[1],s,true)}${stationRow({...watch[2],value:null},s,true)}</div>`,'missing'],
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
  return `<section class="wrap">${designHeading('예시를 눌러 실제 화면을 보세요.')}
  <div class="shelf">${specimens().map(([title,desc,html,id])=>`<article>
    <a href="#try/${id}/${dark?'night':'day'}"><h2>${title}${icon('open',18)}</h2><p>${desc}</p>
    <div inert class="sample ${dark?'dark':''}">${html}</div></a></article>`).join('')}</div>
  </section>`
}
function brand(){
  const palette=[['#FFDC00','주요 행동'],['#17191C','기본 글자'],['#FFFFFF','목록 바탕'],['#181A1E','야간 바탕'],['#CD3636','가격 상승'],['#1762CD','가격 하락']]
  return `<section class="wrap identity">${designHeading('기름방울에 길찾기 화살표를 담았습니다.')}
    <div class="logos"><div>${wordmark}</div><div><img src="assets/mark.svg" alt="앱 아이콘"></div></div>
    <div class="notes"><h2>가격을 읽고 바로 출발</h2><p>정차한 운전자가 가장 먼저 확인할 숫자에 가장 큰 자리를 줍니다. 저렴한 곳과 가까운 곳을 같은 행에서 비교하고, 행을 눌러 자주 쓰는 지도 앱으로 이어갑니다.</p></div>
    <div class="palette">${palette.map(([hex,name])=>`<div><div style="background:${hex}"></div><b>${name}</b><span>${hex}</span></div>`).join('')}</div>
    <div class="notes"><h2>낮에는 밝게, 밤에는 차분하게</h2><p>노랑은 가격을 읽는 출발점과 선택한 항목, 주요 행동에 씁니다. 밤에는 넓은 노란 면을 줄이고 검은 바탕 위에 가격만 밝게 남깁니다.</p></div>
    <div class="type">
      <div>${price(1968,'원/L')}<small>Manrope 800 · 최저가 49sp / 행 가격 29sp</small></div>
      <div><b>강남역 2번 출구</b><small>Pretendard · 제목 25sp / 본문 16sp / 보조 13sp</small></div>
    </div>
    <div class="notes"><h2>짧게 말하고, 근거를 남기기</h2><p>‘가장 좋은 주유소’ 대신 ‘휘발유 최저가’처럼 비교한 기준을 씁니다. 조회가 늦어지면 ‘저장된 가격이에요’라고 알리고 마지막 갱신 시각을 붙입니다.</p></div>
    <div class="artLine">${['station','bookmark','location'].map(a=>art(a)).join('')}</div>
    <div class="notes"><h2>작은 주유소 한 채</h2><p>입체 그림은 가격 요약과 안내에만 둡니다. 주유소 행에는 실제 브랜드 로고를 써서 찾는 곳을 빠르게 구분할 수 있게 했습니다.</p></div>
    ${goLabel('컴포넌트 보기','system')}</section>`
}
function fit(){
  const grid=main.querySelector('.galleryGrid')
  if(grid){
    const preview=grid.querySelector('.mini')
    const frame=preview.querySelector('.frame')
    const available=innerHeight-(preview.getBoundingClientRect().top+scrollY)-24
    grid.style.setProperty('--phone-width',Math.floor(available*frame.offsetWidth/frame.offsetHeight)+'px')
  }
  document.querySelectorAll('.mini,.handset,.storyPhone,.labstage').forEach(el=>{
    const frame=el.querySelector('.frame')
    if(!frame)return
    const ratio=Math.min(el.clientWidth/frame.offsetWidth,el.clientHeight/frame.offsetHeight)
    frame.style.transform='scale('+ratio+')'
  })
}
function loadCase(id){
  clearTimeout(timer)
  clearTimeout(refreshTimer)
  active=Object.hasOwn(titles,id)?id:'near'
  state=scene(active)
  scrollTop=0
}
function render(resetScroll=true){
  const section=page()
  storyObserver?.disconnect()
  storyIndex=-1
  if(lastPage!==section){clearTimeout(timer);clearTimeout(refreshTimer)}
  if(panel.open)panel.close()
  lastPage=section
  document.body.className=section
  header.innerHTML=topbar()
  main.innerHTML=({intro:cover,gallery,try:lab,system,brand,engineering,calculator})[section]()
  document.title=(main.querySelector('.subnav [aria-current]')?.textContent||main.querySelector('h1')?.innerText.replaceAll('\n',' ')||'앱 소개')+' · 주유주유소'
  if(section==='intro')startStory()
  if(section==='calculator')initCalculator()
  fit()
  if(resetScroll)window.scrollTo(0,0)
  main.querySelector('.live .scroller')?.scrollTo(0,scrollTop)
  if(section==='try'){
    syncControls()
    syncExperience()
  }
  const rail=main.querySelector('.rail')
  const current=rail?.querySelector('[aria-current]')
  if(current)rail.scrollTop=current.getBoundingClientRect().top-rail.getBoundingClientRect().top-80
}
function navigate(){
  const section=page()
  const returning=section==='gallery'&&lastPage==='try'&&galleryPosition
  if(section==='try'){
    if(lastPage&&lastPage!=='try')returnTo='#'+lastPage
    restoreExperience()
  }else if(section==='intro'){
    loadCase('near')
    if(remember)applyPreferences(state,new URLSearchParams(readLocal(prefKey)))
    dark=false
    large=false
    narrow=false
  }
  render()
  const previous=returning&&main.querySelector(`.thumb[data-screen="${returning.id}"]`)
  if(previous){
    const top=Math.max(0,Math.min(returning.top,innerHeight-previous.offsetHeight))
    window.scrollBy(0,previous.getBoundingClientRect().top-top)
  }
  if(section!=='try')galleryPosition=null
  const focusTarget=previous||main.querySelector('.live .sheet button')||main
  focusTarget.focus({preventScroll:true})
}
function update(reset=false){
  const el=document.querySelector('.live')
  if(!el)return
  const old=document.activeElement?.dataset.do
  scrollTop=reset?0:el.querySelector('.scroller').scrollTop
  el.innerHTML=screen(state,dark,large)
  el.querySelector('.scroller').scrollTop=scrollTop
  if(page()==='try'){
    document.querySelector('.note').textContent=note(state)
    syncControls()
  }
  syncExperience(true)
  if(state.sheet){
    el.querySelector('.tabs')?.setAttribute('inert','')
    el.querySelector('.sheet button')?.focus({preventScroll:true})
  }else if(old)el.querySelector('[data-do="'+old+'"]')?.focus({preventScroll:true})
}
function syncControls(){
  const id=screenId(state)
  if(!titles[id])return
  document.querySelector('#selector').value=id
  document.querySelectorAll('.rail button').forEach(button=>{
    if(button.dataset.do==='state:'+id){
      button.setAttribute('aria-current','page')
      button.closest('details').open=true
    }else button.removeAttribute('aria-current')
  })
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
  if(page()==='try'&&state.tab==='near'&&key!=='near')state.litres=40
  state.tab=key
  state.case=key==='near'&&!state.located?state.blocker:key
  state.detail=''
  state.sheet=''
  state.message=''
  update(true)
}
function interact(cmd,key,value){
  const s=state
  if(cmd==='noop'||cmd==='fill')return
  if(cmd==='closePanel'){panel.close();return}
  if(cmd==='tools'){
    const tools=document.querySelector('.tools')
    const open=tools.classList.toggle('expanded')
    document.querySelector('[data-do="tools"]').setAttribute('aria-expanded',open)
    document.querySelector('.labstage').inert=open
    if(open)tools.querySelector('select').focus()
    else document.querySelector('[data-do="tools"]').focus()
    return
  }
  if(cmd==='share'){copyAddress();return}
  if(cmd==='storyLitres'){setStoryVolume(Number(key));return}
  if(cmd==='storySort'){
    if(storyIndex!==0)showStep(0)
    showStep(0,true)
    return
  }
  if(cmd==='explore'){document.querySelector('.story').scrollIntoView({behavior:matchMedia('(prefers-reduced-motion: reduce)').matches?'instant':'smooth'});return}
  if(cmd==='litres'){
    if(s.case==='saving')return
    s.sheet=''
    s.litres=Number(key)
    if(s.tab!=='near')tab('near')
    else update(true)
    return
  }
  if(['try','intro'].includes(page())&&s.case==='saving'&&!['theme','large','width','reset','state'].includes(cmd))return
  if(['theme','large','width'].includes(cmd)){
    scrollTop=document.querySelector('.live .scroller')?.scrollTop||0
    if(cmd==='theme')dark=key?key==='night':!dark
    if(cmd==='large')large=!large
    if(cmd==='width')narrow=!narrow
    const expanded=document.querySelector('.tools.expanded')
    render(false)
    if(expanded)interact('tools')
    document.querySelector('[data-do="'+(key?cmd+':'+key:cmd)+'"]')?.focus({preventScroll:true})
    return
  }
  clearTimeout(timer)
  const originalCase=s.case
  const removed=s.undo
  s.undo=null
  s.message=''
  switch(cmd){
    case 'group':
      filter=Number(key)
      render(false)
      document.querySelector('.filterbar [aria-pressed=true]').focus({preventScroll:true})
      break
    case 'state':switchCase(key);break
    case 'reset':
      remember=false
      writeLocal(prefKey,null)
      large=false;narrow=false;dark=false;switchCase('near');break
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
      list.scrollTop+=(row.getBoundingClientRect().top-list.getBoundingClientRect().top)/(list.getBoundingClientRect().width/list.offsetWidth)-top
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
      message(saved?'관심에서 해제했어요':'관심에 저장했어요')
      break
    }
    case 'go':update();openRoute(key,s);break
  }
}
document.addEventListener('click',e=>{
  const target=e.target.closest('[data-do]')
  if(target)interact(...target.dataset.do.split(':'))
  const link=e.target.closest('a')
  if(link?.classList.contains('thumb')&&!e.metaKey&&!e.ctrlKey&&!e.shiftKey){
    galleryPosition={id:link.dataset.screen,top:link.getBoundingClientRect().top}
  }
  if(link&&link.getAttribute('href')===location.hash)navigate()
})
document.addEventListener('change',e=>{if(e.target.id==='selector')switchCase(e.target.value)})
document.addEventListener('keydown',e=>{
  if(panel.open||!['try','intro'].includes(page()))return
  if(e.key==='Escape'&&document.querySelector('.tools.expanded')){interact('tools');return}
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
  else if(page()==='try')location.hash=returnTo
})
let touch
document.addEventListener('touchstart',e=>{
  const el=e.target.closest('.try .live .near .scroller')
  touch=el&&!el.scrollTop&&el.querySelector('.sunlit')?e.touches[0].clientY:null
},{passive:true})
document.addEventListener('touchend',e=>{
  if(touch!=null&&e.changedTouches[0].clientY-touch>82)interact('refresh')
  touch=null
},{passive:true})
matchMedia('(max-width:760px)').addEventListener('change',()=>{
  if(page()==='intro')observeSteps()
})
window.addEventListener('resize',()=>{
  if(innerWidth>760&&document.querySelector('.tools.expanded'))interact('tools')
  fit()
})
window.addEventListener('hashchange',navigate)
navigate()
document.fonts.ready.then(fit)
