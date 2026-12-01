const A=require('node:assert/strict'),C=require('../app/src/main/assets/core'),D=require('../app/src/main/assets/dialog'),R=require('../app/src/main/assets/receivables'),IA=require('../app/src/main/assets/accounting');R.install();IA.install();let s=C.fresh('guide');for(let p of [{op:'account',name:'CAIXA GERAL',type:'cash',opening:100000},{op:'account',name:'SICREDI CASARÃO',type:'bank',opening:100000},{op:'account',name:'BANCO DO BRASIL',type:'bank',opening:100000},{op:'recv_owner',module:'fiado',name:'EMPRESA JBS',opening:100000}])s=C.apply(s,p).state;
let rows=[
['Recebi 100 reais de uma venda à vista em dinheiro',{op:'entry',kind:'Entrada',amount:10000,account:1}],
['Recebido 100 reais de venda à vista no Caixa Geral',{op:'entry',kind:'Entrada',amount:10000,account:1}],
['Recebimento de 100 reais de venda à vista no caixa',{op:'entry',kind:'Entrada',amount:10000,account:1}],
['Recebi 100 reais de venda à vista por Pix no Sicredi Casarão',{op:'entry',kind:'Entrada',amount:10000,account:2}],
['Paguei 100 reais de gasolina no caixa',{op:'entry',kind:'Saída',amount:10000,category:'GASOLINA'}],
['Efetuei o pagamento de cem reais de gasolina em dinheiro',{op:'entry',kind:'Saída',amount:10000,category:'GASOLINA'}],
['Paguei 100 reais de material de limpeza no caixa',{op:'entry',kind:'Saída',category:'MATERIAL DE LIMPEZA'}],
['Paguei 50 reais de energia no boleto pelo Banco do Brasil',{op:'entry',kind:'Saída',account:3,category:'ENERGIA ELÉTRICA'}],
['Transferi 100 reais da conta caixa pro banco Sicredi Casarão',{op:'transfer',from:1,to:2}],
['Transferi 100 reais do Banco do Brasil para o caixa',{op:'transfer',from:3,to:1}],
['Transferi 100 reais do Banco do Brasil para Sicredi Casarão',{op:'transfer',from:3,to:2}],
['Depositei 100 reais do caixa no Banco do Brasil',{op:'transfer',from:1,to:3}],
['Empresa JBS comprou 239,50 pedido 450',{op:'recv_event',type:'sale',owner:1,amount:23950}],
['Recebi 100 reais de um fiado da empresa JBS em dinheiro',{op:'recv_event',type:'settle',owner:1,account:1,amount:10000}],
['Recebi 200,50 por pix no sicredi casarão para abater no fiado da empresa JBS',{op:'recv_event',type:'settle',owner:1,account:2,amount:20050}]];
for(let [t,w] of rows){let r=D.start(s,t);A.ok(r.ops,t);for(let [k,v] of Object.entries(w))A.equal(r.ops[0][k],v,t);}
for(let [t,k] of [['Cria conta Caixa e Banco','accounts'],['Cria conta Bradesco','accounts'],['Conta Certa, quero fazer um lançamento','acct_intro'],['Cria no fiado a Empresa ABC','recv_create'],['Recebi 1000 reais de empréstimo por Pix no Sicredi Casarão hoje','acct_fact'],['Descontei um cheque hoje','acct_fact']])A.equal(D.start(s,t).flow.kind,k,t);
for(let [t,k] of [['Extrato geral de fiado','fiado'],['Quero o extrato da empresa JBS','fiado'],['Gera DRE geral deste mês','dre'],['Gera PDF do livro caixa','livro'],['Gera PDF do diário contábil','diario'],['Gera PDF do plano de contas','plano']])A.equal(D.start(s,t).report.format,k,t);
A.equal(D.start(s,'Zera a base de dados').ops[0].op,'reset_movements');A.equal(s.entries.length,0);console.log('V016: 28 exemplos de comandos do guia verificados sem gravar: OK');
