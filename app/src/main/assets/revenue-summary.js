'use strict';
// Read-only dashboard projection. All values are integer cents; no ledger mutations.
const RevenueSummary=(()=>{
const active=e=>!e.deleted;
const sum=(xs,f=x=>x.amount)=>xs.reduce((n,x)=>n+f(x),0);
function calculate(s,from='0001-01-01',to='9999-12-31'){
 const inPeriod=d=>d>=from&&d<=to;
 const entries=(s.entries||[]).filter(e=>active(e)&&!e.transfer_id&&!e.principal&&inPeriod(e.day));
 const direct=sum(entries.filter(e=>e.kind==='Entrada'&&!e.recv_id));
 const events=(s.receivables||[]).filter(e=>active(e)&&e.day<=to).sort((a,b)=>a.day.localeCompare(b.day)||a.id-b.id);
 const sales=events.filter(e=>e.type==='sale'&&inPeriod(e.day));
 const paid=new Map();
 // Apply fiado payments first to opening debt, then oldest outstanding sales (FIFO).
 for(const client of s.clients||[]){
   const queue=[{id:null,remaining:Math.max(0,client.opening||0)}];let head=0;
   for(const e of events.filter(e=>e.module==='fiado'&&e.owner===client.id)){
     if(e.type==='sale'){queue.push({id:e.id,remaining:e.amount});continue;}
     if(e.type!=='settle')continue;
     let rest=e.amount;
     while(rest>0&&head<queue.length){const q=queue[head],part=Math.min(rest,q.remaining);q.remaining-=part;rest-=part;if(q.id!==null)paid.set(q.id,(paid.get(q.id)||0)+part);if(!q.remaining)head++;}
   }
 }
 // Card settlements already carry explicit allocations to original gross sales.
 for(const e of events.filter(e=>e.module==='cards'&&e.type==='settle'))for(const a of e.allocations||[])paid.set(a.id,(paid.get(a.id)||0)+a.amount);
 const creditSales=sum(sales), settled=sum(sales,e=>Math.max(0,Math.min(e.amount,paid.get(e.id)||0)));
 const received=direct+settled, pending=creditSales-settled,total=direct+creditSales;
 const cashIn=sum(entries.filter(e=>e.kind==='Entrada')),expense=sum(entries.filter(e=>e.kind==='Saída'));
 return {total,received,pending,direct,creditSales,settled,cashIn,expense};
}
function month(s,key){const [y,m]=key.split('-').map(Number);const end=new Date(Date.UTC(y,m,0)).getUTCDate();return calculate(s,key+'-01',key+'-'+String(end).padStart(2,'0'));}
return {calculate,month};})();
if(typeof module!=='undefined')module.exports=RevenueSummary;
