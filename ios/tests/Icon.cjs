const fs=require('fs'),path=require('path');
const {chromium}=require('playwright');
(async()=>{
 const b=await chromium.launch({channel:'chrome',headless:true,args:['--disable-background-networking']});
 try{
 const folder=path.resolve(__dirname,'../Assets.xcassets/AppIcon.appiconset');
 fs.mkdirSync(folder,{recursive:true});
 const info={version:1,author:'xcode'},images=[];
 const page=await b.newPage({viewport:{width:1024,height:1024}});
 const svg=fs.readFileSync(path.join(__dirname,'../web/drop.svg'),'utf8');
 await page.setContent('<body style="margin:0;background:linear-gradient(148deg,#e9fcff,#89c4ff 52%,#8172ed);display:grid;place-items:center;height:100vh"><div style="width:102%;height:102%;filter:drop-shadow(0 5vw 7vw #3248ba59)">'+svg+'</div></body>');
 for(const [size,scale,idiom] of [[20,2],[20,3],[29,2],[29,3],[40,2],[40,3],[60,2],[60,3],[1024,1,'ios-marketing']]){
  const side=size*scale,filename='Icon-'+side+'.png';
  await page.setViewportSize({width:side,height:side});
  await page.screenshot({path:path.join(folder,filename)});
  images.push({size:size+'x'+size,idiom:idiom||'iphone',filename,scale:scale+'x'});
 }
 fs.writeFileSync(path.join(folder,'Contents.json'),JSON.stringify({images,info},null,2));
 fs.writeFileSync(path.join(folder,'../Contents.json'),JSON.stringify({info}));
 }finally{await b.close();}
})().catch(e=>{console.error(e);process.exitCode=1;});
