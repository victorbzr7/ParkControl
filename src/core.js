const crypto = require('node:crypto');
const PLATE = /^[A-Z]{3}[0-9][A-Z0-9][0-9]{2}$/;
function plate(value) { return String(value ?? '').toUpperCase().replace(/[^A-Z0-9]/g, ''); }
function validPlate(value) { return PLATE.test(plate(value)); }
function openStay(db, input, now = new Date()) {
  const p = plate(input.plate);
  if (!validPlate(p)) throw Object.assign(new Error('Placa inválida. Use AAA1234 ou AAA1A23.'), {status:400});
  if (db.stays.some(s => s.plate === p && !s.exitedAt)) throw Object.assign(new Error('Veículo já possui entrada em aberto.'), {status:409});
  const ticket = crypto.randomBytes(9).toString('hex').toUpperCase();
  const stay = {id:crypto.randomUUID(), ticket, plate:p, model:String(input.model||'').slice(0,80), enteredAt:now.toISOString(), exitedAt:null, spot:null, amount:null};
  db.stays.push(stay); return stay;
}
function assignSpot(db, id, spot) {
  const s = db.stays.find(x=>x.id===id && !x.exitedAt);
  if (!s) throw Object.assign(new Error('Estadia ativa não encontrada.'), {status:404});
  const clean=String(spot??'').trim().toUpperCase();
  if (!/^[A-Z0-9-]{1,12}$/.test(clean)) throw Object.assign(new Error('Vaga inválida.'), {status:400});
  if (db.stays.some(x=>x.id!==id && !x.exitedAt && x.spot===clean)) throw Object.assign(new Error('Vaga já ocupada.'), {status:409});
  s.spot=clean; return s;
}
function charge(enteredAt, exitedAt, firstHour=10, extraHour=5) {
  const ms=Date.parse(exitedAt)-Date.parse(enteredAt);
  if (!Number.isFinite(ms)||ms<0) throw new Error('Intervalo inválido');
  const startedHours = Math.max(1,Math.ceil(ms/3600000));
  return firstHour+Math.max(0,startedHours-1)*extraHour;
}
function closeStay(db, id, now=new Date()) {
  const s = db.stays.find(x=>x.id===id && !x.exitedAt);
  if(!s) throw Object.assign(new Error('Estadia ativa não encontrada.'), {status:404});
  s.exitedAt=now.toISOString(); s.amount=charge(s.enteredAt,s.exitedAt,db.settings.firstHour,db.settings.extraHour); return s;
}
module.exports={plate,validPlate,openStay,assignSpot,charge,closeStay};
