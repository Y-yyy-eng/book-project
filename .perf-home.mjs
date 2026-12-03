const delay = ms => new Promise(r => setTimeout(r, ms))
const targets = await (await fetch('http://127.0.0.1:9334/json/list')).json()
const target = targets.find(t => t.type === 'page')
const ws = new WebSocket(target.webSocketDebuggerUrl)
await new Promise((resolve, reject) => { ws.addEventListener('open', resolve, {once:true}); ws.addEventListener('error', reject, {once:true}) })
let seq=0; const pending=new Map()
ws.addEventListener('message', e=>{ const m=JSON.parse(e.data); if(!m.id)return; const p=pending.get(m.id); if(!p)return; pending.delete(m.id); m.error?p.reject(new Error(m.error.message)):p.resolve(m.result) })
const cmd=(method,params={})=>new Promise((resolve,reject)=>{const id=++seq; pending.set(id,{resolve,reject}); ws.send(JSON.stringify({id,method,params}))})
const evalJs=(expression)=>cmd('Runtime.evaluate',{expression,awaitPromise:true,returnByValue:true})
await cmd('Page.enable'); await cmd('Runtime.enable')
await cmd('Emulation.setDeviceMetricsOverride',{width:1600,height:1170,deviceScaleFactor:1,mobile:false})
await cmd('Page.navigate',{url:'http://127.0.0.1:5173/'})
await delay(2800)
const r = await evalJs(`new Promise(resolve => {
  const scroller = document.querySelector('.mst-scroll');
  scroller.style.scrollBehavior = 'auto';
  let frames=0, maxGap=0, slowFrames=0, longTasks=0, last=performance.now(), start=last;
  const po=new PerformanceObserver(list=>{ longTasks += list.getEntries().length });
  try { po.observe({type:'longtask', buffered:true}) } catch {}
  const max = scroller.scrollHeight - scroller.clientHeight;
  const duration = 4800;
  function tick(now){
    frames++;
    const gap=now-last; if(gap>maxGap) maxGap=gap; if(gap>20) slowFrames++; last=now;
    if(now-start<duration){ const p=(now-start)/duration; scroller.scrollTop=max*p; requestAnimationFrame(tick); }
    else { po.disconnect(); resolve({frames,maxGap:+maxGap.toFixed(2),avg:+(duration/frames).toFixed(2),slowFrames,longTasks,max,scrollTop:scroller.scrollTop}); }
  }
  requestAnimationFrame(tick);
})`)
console.log(JSON.stringify(r.result.value))
ws.close()
