const panel=document.querySelector('#panel')
const prefKey='gasstation.web.preferences.v1'
const fuelCodes=['gasoline','diesel','premium','kerosene','lpg']
const savedIds=ids=>Array.isArray(ids)?[...new Set(ids.filter(id=>typeof id==='string'&&Object.hasOwn(seed,id)))]:[]
function readLocal(key){
  try{return JSON.parse(localStorage.getItem(key))}catch{return null}
}
function writeLocal(key,value){
  try{
    if(value===null)localStorage.removeItem(key)
    else localStorage.setItem(key,JSON.stringify(value))
    return true
  }catch{return false}
}
function preferences(s){
  const p=new URLSearchParams()
  p.set('fuel',fuelCodes[s.fuel])
  p.set('radius',s.radius+3)
  p.set('brand',brands[s.brand])
  p.set('sort',s.sort?'price':'distance')
  p.set('map',s.map)
  p.set('litres',s.litres)
  p.set('order',s.watchPrice?'price':'saved')
  p.set('saved',s.saved.join(','))
  return p
}
function applyPreferences(s,p){
  for(const [name,list] of Object.entries({fuel:fuelCodes,radius:['3','4','5'],brand:brands,sort:['distance','price'],map:['0','1','2']})){
    const n=list.indexOf(p.get(name))
    if(n>=0)s[name]=n
  }
  if(['20','40','60'].includes(p.get('litres')))s.litres=Number(p.get('litres'))
  if(p.has('saved'))s.saved=savedIds(p.get('saved').split(','))
  if(p.has('order'))s.watchPrice=p.get('order')==='price'
}
let remember=typeof readLocal(prefKey)==='string'
let returnTo='#intro'
const storedEntry=history.state?.entry
if(['#intro','#calculator','#engineering','#gallery','#brand','#system'].includes(storedEntry))returnTo=storedEntry
function screenId(s){
  if(s.sheet)return s.sheet+'Menu'
  if(s.case==='saving'||s.case==='saveFail')return s.case
  if(s.detail)return s.detail
  return s.case
}
function experienceHash(s,night,expanded=false){
  const id=screenId(s), base=scene(id)
  const p=preferences(s), defaults=preferences(base)
  for(const key of defaults.keys())if(p.get(key)===defaults.get(key))p.delete(key)
  if(!s.located&&s.tab!=='near')p.set('block',s.blocker||'permission')
  if(expanded&&large)p.set('text','200')
  if(expanded&&narrow)p.set('width','360')
  return '#try/'+id+'/'+(night?'night':'day')+(p.size?'?'+p:'')
}
function restoreExperience(){
  const [,id,theme]=route()
  const p=new URLSearchParams(location.hash.split('?')[1])
  loadCase(id)
  dark=theme?theme==='night':params.has('night')
  large=p.get('text')==='200'
  narrow=p.get('width')==='360'
  if(remember&&id==='near'&&!theme&&!p.size)applyPreferences(state,new URLSearchParams(readLocal(prefKey)))
  applyPreferences(state,p)
  if(blocked.includes(p.get('block'))&&state.tab!=='near'){
    state.located=false
    state.blocker=p.get('block')
  }
}
function syncExperience(save=false){
  if(save&&remember&&state.case!=='saving'&&!writeLocal(prefKey,preferences(state).toString())){
    remember=false
    const input=document.querySelector('#remember')
    if(input)input.checked=false
    const status=document.querySelector('.copied')
    if(status)status.textContent='브라우저에 저장하지 못했어요. 체험 링크를 복사해 주세요.'
  }
  if(page()==='intro'){updatePitch();return}
  if(page()!=='try')return
  const target=experienceHash(state,dark,true)
  if(location.hash!==target||history.state?.entry!==returnTo){
    history.replaceState({entry:returnTo},'',target)
  }
}
function showPanel(title,body){
  panel.innerHTML=`<div class="panelHead"><h2 id="panelTitle">${title}</h2><button data-do="closePanel" aria-label="닫기">${icon('close')}</button></div>${body}`
  if(!panel.open)panel.showModal()
}
function openRoute(key,s){
  const item=seed[key], amount=item.prices[fuels[s.fuel]]?.[0]
  showPanel(choice(s,'map')+' 길찾기 미리보기',`<section class="routeDemo">
    <div class="routeDrawing" aria-hidden="true">
      <svg viewBox="0 0 344 150" fill="none">
        <path stroke="#fff" stroke-width="15" d="M-10 40h364M-10 110h364M48 -10v170M289 -10v170M135 -10v170M222 -10v170M-20 0l400 165"/>
        <path stroke="#17191c" stroke-width="8" stroke-linejoin="round" d="M48 110H135V40H289"/>
        <circle cx="48" cy="110" r="10" fill="#fff" stroke="#17191c" stroke-width="5"/>
        <path fill="#ffdc00" stroke="#17191c" stroke-width="4" d="M289 45q-18-17-18-26a18 18 0 1 1 36 0q0 9-18 26Z"/>
        <circle cx="289" cy="19" r="6" fill="#17191c"/>
      </svg>
    </div>
    <p>${s.located?'강남역 주변에서 출발':'출발지 미지정'} · 예시 경로</p>
    <h3>${item.name}</h3>
    <p>${choice(s,'fuel')} ${amount?won(amount)+'/L':'가격 정보 없음'}${s.located?' · 직선거리 '+(item.meters/1000).toFixed(1)+'km':''}</p>
    <small>${key.startsWith('DEMO-')?'가상 주유소입니다. ':''}웹에서는 실제 경로를 조회하거나 외부 지도를 열지 않아요.</small>
    <button class="action" data-do="closePanel">목록으로 돌아가기</button>
    ${amount?`<a class="jump" href="#calculator?station=${key}&fuel=${fuelCodes[s.fuel]}&litres=${s.litres}">다른 주유소와 비교 ${icon('arrow',17)}</a>`:''}</section>`)
}
function toolContent(){
  return `<div class="choose"><select aria-label="화면과 상태 선택" id="selector">${scenarios()}</select></div>
    <div class="toolRow">${themeSwitch()}<button class="switch" data-do="large" aria-label="글자 크기 전환" aria-pressed="${large}">가 ${large?'200':'100'}%</button>
    <button class="switch widthBtn" data-do="width" aria-label="화면 크기 전환" aria-pressed="${narrow}">${narrow?'360':'390'}dp</button></div>
    <p class="note">${note(state)}</p>
    <div class="tips"><div>${icon('route',19)}주유소를 눌러 길찾기 미리보기</div><div>${icon('save',19)}북마크를 눌러 관심 저장과 해제</div><div>${icon('sort',19)}거리순과 가격순 전환</div></div>
    <small>위치와 가격 확인 시각은 예시예요. 공유 주소에는 검색 조건과 관심 목록이 포함돼요.</small>
    <label class="remember"><input type="checkbox" id="remember" ${remember?'checked':''}>이 기기에 설정과 관심 목록 기억하기</label>
    <div class="toolActions"><button data-do="share">${icon('open',17)}링크 복사</button>
    <button data-do="reset">${icon('refresh',16)}처음부터</button></div>
    <p role="status" class="copied"></p>
    ${goLabel('주유 계산실','calculator')}`
}
function lab(){
  return `<div class="lab">
    <div class="mobileBar"><a href="${returnTo}" aria-label="체험 닫기">${icon('back',20)}</a><span>웹 체험</span>
      <button data-do="tools" aria-expanded="false" aria-controls="webTools">${icon('settings',17)} 체험 도구</button></div>
    <aside id="webTools" class="tools"><h1>직접 써보기</h1>${toolContent()}</aside>
    <div class="labstage"><div class="frame live ${narrow?'narrow':''}">${screen(state,dark,large)}</div></div>
    <div class="rail">${groups.map(([g,items])=>`<details ${items[active]?'open':''}><summary>${g}${icon('down',16)}</summary>
    ${Object.entries(items).map(([k,v])=>`<button data-do="state:${k}">${v}</button>`).join('')}</details>`).join('')}</div>
    </div>`
}
async function copyAddress(){
  const out=document.querySelector('.copied')
  try{
    await navigator.clipboard.writeText(location.href)
    out.textContent='체험 링크를 복사했어요.'
  }catch{
    out.innerHTML='<input readonly aria-label="직접 복사할 체험 주소">'
    out.firstChild.value=location.href
    out.firstChild.select()
  }
}
panel.addEventListener('click',e=>{
  if(e.target===panel&&!(e.offsetX>=0&&e.offsetX<=panel.clientWidth&&e.offsetY>=0&&e.offsetY<=panel.clientHeight))panel.close()
})
document.addEventListener('change',e=>{
  if(e.target.id!=='remember')return
  const ok=writeLocal(prefKey,e.target.checked?preferences(state).toString():null)
  if(ok)remember=e.target.checked
  else {
    e.target.checked=remember
    document.querySelector('.copied').textContent='브라우저의 저장 공간을 사용할 수 없어요.'
  }
})
