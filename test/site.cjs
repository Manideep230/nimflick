// Run with node test/site.cjs. Only built-in Node modules are used.
const assert = require('node:assert/strict');
const fs = require('node:fs');
const {locateTile} = require('../docs/demo.js');
const html=fs.readFileSync('docs/index.html','utf8');
const canonical=html.match(/rel="canonical" href="([^"]+)"/)[1];
const base=new URL('./',canonical).href;
assert.equal(canonical,base+'index.html');
const schema=JSON.parse(html.match(/application\/ld\+json">([\s\S]+?)<\/script>/)[1]);
assert.equal(schema.url, canonical);
assert.equal(schema.name, 'Nimflick');
assert.equal(schema['@type'],'SoftwareApplication');
const xml=fs.readFileSync('docs/sitemap.xml','utf8');
assert.ok(xml.includes('<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">'));
assert.deepEqual([...xml.matchAll(/<loc>([^<]+)<\/loc>/g)].map(m=>m[1]),[canonical]);
assert.equal(fs.readFileSync('docs/sitemap.txt','utf8').trim(),canonical);
for(const key of ['og:image','og:url','og:title','og:description','twitter:card','description'])
    assert.ok(html.includes('"'+key+'" content="'),key);
assert.ok(html.includes('property="og:url" content="'+canonical+'"'));
for(const [,field,value] of html.matchAll(/(href|src|content)="([^"]+)"/g)) {
    if(field==='href' && value.startsWith('#'))assert.ok(html.includes('id="'+value.slice(1)+'"'),value);
    const local=value.startsWith(base) ? value.slice(base.length) : value;
    if(/^[./\w-]+\.(?:png|gif|js|css)$/.test(local))
        assert.ok(fs.existsSync('docs/'+local),local);
}
for(const path of ['sunset.png','icon.png','social.png','preview.png']){
    const data=fs.readFileSync('docs/'+path);
    assert.equal(data.toString('ascii',1,4),'PNG');
    if(path==='social.png')assert.deepEqual([data.readUInt32BE(16),data.readUInt32BE(20)],[1280,640]);
}
const frame=(width,height)=>({width,height,data:new Uint8ClampedArray(width*height*4).fill(255)});
const screen=frame(100,80),tile=frame(13,13);
for (let i=0;i<13;i++)tile.data[4*(13*i+i)]=20;
function place(x,y){
    for (let i=0;i<tile.height;i++)screen.data.set(tile.data.subarray(i*52,(i+1)*52),4*((y+i)*screen.width+x));
}
assert.equal(locateTile(screen,tile),null);
place(87,67);
assert.deepEqual(locateTile(screen,tile),{x:93,y:73});
place(0,0);
assert.equal(locateTile(screen,tile),null);
assert.equal(locateTile(screen,frame(5,5)),null);
console.log('PASS  Site metadata, links, artwork, edge match, missing and duplicate targets.');
