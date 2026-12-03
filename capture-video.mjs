import { writeFile } from 'node:fs/promises'
const delay = ms => new Promise(r => setTimeout(r, ms))
let targets
for (let i = 0; i < 40; i++) {
  try {
    targets = await (await fetch('http://127.0.0.1:9333/json/list')).json()
    if (targets.some(t => t.type === 'page')) break
  } catch {}
  await delay(250)
}
const target = targets?.find(t => t.type === 'page')
if (!target) throw new Error('No Edge page target')
const ws = new WebSocket(target.webSocketDebuggerUrl)
await new Promise((resolve, reject) => { ws.addEventListener('open', resolve, { once: true }); ws.addEventListener('error', reject, { once: true }) })
let seq = 0; const pending = new Map()
ws.addEventListener('message', event => { const msg = JSON.parse(event.data); if (!msg.id) return; const p = pending.get(msg.id); if (!p) return; pending.delete(msg.id); msg.error ? p.reject(new Error(msg.error.message)) : p.resolve(msg.result) })
function cmd(method, params = {}) { const id = ++seq; return new Promise((resolve, reject) => { pending.set(id, { resolve, reject }); ws.send(JSON.stringify({ id, method, params })) }) }
const evalJs = (expression, awaitPromise = true) => cmd('Runtime.evaluate', { expression, awaitPromise, returnByValue: true })
await cmd('Page.enable'); await cmd('Runtime.enable')
await cmd('Emulation.setDeviceMetricsOverride', { width: 1600, height: 1170, deviceScaleFactor: 1, mobile: false })
await cmd('Page.navigate', { url: 'file:///D:/project/demo/ref-video.html' })
await delay(2500)
const meta = await evalJs(`new Promise(res => { const v = document.getElementById('v'); const done = () => res(JSON.stringify({duration:v.duration,w:v.videoWidth,h:v.videoHeight,ready:v.readyState})); if (v.readyState >= 1) done(); else v.addEventListener('loadedmetadata', done, {once:true}); })`)
console.log(meta.result.value)
const { duration } = JSON.parse(meta.result.value)
const times = []
for (let t = 0; t < duration; t += Math.max(1.2, duration / 16)) times.push(Math.min(duration - 0.05, t))
for (let i = 0; i < times.length; i++) {
  await evalJs(`new Promise(res => { const v = document.getElementById('v'); v.currentTime = ${times[i]}; const done = () => res(v.currentTime); v.addEventListener('seeked', done, {once:true}); setTimeout(done, 1500); })`)
  await delay(300)
  const data = await cmd('Page.captureScreenshot', { format: 'png', fromSurface: true, captureBeyondViewport: false })
  await writeFile(`D:/project/demo/.ref-frame-${String(i).padStart(2,'0')}.png`, Buffer.from(data.data, 'base64'))
  console.log(i, times[i].toFixed(2))
}
await cmd('Browser.close'); ws.close()
