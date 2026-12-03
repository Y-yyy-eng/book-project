import { writeFile } from 'node:fs/promises'
const delay = ms => new Promise(r => setTimeout(r, ms))
const targets = await (await fetch('http://127.0.0.1:9334/json/list')).json()
const target = targets?.find(t => t.type === 'page')
if (!target) throw new Error('No Edge page target')
const ws = new WebSocket(target.webSocketDebuggerUrl)
await new Promise((resolve, reject) => { ws.addEventListener('open', resolve, { once: true }); ws.addEventListener('error', reject, { once: true }) })
let seq = 0
const pending = new Map()
ws.addEventListener('message', event => {
  const msg = JSON.parse(event.data)
  if (!msg.id) return
  const p = pending.get(msg.id)
  if (!p) return
  pending.delete(msg.id)
  msg.error ? p.reject(new Error(msg.error.message)) : p.resolve(msg.result)
})
function cmd(method, params = {}) {
  const id = ++seq
  return new Promise((resolve, reject) => { pending.set(id, { resolve, reject }); ws.send(JSON.stringify({ id, method, params })) })
}
const evalJs = (expression, awaitPromise = true) => cmd('Runtime.evaluate', { expression, awaitPromise, returnByValue: true })
const shot = async name => {
  const data = await cmd('Page.captureScreenshot', { format: 'png', fromSurface: true, captureBeyondViewport: false })
  await writeFile(`D:/project/demo/${name}.png`, Buffer.from(data.data, 'base64'))
  console.log(`captured ${name}`)
}
const scrollTo = name => evalJs(`(() => { const s=document.querySelector('.mst-scroll'); const e=document.querySelector('${name}'); if (!s || !e) return false; s.scrollTop=e.offsetTop; return true })()`)
await cmd('Page.enable')
await cmd('Runtime.enable')
await cmd('Emulation.setDeviceMetricsOverride', { width: 1600, height: 1170, deviceScaleFactor: 1, mobile: false })
await cmd('Page.navigate', { url: 'http://127.0.0.1:5173/' })
await delay(2800)
const diag = await evalJs(`(() => ({
  inner: [innerWidth, innerHeight],
  scroll: [document.documentElement.scrollWidth, document.documentElement.scrollHeight],
  overflowX: document.documentElement.scrollWidth > innerWidth,
  frame: (() => { const r = document.querySelector('.mst-frame')?.getBoundingClientRect(); return r && {left:+r.left.toFixed(1),top:+r.top.toFixed(1),width:+r.width.toFixed(1),height:+r.height.toFixed(1)} })(),
  header: (() => { const r = document.querySelector('header.site-head')?.getBoundingClientRect(); return r && {left:+r.left.toFixed(1),top:+r.top.toFixed(1),width:+r.width.toFixed(1),height:+r.height.toFixed(1)} })(),
  hero: (() => { const e = document.querySelector('.mst-hero-title'); if (!e) return null; const r = e.getBoundingClientRect(); return {left:+r.left.toFixed(1),top:+r.top.toFixed(1),right:+r.right.toFixed(1),bottom:+r.bottom.toFixed(1),font:getComputedStyle(e).fontSize}; })(),
  trackHeight: document.querySelector('.mst-track')?.scrollHeight,
  cinemaAnimation: getComputedStyle(document.querySelector('.mst-cinema-media img')).animationTimeline
}))()`)
console.log('DIAG', JSON.stringify(diag.result.value))
await shot('.home-1600-hero')
for (const [name, selector] of [
  ['cinema-mid', '.mst-cinema'],
  ['city', '.mst-city'],
  ['bazaar', '.mst-bazaar'],
  ['shelf', '.mst-shelf'],
  ['journal', '.mst-journal'],
  ['newsletter', '.mst-newsletter']
]) {
  if (name === 'cinema-mid') {
    await evalJs(`(() => { const s=document.querySelector('.mst-scroll'); const e=document.querySelector('.mst-cinema'); s.scrollTop=e.offsetTop + e.offsetHeight * 0.55; })()`)
  } else {
    await scrollTo(selector)
  }
  await delay(900)
  await shot(`.home-1600-${name}`)
}
await cmd('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 1, mobile: true })
await cmd('Page.navigate', { url: 'http://127.0.0.1:5173/' })
await delay(2400)
const mobileDiag = await evalJs(`(() => ({
  inner: [innerWidth, innerHeight],
  scroll: [document.documentElement.scrollWidth, document.documentElement.scrollHeight],
  overflowX: document.documentElement.scrollWidth > innerWidth,
  title: (() => { const e=document.querySelector('.mst-hero-title'); const r=e.getBoundingClientRect(); return {left:+r.left.toFixed(1),top:+r.top.toFixed(1),right:+r.right.toFixed(1),bottom:+r.bottom.toFixed(1),font:getComputedStyle(e).fontSize}; })(),
  frame: (() => { const r=document.querySelector('.mst-frame').getBoundingClientRect(); return {left:+r.left.toFixed(1),top:+r.top.toFixed(1),width:+r.width.toFixed(1),height:+r.height.toFixed(1)}; })()
}))()`)
console.log('MOBILE_DIAG', JSON.stringify(mobileDiag.result.value))
await shot('.home-390-hero')
for (const [name, selector] of [['cinema', '.mst-cinema'], ['bazaar', '.mst-bazaar'], ['shelf', '.mst-shelf']]) {
  await scrollTo(selector)
  await delay(800)
  await shot(`.home-390-${name}`)
}
ws.close()
