"use strict";

// Search the entire canvas. The matcher receives pixels, never window coordinates.
function locateTile(frame, tile) {
  const {width: w, height: h, data: pixels} = tile;
  const {width, height, data} = frame;
  const probes = [];
  for (let y = 0; y < h; y += 3) {
    for (let x = 0; x < w; x += 3) {
      const k = 4 * (y * w + x);
      if (pixels[k] < 110) probes.push([k, 4 * (y * width + x)]);
    }
  }
  if (!probes.length) return null;
  let match = null;
  for (let y = 0; y <= height-h; y++) {
    next: for (let x = 0; x <= width-w; x++) {
      const base = (y * width + x) * 4;
      for (let p = 0; p < probes.length; p++) {
        const probe = probes[p];
        if (Math.abs(pixels[probe[0]] - data[base + probe[1]]) > 8) continue next;
      }
      for (let row = 0; row < h; row++) {
        const offset = base + row * width * 4;
        for (let i = 0; i < w * 4; i++) {
          if (Math.abs(data[offset+i] - pixels[row*w*4+i]) > 8) continue next;
        }
      }
      if (match) return null;
      match = {x:x + (w-1)/2, y:y + (h-1)/2};
    }
  }
  return match;
}

function startDemo() {
  const el = id => document.getElementById(id);
  const canvas = el('scene');
  const g = canvas.getContext('2d', {willReadFrequently:true});
  const ring = el('ring'), go = el('advance');
  let x, y, phase, saved, drag;
  function rect(left, top, width, height, radius, fill) {
    g.fillStyle = fill;
    g.beginPath();
    g.roundRect(left, top, width, height, radius);
    g.fill();
  }
  function text(label, left, top, size, weight=500, color='#1b293b') {
    g.font = weight + ' ' + size + 'px "Segoe UI", system-ui, sans-serif';
    g.fillStyle = color;
    g.fillText(label, left, top);
  }
  function draw() {
    g.clearRect(0,0,960,600);
    g.save();
    g.translate(x,y);
    g.shadowColor = '#11193555';
    g.shadowBlur = 36;
    g.shadowOffsetY = 16;
    rect(0,0,488,330,24,'#fffefa');
    g.shadowColor='transparent';
    ['#ff855c','#ffc664','#58c39a'].forEach((c,i)=>rect(26+i*20,22,12,12,6,c));
    text('FIELD NOTES',35,92,17,650,'#677286');
    text('Sunrise hike',33,146,43,670);
    g.beginPath();
    for (let k=0;k<10;k++) {
      const angle=k*Math.PI/5-Math.PI/2;
      const radius=k%2 ? 9 : 20;
      g.lineTo(430 + Math.cos(angle)*radius, 69 + Math.sin(angle)*radius);
    }
    g.closePath();g.lineWidth=3.8;g.lineJoin='round';g.strokeStyle='#17253b';g.stroke();
    ['Pack the camera','Download the trail map','Fill the water bottles'].forEach((label,i)=>{
      const top=181+i*46;
      rect(37,top,24,24,6,'#adb6bf');
      rect(39,top+2,20,20,4,'#fffefa');
      text(label,78,top+20,23,500);
    });
    g.restore();
  }
  function mark(p) {
    ring.hidden=!p;
    if (!p) return;
    ring.style.left=(100*p.x/960)+'%';
    ring.style.top=(100*p.y/600)+'%';
  }
  function show(next, label, status, button) {
    phase=next;
    canvas.classList.toggle('ready',phase===1 || phase===2);
    el('step').textContent=label;
    el('status').textContent=status;
    go.textContent=button;
    go.disabled=false;
  }
  function reset(){
    saved=null;drag=null;x=262;y=129;
    draw();mark({x:x+430,y:y+69});
    show(0,'Step 1 of 3','Save the highlighted star.','Remember star');
  }
  function moved(){
    draw();mark(null);
    show(2,'Step 3 of 3','Search the scene for the saved pixels.','Find star');
  }
  go.addEventListener('click',()=>{
    if (phase===0){
      saved=g.getImageData(x+402,y+47,57,45);
      mark(null);
      show(1,'Step 2 of 3','Drag the note or press Move window.','Move window');
    } else if (phase===1){
      x=55;y=229;moved();
    } else if (phase===2){
      const result=locateTile(g.getImageData(0,0,960,600),saved);
      mark(result);
      if (result) show(3,'Star found','Matched the star at '+result.x+', '+result.y+'.','Try again');
      else show(3,'No unique match','Reset and try another position.','Try again');
    } else reset();
  });
  function point(event){
    const r=canvas.getBoundingClientRect();
    return [Math.round((event.clientX-r.left)*960/r.width),Math.round((event.clientY-r.top)*600/r.height)];
  }
  canvas.addEventListener('pointerdown',event=>{
    if ((phase!==1 && phase!==2) || drag || event.button!==0) return;
    const [mx,my]=point(event);
    if (mx<x || mx>x+488 || my<y || my>y+330) return;
    canvas.setPointerCapture(event.pointerId);
    drag={dx:mx-x,dy:my-y,id:event.pointerId};
  });
  canvas.addEventListener('pointermove',event=>{
    if (!drag || drag.id!==event.pointerId) return;
    const [mx,my]=point(event);
    const nx=Math.max(10,Math.min(462,mx-drag.dx));
    const ny=Math.max(10,Math.min(260,my-drag.dy));
    if (nx===x && ny===y) return;
    x=nx;y=ny;
    if (phase===1) moved(); else draw();
  });
  canvas.addEventListener('lostpointercapture',()=>{drag=null;});
  el('reset').addEventListener('click',reset);
  el('share').addEventListener('click',async()=>{
    const link=document.querySelector('link[rel=canonical]').href;
    try {
      await navigator.clipboard.writeText(link);
      el('share').textContent='Link copied';
      setTimeout(()=>{el('share').textContent='Copy link';},2400);
    } catch {
      window.prompt('Copy the Nimflick demo link',link);
    }
  });
  reset();
}

if (typeof document!=='undefined') startDemo();
if (typeof module!=='undefined') module.exports={locateTile};
