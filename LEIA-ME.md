# Conta Certa IA Finanças V019

Mantém o dashboard V004 e a base SQLite, com o mesmo identificador Android. Cadastro, edição e exclusão de contas; diálogo local por regras, com perguntas e confirmação; relatórios PDF locais por período, conta e tipo, acessíveis pela aba PDFs. Um lançamento por vez. A impressão depende de um leitor de PDF e do serviço de impressão instalado no celular. A voz usa o reconhecedor do Android; o reconhecimento offline depende do aparelho. Não conecta a bancos.

## Compilar
Envie o ZIP fechado V019 ou seus arquivos extraídos ao repositório (sem duplicar o projeto). Substitua `.github/workflows/main.yml` pelo workflow incluído. Execute uma vez em Actions. A assinatura usa os mesmos secrets da versão anterior se configurados. APK de teste: a chave pode mudar entre compilações. **Não desinstale a versão anterior com dados reais** caso o Android rejeite a atualização. A exportação ZIP não é restauração: essa função ainda não foi implementada.

O cadastro de conta pode indicar tipo e banco preferencial Pix. Se houver vários bancos sem preferencial, o assessor pergunta. A exclusão é bloqueada quando existe histórico de lançamentos (inclusive excluídos) ou saldo anterior diferente de zero. O exportador mantém identificadores; o importador ERP V051 ainda não foi desenvolvido. O ERP não deve interpretar ausência de conta no snapshot como autorização de exclusão. Os PDFs já emitidos são documentos estáticos e não mudam quando lançamentos são corrigidos.

Testes: node tests/core.test.js, node tests/dialog.test.js e node tests/payments.test.js e node tests/reports.test.js. O APK e os recursos nativos de voz, PDF e impressão precisam ser testados em Android real. Não há SDK Android neste ambiente.

## Recursos preservados da V006
Forma de pagamento gravada: dinheiro, Pix, cartão débito/crédito, boleto, cheque, transferência (TED/DOC), depósito, débito automático ou outro. Pergunta direção, valor, forma, conta e descrição quando faltam. Diga liquidado ou pendente para crédito/cheque. Transfere entre contas próprias por par vinculado; não conta como receita/despesa consolidada. Toque no microfone a cada resposta. Não é IA generativa e não tem conciliação bancária. Registro de valores realizados, uma operação por vez. No PDF, transferências separadas e forma de pagamento junto da descrição. A coluna pode truncar descrições longas.

## Recursos preservados da V007
- Balancete sintético/analítico por categoria e conta, DRE gerencial de caixa, demonstrativo patrimonial financeiro e relatório de cancelados/excluídos. Selecione conta e intervalo na aba PDFs ou peça por voz.
- Classificação por regras e categoria editável por lançamento. Dados antigos recebem categoria inferida quando consultados, sem alterar seus registros.
- Edição completa no extrato, cancelamento reversível e exclusão lógica com histórico. Transferências têm duas partes vinculadas.
- Exemplo: “Faça um balancete de receitas e despesas do Caixa em dezembro de 2026”.
- DRE é gerencial pelo regime de caixa, não contábil. Demonstrativo patrimonial mostra apenas as disponibilidades financeiras. Saldos anteriores cadastrados não têm data de referência: para apuração histórica correta, devem representar o saldo antes do primeiro lançamento.
- Relatórios anteriores são preservados. A restauração de ZIP e o importador ERP ainda não existem.

## Novidades V008
- Aba Lançamentos (antigo Extrato), busca por valor exato, descrição, categoria, forma de pagamento, #número, conta, mês, intervalo de datas, tipo e situação. Atalhos Somente hoje e Filtrar por data; ordenação por data ou valor. Confirmação na própria aba e seis atalhos de modelos na aba PDFs. Toque na conta no dashboard ou Ver lançamentos em Contas. Busca por voz abre resultados sem gravar. Edite, cancele, exclua ou restaure conforme situação; confirmação continua obrigatória. Transferências vinculadas permitem alterar data e valor, não as contas.
- Execute também node tests/search.test.js.

## Novidades V010
- Transferências por origem e destino, sem duplicar receitas ou despesas.
- Fiado: clientes com saldo anterior, vendas, recebimentos parciais ou integrais, conta mãe totalizadora, extratos por cliente e relatório geral. Recebimentos baixam o saldo do cliente e registram a entrada financeira vinculada.
- Cartões: cadastro de operadoras, vendas brutas por data, conciliação manual do lote bruto com o líquido recebido, conta de destino e comissão confirmada. As baixas e taxas são vinculadas. Não há importação de extrato bancário nem agenda automática de parcelas.
- DRE de caixa preservada. Resultado gerencial por competência simplificada e direitos a receber no demonstrativo patrimonial. Não substitui demonstrações contábeis completas.
- Em Exportar, botão Limpar base de lançamentos. Por voz: “zera a base de dados”. Exige confirmação. Exclui definitivamente os movimentos (inclusive transferências, fiado, cartões e histórico), preserva contas, clientes, operadoras, respectivos saldos anteriores e sequência de identificadores. PDFs existentes e ZIPs já exportados não são apagados. Exporte antes se desejar guardar um registro; a restauração ainda não foi implementada. Se desejar iniciar com saldo zero, ajuste os saldos anteriores dos cadastros separadamente.
- Movimentos financeiros ligados a fiado e cartão devem ser corrigidos pelo cancelamento do movimento de origem e novo lançamento, para evitar inconsistência.
- Testes: os seis arquivos tests/*.test.js passaram localmente. A interface foi testada em Chromium com ponte Android simulada. Compilação Android, reconhecimento de voz real, geração nativa de PDFs e impressão ainda dependem do GitHub e do aparelho.

## V010 — Carteiras de fiado
- Nomes dos clientes em caixa alta nos novos cadastros, edição, extratos e exportação. Cadastros antigos são exibidos em maiúsculas sem trocar IDs.
- Devedor em vermelho, quitado neutro. A conta mãe soma as carteiras e não compõe disponibilidades.
- Débito e crédito gerenciais derivados dos eventos vinculados; recebimento baixa o cliente e aumenta apenas a conta de destino. Não há duplicação na DRE por competência simplificada.
- Extratos com saldo após cada movimento e identificação de débito/crédito. Exclusão de cadastro só sem histórico e sem saldo anterior.
- Adiantamentos/crédito por pagamento excedente continuam bloqueados: ainda não há módulo de passivo de clientes.
- Mesma base e identificador Android. Não desinstale a versão anterior.

## V013 — assessor financeiro local e histórico padrão
- Diga “Conta Certa, quero fazer um lançamento” e descreva um fato. O diálogo solicita os campos ausentes, data, conta, forma, cliente, pedido e categoria; “sem pedido” e “sem cliente” são aceitos. Uma operação por vez.
- Categorias confirmadas são memorizadas para a mesma descrição; regras de sinônimos conhecidas reutilizam categorias. Não é um modelo generativo nem aprende qualquer expressão nova automaticamente.
- Empréstimos recebidos e amortizados são tratados como principal, fora da DRE; informe o contrato, o valor do principal e os juros separadamente. Não é controle completo de contratos, vencimentos ou passivos históricos.
- Desconto de cheque com coobrigação: informe nominal, líquido, identificação e conta; diferença registrada como juros. Sem coobrigação não é suportado: depende de baixa do direito identificado.
- PDF Livro Caixa, Diário Financeiro gerencial e Plano de Contas gerencial; não são livros oficiais de escrituração contábil. Fiado mantém extrato próprio.
- Testes: todos os oito arquivos tests/*.test.js passaram no Node local; sintaxe JS e YAML verificada. APK, voz e impressão nativa não testados.

## V013 — correção de compilação da V011
Mantém o código de negócio da V011, com número de versão atualizado. O workflow desabilita o cache de Gradle Actions, usa --refresh-dependencies e tenta três endpoints oficiais do Maven Central (espelho Google Cloud, Apache e repo1). Se todas as tentativas falharem, disponibiliza compilacao.log. Não foi compilado no Android nesta sessão.

## V013 — interpretação de valores e extratos de fiado
- Base V012, mesmo dashboard, ícone, configuração Android/Gradle e identificador do aplicativo.
- Interpreta `EMPRESA JBS COMPROU 239,50` e `EMPRESA JBS COMPROU DUZENTOS E TRINTA E NOVE REAIS E CINQUENTA CENTAVOS`, sem exigir a palavra reais nos valores numéricos. Para texto sem separador decimal, 23950 significa 23.950 reais; confirme o valor exibido ou cancele e corrija. Não se presume uma vírgula ausente.
- Valores de pedido e datas não são confundidos com quantias; nomes cadastrados com números são descontados na leitura. Se houver mais de um valor numérico sem indicação clara, solicita esclarecimento.
- A preparação da venda fiada exibe data, histórico, débito, crédito e valor; grava somente após confirmação. Reconhece transferências com nomes abreviados quando não ambíguos e não escolhe automaticamente um Pix padrão diante de bancos com nomes semelhantes.
- `Extrato de fiado geral`: todos os clientes com movimentações, saldos anteriores, compras, pagamentos e saldo final; resumo consolidado. `Quero o extrato da empresa JBS`: extrato individual desde o início até hoje, salvo período explícito.
- Testes locais: nove arquivos `tests/*.test.js` aprovados. Compilação Android e microfone físico não executados neste ambiente. Interpretação local baseada em regras, não modelo generativo. Mantenha a assinatura do APK para atualização sem perda da base.


## V014 — interpretação prioritária e perguntas mínimas
- Recebimento, pagamento, venda fiada, baixa e transferência com histórico padrão e prévia D/C.
- Data de hoje quando não informada; cliente/documento opcionais; categoria sugerida automaticamente.
- Conta explícita, dinheiro em espécie, Pix e origem/destino reconhecidos. Se faltar informação essencial, pergunta.
- Recebimento de cliente cadastrado sem finalidade: pergunta se é venda à vista ou baixa do fiado.
- Motor local por regras, não IA generativa. Testes em texto, sem garantia de reconhecimento de toda fala ou compilação nativa.


## V016
Extrato individual para cliente: somente datas, histórico comercial, débitos (vermelho), créditos (verde), saldo anterior e saldo atual; não inclui contrapartidas, bancos ou diário interno. Botão separado PDF interno mantém o relatório anterior. Extrato geral não alterado. PDFs antigos continuam como emitidos; gere novos antes de compartilhar. Nenhum dado, cálculo ou dashboard alterado além do número da versão.

## V016
Extratos comerciais incluem o nome completo do cliente em cada histórico. Históricos e detalhes longos dos PDFs quebram em várias linhas; valores aparecem uma única vez. Datas exibidas em DD/MM/AAAA, período sem data inicial real mostra Desde o início. PDFs antigos não são alterados.

## V017 — conta mãe de fiado e diálogo de lançamento
- Conta mãe virtual CLIENTES A RECEBER — CONTROLE DE FIADO disponível em Contas e Fiado. Soma as carteiras; não duplica disponibilidades nem é criada como banco. Comando de criação explica que já existe.
- Recebimentos de fiado reduzem a carteira do cliente e o total da mãe, e aumentam o Caixa/Banco escolhido. A prévia mostra D/C, histórico, forma, data brasileira e saldos antes/depois. Uma confirmação grava a operação vinculada. Cancelar/restaurar reverte ambos os lados.
- Transferência da conta mãe para banco exige cliente identificado; não aceita movimentar a mãe sem carteira. Entrada no fiado nasce de venda a prazo, não de transferência do banco.
- “Preciso fazer um lançamento” abre diálogo. Reutiliza as regras financeiras existentes; histórico padronizado inclusive no registro manual de fiado. Sem modelo generativo: interpretações não são universais.
- Extratos comerciais e internos anteriores preservados. Exportação inclui a conta mãe virtual separada das contas bancárias.
- Mesma identidade visual e applicationId; assinatura anterior necessária para atualizar mantendo dados. Não desinstale a versão antiga se houver dados reais. Testes JavaScript e Java puro de formatação executados; compilação Android, microfone e impressão no dispositivo não executados nesta sessão.

## V019 — CONTAS A RECEBER nas listas financeiras
- Conta mãe automática exibida em Início > Minhas contas e na aba Contas, inclusive sem clientes. O saldo vem exclusivamente das carteiras, não de cadastro manual. Não compõe saldo de dinheiro disponível.
- Não modifica nem apaga contas manuais existentes; revise contas antigas chamadas A Receber antes de excluir. Novos cadastros com nomes reservados são bloqueados.
- Baixas, cancelamentos, restaurações e limpeza refletem na conta mãe e na conta bancária vinculada. PDF geral e extratos existentes permanecem.
- Mesma assinatura necessária para atualizar o APK sem desinstalar.
- Verificação V019: 14 arquivos de testes JavaScript e teste Java de formatação aprovados. Interface testada em Chromium com ponte Android simulada: conta automática visível sem clientes, com clientes zerados, venda R$ 3.486,00, baixa R$ 100,00 por comando de texto, quitação integral e acesso à aba Fiado. Compilação Android e teste em aparelho ainda não realizados nesta sessão.

## V019 — extrato comercial e escrituração gerencial
- PDF geral e individual de fiado: compras em débito vermelho, pagamentos em crédito verde, datas brasileiras e saldos. PDF geral interno disponível separadamente.
- Lançamentos: painel de partidas dobradas derivadas dos registros, inclusive fiado, cartão e transferências. Livro Diário e Livro Razão gerenciais em PDFs. Sem escrituração oficial ou abertura patrimonial completa.
- Balancete por competência simplificada: receitas à vista e a prazo, sem duplicar recebimentos; demais despesas pelo caixa, comissões de cartão vinculadas à data da venda. Dashboard mantém regime de caixa, com aviso explicativo.
- Testes locais: 15 arquivos JS e teste Java de formatação. Compilação Android e impressão nativa não executadas neste ambiente.

## V020 — Receita total, baixada e pendente

Preserva a V019 e acrescenta uma projeção de leitura (`revenue-summary.js`) ao dashboard. Receita total = receitas diretas + vendas fiadas + vendas em cartão; receita baixada = receitas diretas + baixas brutas atribuídas a essas vendas; pendente = diferença. A seleção mensal considera as baixas até o fim do mês escolhido. Recebimentos de saldos anteriores ou de vendas de meses anteriores aparecem nos recebimentos financeiros do mês, sem gerar nova receita. Fiado sem vinculação explícita a pedido é apropriado primeiro ao saldo anterior e depois às vendas mais antigas (FIFO); cartões usam alocações existentes. O saldo atual continua sendo o saldo efetivo de Caixa e bancos, com o mesmo cálculo anterior. Despesas continuam sendo pagas (incluindo comissões de cartão); não representa competência contábil completa. O gráfico e o quadro acumulado usam as receitas totais, conservando a aparência. Nenhuma alteração nos dados persistidos, nos módulos de transferência, fiado, cartões, voz e relatórios. Os testes JS e Java de formatação e a interface em navegador com ponte Android simulada passaram; compilação APK e testes nativos pendentes.
