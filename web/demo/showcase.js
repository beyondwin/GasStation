const repo = 'https://github.com/beyondwin/GasStation'
const apk = repo + '/releases/download/v1.6.1/GasStation-1.6.1-demo-debug.apk'
const getApk = `<a class="jump" href="${apk}">데모 APK 받기 ${icon('open',18)}</a>`
const designPages = [['gallery','화면 모음'],['system','컴포넌트'],['brand','브랜드']]
function topbar(){
  const current = page()
  const items = [['intro','앱 소개'],['calculator','주유 계산실'],['gallery','디자인'],['engineering','개발 이야기']]
  return `<a class="brandLink" href="#intro">${wordmark}</a>
    <nav aria-label="사이트 메뉴">${items.map(([id,label])=>`<a ${(designPages.some(([p])=>p===current)?'gallery':current)===id?'aria-current="page"':''} href="#${id}">${label}</a>`).join('')}</nav>
    ${current==='intro'||current==='try'?`<a class="github" href="${repo}">GitHub ${icon('open',16)}</a>`:startLink}`
}
function designMenu(){
  return `<nav class="subnav" aria-label="디자인 자료">${designPages.map(([id,label])=>`<a href="#${id}" ${page()===id?'aria-current="page"':''}>${label}</a>`).join('')}</nav>`
}
function road(){
  return `<svg class="road" viewBox="0 0 1440 900" preserveAspectRatio="none" aria-hidden="true">
    <g stroke-width="248"><path id="curve" d="M370 1100C460 632 1048 817 1196 411S1472 132 1620 40"/></g>
    <use href="#curve" stroke="white" stroke-width="5" stroke-dasharray="47 37"/>
  </svg>`
}
function volumeButtons(current,command){
  return `<div class="litres" role="group" aria-label="주유량">${[20,40,60].map(n=>
    `<button data-do="${command}:${n}" aria-pressed="${current===n}">${n}L</button>`).join('')}</div>`
}
function cover(){
  return `<section class="cover">
    ${road()}
    <div class="spread">
      <div class="pitch">
        <h1>한눈에 가격,<br>한 번에 길찾기.</h1>
        <p id="quote" aria-live="polite"></p>
        ${volumeButtons(state.litres,'litres')}
        <small>강남역 데모 가격 · 2026. 4. 18. · 이동 비용 제외</small>
        <div class="buttons">${startLink}${getApk}</div>
      </div>
      <div class="handset"><div class="frame live">${screen(state)}</div></div>
    </div>
    <button class="explore" data-do="explore">${icon('down',21)} 주요 기능 둘러보기</button>
  </section>
  ${story()}
  <section class="movie" id="movie">
    <div><h2>이제 직접<br>출발해 볼까요?</h2>
      <p>관심 주유소를 저장하고 길찾기까지 이어지는 과정을 웹에서 체험해 보세요.</p>
      <div class="buttons">${startLink}${getApk}</div>
      <div class="resources">
        <a href="reports/index.html">Android 화면 20장 ${icon('open',18)}</a>
        <a href="GasStation-Guide.pdf">화면 안내서 PDF ${icon('open',18)}</a>
        ${goLabel('개발 이야기','engineering')}
      </div>
    </div>
    <figure><video controls playsinline preload="none" aria-label="Android 실제 조작 영상" poster="evidence/current/near.webp" src="evidence/current/demo.mp4"></video>
      <figcaption>Android 데모 · 24초</figcaption>
      <details><summary>영상 내용 읽기${icon('down',20)}</summary>주유량을 60L로 바꾸고 최저가 주유소로 이동합니다. 관심 목록을 가격순으로 정렬하고, 관심을 해제한 뒤 실행 취소로 복원합니다.</details>
    </figure>
  </section>
  <footer>${wordmark}<a href="${repo}">GitHub</a><a href="${repo}/releases/tag/v1.6.1">v1.6.1</a><a href="#intro">맨 위로</a></footer>`
}
function updatePitch(){
  const rows=query(state), fuel=choice(state,'fuel')
  const difference=(average(rows)-Math.min(...rows.map(i=>i.value)))*state.litres
  const quote=document.querySelector('#quote')
  quote.innerHTML=rows.length>1?`${fuel} ${state.litres}L를 넣으면<br>최저가는 주변 평균보다 <strong>${won(difference)}</strong> 저렴해요.`:
    rows.length?`${fuel} ${state.litres}L 주유 금액은 <strong>${won(rows[0].value*state.litres)}</strong>이에요.<br>한 곳만 있어 평균 비교는 생략했어요.`:
    '조건에 맞는 주유소가 없어요.<br>반경이나 유종을 바꿔 보세요.'
  document.querySelectorAll('.pitch .litres button').forEach(b=>b.setAttribute('aria-pressed',b.dataset.do==='litres:'+state.litres))
  document.querySelectorAll('.intro .buttons .action').forEach(a=>a.href=experienceHash(state,false))
}
const chapters=[
  ['가까운 곳과<br>저렴한 곳 사이.','거리순으로 보다가 가장 저렴한 곳이 궁금하면 노란 요약을 눌러 보세요. 목록 순서는 그대로 두고 그 주유소까지 이동해요.'],
  ['한 번 채울 때<br>얼마나 다를까요?',''],
  ['자주 가는 곳은<br>한 번에 모아두세요.','북마크를 누르면 관심 목록에 남아요. 가격이 없는 곳도 사라지지 않고, 실수로 지우면 되돌릴 수 있어요.'],
  ['해가 지면<br>가격이 더 또렷하게.','주변이 어두워지면 넓은 노란 배경은 줄이고, 가장 중요한 숫자에 빛을 남겨요.'],
  ['연결이 끊겨도<br>마지막 가격은 그대로.','같은 조건에서 조회에 실패하면 저장한 가격과 확인 시각을 함께 보여줘요. 오래된 가격인지 확인하고 다시 조회하세요.']
]
let storyIndex=-1, storyState, storyObserver, storyLitres=40
function story(){
  storyLitres=state.litres
  return `<section class="story" aria-label="주요 기능">
    <div class="storyVisual" aria-hidden="true">
      <svg class="lane" viewBox="0 0 650 800" preserveAspectRatio="none" fill="none">
        <g stroke-width="106"><path id="lanePath" d="M-160 635C220 690 340 600 419 336S570 4 853 80"/></g>
        <use href="#lanePath" stroke-width="3" stroke-dasharray="32 25"/>
      </svg><div class="storyPhone"><div class="frame" inert></div></div></div>
    <div class="chapters">${chapters.map(([title,copy],i)=>`<article data-step="${i}">
      <h2>${title}</h2>
      ${i===1?`<p aria-live="polite" id="storyQuote">${storyPrice()}</p>${volumeButtons(storyLitres,'storyLitres')}`:`<p>${copy}</p>`}
      ${[`<button class="storyAction" data-do="storySort">${icon('sort',20)} 가격순으로 보기</button>`,
        goLabel('두 곳 비교하기','calculator'),goLabel('관심 목록 체험','try/watch/day'),
        goLabel('야간 모드 체험','try/near/night'),goLabel('저장된 가격 보기','try/stale/night')][i]}
    </article>`).join('')}</div>
  </section>`
}
function storyPrice(){
  const rows=query(scene('near'))
  const gap=average(rows)-Math.min(...rows.map(i=>i.value))
  return `휘발유 최저가와 평균은 1L에 ${won(gap)} 차이예요. ${storyLitres}L를 채우면 ${won(gap*storyLitres)} 차이가 나요. 이동 비용은 제외했어요.`
}
function setStoryVolume(amount){
  storyLitres=amount
  document.querySelector('#storyQuote').textContent=storyPrice()
  document.querySelectorAll('.chapters .litres button').forEach(button=>button.setAttribute('aria-pressed',button.dataset.do==='storyLitres:'+amount))
  storyIndex=-1
  showStep(1)
}
function showStep(i,flip=false){
  if(i===storyIndex&&!flip)return
  const box=document.querySelector('.story')
  if(!box)return
  const phone=box.querySelector('.frame')
  const previous=Array.from(phone.querySelectorAll('.stationInfo'),b=>[b.dataset.do,b.offsetTop])
  storyIndex=i
  if(!flip)storyState=scene(i===2?'watch':i===4?'stale':'near')
  const s=storyState
  s.preview=true
  if(flip)s.sort=1-s.sort
  if(i===1){s.sort=1;s.litres=storyLitres}
  box.classList.toggle('dusk',i>=3)
  box.querySelector('.storyAction').innerHTML=icon('sort',20)+(s.sort?' 거리순으로 보기':' 가격순으로 보기')
  phone.innerHTML=screen(s,i>=3)
  if(i===0){
    const example=phone.querySelector('.sortbar button')
    example.classList.add('highlightSort')
  }
  if(matchMedia('(prefers-reduced-motion: reduce)').matches)return
  if(flip){
    for(const [id,y] of previous){
      const row=phone.querySelector('[data-do="'+id+'"]')
      if(row)row.parentElement.animate([{transform:`translateY(${y-row.offsetTop}px)`},{transform:'none'}],{duration:470,easing:'cubic-bezier(.2,.8,.25,1)'})
    }
  }else if(i===1){
    phone.querySelector('.volume')?.animate([{background:'#fff'},{background:'transparent'}],{duration:520})
  }else if(i===3){
    phone.querySelector('.art')?.animate([{filter:'brightness(.6)'},{filter:'brightness(1.16)'},{filter:'none'}],{duration:700})
  }else if(i===2){
    phone.querySelector('.bookmark')?.animate([{transform:'translateY(-45px)',opacity:0},{transform:'none',opacity:1}],{duration:450})
  }else phone.animate([{opacity:.65},{opacity:1}],{duration:350})
}
function startStory(){
  updatePitch()
  showStep(0)
  observeSteps()
}
function observeSteps(){
  storyObserver?.disconnect()
  storyObserver=new IntersectionObserver(entries=>{
    for(const entry of entries)if(entry.isIntersecting&&entry.target.isConnected)showStep(Number(entry.target.dataset.step))
  },{rootMargin:matchMedia('(max-width:760px)').matches?'-61% 0px -29% 0px':'-43% 0px -43% 0px'})
  document.querySelectorAll('.chapters article').forEach(step=>storyObserver.observe(step))
}
function engineering(){
  const topics=[
    ['뒤늦게 온 가격은 어디로 갈까?','휘발유를 조회하는 동안 경유로 바꿔도 이전 응답이 새 목록을 덮지 않게 요청 조건을 구분합니다. 위치 요청과 검색 관찰, 새로고침, 화면 상태 조합도 나눴습니다.','state-model','상태 모델'],
    ['연결이 끊겼을 때의 0건','빈 결과도 조회에 성공한 기록입니다. 같은 조건의 결과가 있으면 화면에 남기고 갱신 실패를 알립니다. 저장된 기록 자체가 없을 때는 다시 시도할 방법을 안내합니다.','offline-strategy','오프라인 전략'],
    ['가격이 없는 곳도 관심 목록에','경유 가격이 5곳 중 4곳에만 있다면 평균은 4곳으로 계산합니다. 나머지 한 곳도 목록에 남고, 관심 해제 직후에는 실행 취소할 수 있습니다.','project-reading-guide','구현과 테스트'],
    ['큰 글자에서도 단위까지','가격, 거리, 이름을 우선하고 공간이 부족할 때는 그림을 줄입니다. 200% 글자와 좁은 화면, 주간과 야간에서 배치와 접근성을 함께 점검합니다.','history/drive/LAYOUT','작은 화면과 큰 글자'],
    ['실제 기기에서 걸린 시간','2026년 12월 12일 Galaxy S20+ 5G, Android 13에서 측정했습니다. 콜드 시작 10회 중앙값은 첫 표시 294.731ms, 전체 표시 486.174ms였습니다. 새로고침에서는 프레임 표시 기한 초과 시간이 95백분위에서 5.460ms였습니다.','performance','측정 조건과 결과']
  ]
  return `<section class="wrap writing">
    <h1>가격 한 줄이<br>목록에 오르기까지.</h1>
    <p>주유주유소 Android 앱의 설계와 검증 기록입니다. 아래 수치는 Android 앱에서 측정했습니다.</p>
    <figure><img src="evidence/current/near.webp" alt="주변 가격과 거리"><img src="evidence/current/diesel.webp" alt="경유 가격이 없는 관심 주유소"><img src="evidence/current/dark-near.webp" alt="야간 화면"></figure>
    <h2>화면과 데이터가 만나는 곳</h2>
    <p>Compose 화면은 도메인 유스케이스에 검색을 요청합니다. 데이터 계층이 원격 응답과 Room 캐시를 조합하고 화면은 그 결과에 맞춰 갱신됩니다. 외부 지도 앱 실행과 각 모듈의 연결은 앱 모듈이 맡습니다.</p>
    <a class="jump" href="${repo}/blob/main/docs/architecture.md">아키텍처 읽기 ${icon('open',17)}</a>
    ${topics.map(([title,copy,path,label])=>`<article><h2>${title}</h2><p>${copy}</p><a class="jump" href="${repo}/blob/main/docs/${path}.md">${label} ${icon('open',17)}</a></article>`).join('')}
    <div class="resources"><a href="reports/index.html">실제 앱과 영상</a>${goLabel('44개 화면 보기','gallery')}</div>
  </section>`
}
