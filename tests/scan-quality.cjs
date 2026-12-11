// Run from repository root: node tests/scan-quality.cjs
// Synthetic fixtures only; not a real-camera benchmark or release certification.
const fs=require("node:fs");
function runScanChecks(html){
 const extract=(name,next)=>{const a=html.indexOf("function "+name+"("),b=html.indexOf("function "+next+"(",a+1);if(a<0||b<0)throw Error("Missing "+name);return html.slice(a,b)};
 const f=(name,next)=>new Function(extract(name,next)+";return "+name)();
 const detector=f("documentEdges","documentEnhance"),evidence=f("edgeEvidence","robustEdges"),edges=f("edgeCandidates","independentFlattenCheck"),mesh=f("meshEstimate","meshShift"),shift=f("meshShift","adaptivePaper"),check=f("independentFlattenCheck","toneDetail"),tone=f("toneDetail","safeBorder"),border=f("safeBorder","normalizePaper"),paper=f("normalizePaper","safeWarpColumn"),warp=f("safeWarpColumn","flattenMetric");
 const result=[];function test(name,pass,details={}){result.push({name,pass:Boolean(pass),...details})}
 new Function(html.slice(html.indexOf("<script>")+8,html.lastIndexOf("</script>")));test("JavaScript syntax",true);
 for(const [name,bg,fg] of [["normal",[35,35,35],[235,235,235]],["low contrast",[180,180,180],[202,202,202]],["color background",[140,200,170],[200,170,140]],["dark paper",[220,220,220],[65,65,65]]]){
 const w=200,h=160,d=new Uint8ClampedArray(w*h*4),q=[[32,17],[174,26],[164,142],[20,132]],inside=(x,y)=>q.every((a,i)=>{const b=q[(i+1)%4];return(b[0]-a[0])*(y-a[1])-(b[1]-a[1])*(x-a[0])>=0});for(let y=0;y<h;y++)for(let x=0;x<w;x++){const i=(y*w+x)*4,v=inside(x,y)?fg:bg;for(let c=0;c<3;c++)d[i+c]=v[c];d[i+3]=255}const e=edges(d,w,h,detector,evidence),err=e?e.quad.reduce((v,p,i)=>v+Math.hypot(p[0]*(w-1)-q[i][0],p[1]*(h-1)-q[i][1]),0)/4:999;test("Edge: "+name,err<6,{meanCornerErrorPx:err})}
 test("Uniform image: no false document",!edges(new Uint8ClampedArray(200*160*4).fill(190),200,160,detector,evidence));
 const W=240,H=320,lines=[30,49,71,96,114,137,151,179,205,222,248,266,289];
 for(const curved of [true,false]){const d=new Uint8ClampedArray(W*H*4).fill(255);for(let y=0;y<H;y++)for(let x=0;x<W;x++){const delta=curved?12*((x-W/2)/(W/2))**2*(.65+.35*y/H):0;if(lines.some(v=>Math.abs(y-v-delta)<=1)){const i=(y*W+x)*4;d[i]=d[i+1]=d[i+2]=25}}
 const m=mesh(d,W,H),q=m?check(d,W,H,m,shift):null,apply=!!(m&&m.support>=.65&&q&&q.gain>=.045&&q.after>.40&&q.leftGain>=-.025&&q.rightGain>=-.025);test(curved?"Curved text: alignment improves":"Flat text: unnecessary dewarp rejected",apply===curved,{metric:q})}
 const map=warp(320,y=>.18*Math.sin(Math.PI*y)-.07*Math.sin(4*Math.PI*y));test("Remap remains monotonic",map[0]===0&&map[319]===319&&map.every((v,i)=>i===0||v>map[i-1]));
 const b=new Uint8ClampedArray(160*200*4).fill(250);for(let y=0;y<2;y++)for(let x=0;x<160;x++){const i=(y*160+x)*4;b[i]=b[i+1]=b[i+2]=30}for(let x=20;x<140;x++){const i=(4*160+x)*4;b[i]=b[i+1]=b[i+2]=25}const t=border(b,160,200,4);test("Trim border but keep disconnected ink",t.top===2&&t.bottom===0&&t.left===0&&t.right===0,{trim:t});
 const w=180,h=120,p=new Uint8ClampedArray(w*h*4);for(let y=0;y<h;y++)for(let x=0;x<w;x++){const i=(y*w+x)*4,k=.52+.48*x/(w-1),m=x>75&&x<95&&y>45&&y<75;p[i]=Math.round((m?45:242)*k);p[i+1]=Math.round((m?65:242)*k);p[i+2]=Math.round((m?180:242)*k);p[i+3]=255}const at=x=>p[(30*w+x)*4],before=Math.abs(at(12)-at(165));paper(p,w,h,100);const after=Math.abs(at(12)-at(165)),mark=Array.from(p.slice((60*w+85)*4,(60*w+85)*4+3));test("Illumination normalization preserves blue mark",after<before*.35&&mark[2]-mark[0]>60,{before,after,mark});
 const a=new Uint8ClampedArray([236,222,209,255,45,65,180,255,10,10,10,255,255,255,255,255]),original=Array.from(a);tone(a,2,2,"color",100,0,0);test("Original color tone identity",original.every((v,i)=>a[i]===v));
 const extra=[{name:"narrow receipt",q:[[95,12],[142,18],[139,215],[90,207]],fg:235,bg:50},{name:"small receipt",q:[[86,45],[132,48],[128,180],[83,175]],fg:232,bg:48},{name:"diagonal page",q:[[112,12],[208,100],[120,213],[25,128]],fg:235,bg:80},{name:"low contrast plus clutter",q:[[28,22],[210,34],[198,202],[18,190]],fg:195,bg:173,noise:8,clutter:true},{name:"shadow gradient",q:[[28,22],[210,34],[198,202],[18,190]],fg:220,bg:90,shadow:true,noise:6},{name:"small square distractor",q:[[85,75],[140,75],[140,130],[85,130]],fg:235,bg:50,reject:true}];
 for(const c of extra){const w=240,h=230,d=new Uint8ClampedArray(w*h*4),inside=(x,y)=>c.q.every((a,i)=>{const b=c.q[(i+1)%4];return(b[0]-a[0])*(y-a[1])-(b[1]-a[1])*(x-a[0])>=0});for(let y=0;y<h;y++)for(let x=0;x<w;x++){const i=(y*w+x)*4,p=inside(x,y),noise=((x*131+y*73+x*y*3)%19-9)*(c.noise||0)/9;let v=(p?c.fg:c.bg)+noise-(c.shadow?80*x/w:0);if(!p&&c.clutter&&(x%15<2||y%19<2))v-=18;for(let j=0;j<3;j++)d[i+j]=v;d[i+3]=255}const e=edges(d,w,h,detector,evidence),err=e?e.quad.reduce((v,p,i)=>v+Math.hypot(p[0]*(w-1)-c.q[i][0],p[1]*(h-1)-c.q[i][1]),0)/4:999;test("Edge: "+c.name,c.reject?!e:err<6,{meanCornerErrorPx:e?err:null})}
 return result;
}
const result=runScanChecks(fs.readFileSync("index.html","utf8"));
console.log(JSON.stringify(result,null,2));
if(result.some(x=>!x.pass))process.exitCode=1;
