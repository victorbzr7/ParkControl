const http=require('node:http');
const fs=require('node:fs');
const path=require('node:path');
const {plate,openStay,assignSpot,closeStay}=require('./core');
const PORT=Number(process.env.PORT)||3000;
const DATA_FILE=path.join(__dirname,'..','data','parking.json');
const PUBLIC=path.join(__dirname,'..','public');
function load(){try{return JSON.parse(fs.readFileSync(DATA_FILE,'utf8'));}catch(e){if(e.code==='ENOENT')return {settings:{capacity:100,firstHour:10,extraHour:5},stays:[]};throw e;}}
let db=load();
function save(){fs.mkdirSync(path.dirname(DATA_FILE),{recursive:true});const tmp=DATA_FILE+'.tmp';fs.writeFileSync(tmp,JSON.stringify(db,null,2));fs.renameSync(tmp,DATA_FILE);}
function json(res,status,body){res.writeHead(status,{'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store'});res.end(JSON.stringify(body));}
async function body(req){let raw='';for await(const chunk of req){raw+=chunk;if(raw.length>10000)throw Object.assign(new Error('Requisição muito grande.'),{status:413});}try{return JSON.parse(raw||'{}');}catch{throw Object.assign(new Error('JSON inválido.'),{status:400});}}
const server=http.createServer(async(req,res)=>{
  try{
    const url=new URL(req.url,'http://localhost');
    if(url.pathname.startsWith('/api/')){
      if(req.method==='GET' && url.pathname==='/api/stays')return json(res,200,db.stays.slice().reverse());
      if(req.method==='GET' && url.pathname==='/api/stats'){
        const active=db.stays.filter(s=>!s.exitedAt);
        return json(res,200,{capacity:db.settings.capacity,occupied:active.length,available:Math.max(0,db.settings.capacity-active.length),total:db.stays.length,settings:db.settings});
      }
      if(req.method==='GET' && url.pathname==='/api/locate'){
        const p=plate(url.searchParams.get('plate'));
        // Demo-only: real deployments must require ticket/authentication to avoid exposing locations.
        const s=db.stays.find(x=>x.plate===p && !x.exitedAt);
        return json(res,s?200:404,s?{plate:s.plate,spot:s.spot,enteredAt:s.enteredAt}: {error:'Veículo não encontrado.'});
      }
      if(req.method==='POST' && url.pathname==='/api/stays'){
        if(db.stays.filter(s=>!s.exitedAt).length>=db.settings.capacity)return json(res,409,{error:'Estacionamento lotado.'});
        const stay=openStay(db,await body(req));save();return json(res,201,stay);
      }
      const spotMatch=url.pathname.match(/^\/api\/stays\/([\w-]+)\/spot$/);
      if(req.method==='PATCH' && spotMatch){const data=await body(req);const stay=assignSpot(db,spotMatch[1],data.spot);save();return json(res,200,stay);}
      const exitMatch=url.pathname.match(/^\/api\/stays\/([\w-]+)\/exit$/);
      if(req.method==='POST' && exitMatch){const stay=closeStay(db,exitMatch[1]);save();return json(res,200,stay);}
      return json(res,404,{error:'Rota não encontrada.'});
    }
    if(req.method!=='GET')return json(res,405,{error:'Método não permitido.'});
    const route=url.pathname==='/'?'/index.html':url.pathname;
    if(!['/index.html','/app.js','/style.css'].includes(route))return json(res,404,{error:'Arquivo não encontrado.'});
    const file=path.join(PUBLIC,route);const content=fs.readFileSync(file);
    res.writeHead(200,{'Content-Type':route.endsWith('.html')?'text/html; charset=utf-8':route.endsWith('.css')?'text/css; charset=utf-8':'text/javascript; charset=utf-8','X-Content-Type-Options':'nosniff'});res.end(content);
  }catch(e){json(res,e.status||500,{error:e.status?e.message:'Erro interno.'});if(!e.status)console.error(e);}
});
if(require.main===module)server.listen(PORT,'127.0.0.1',()=>console.log('ParkControl: http://localhost:'+PORT));
module.exports={server};
