# Barra superior e ícone no estilo Fire TV

## Intenção
A barra de cima deve parecer nativa do Fire TV, e o ícone deve ocupar o cartão da tela
inicial em vez de ficar pequeno no meio dele.
Prévia aprovada (Barra A, ícone 1): https://claude.ai/artifact/2ntpN6XoaK8M9FjqVzbSwY

## O que muda (só na interface de TV)
1. **Cores:** a barra e as abas ficam sempre escuras, mesmo com o tema claro. *(minha decisão)*
2. **Botões:** redondos e separados, sem os grupos com divisórias. O campo de endereço vira uma pílula.
3. **Foco:** o botão em foco fica branco e abre mostrando o nome (ex.: "Vídeos").
4. **Abas:** cartões com a miniatura da página e o título embaixo. O cartão em foco cresce e
   ganha borda branca. Sem miniatura, o cartão mostra o ícone do site. O "+" é um cartão no fim.
5. **Altura:** a barra passa de cerca de um quarto para pouco mais de 40% da tela enquanto está
   aberta. A página desce junto, como hoje.
6. **Ícone:** play no globo, quadrado e sem margem, em todos os tamanhos (inclusive o adaptativo).
   O banner largo usa o mesmo desenho.

## O que não muda
- Ordem dos botões, o editor da barra, atalhos, navegação pelo controle e todo o resto do comportamento.
- Interface de celular, menus, painéis e telas que abrem a partir da barra.
- Nome do app. O ícone e o banner ficam sem texto até um nome ser escolhido.

## Jeitos considerados
- **A, abas em cartões (escolhido):** o mais parecido com o Fire TV; ocupa mais altura.
- **B, abas compactas:** sobra mais página; parece menos nativo.

## Como saber que deu certo
- Testes passam (`testFossGeckoExcludedDebugUnitTest` e `:app:common:testDebugUnitTest`).
- No Fire TV Stick: dá para alcançar todos os botões e abas só com o controle, o título das abas
  aparece e o ícone na tela inicial é o novo.

## Risco conhecido
O Fire OS pode mostrar o ícone quadrado com faixas cinza nas laterais em apps instalados fora da
loja, com qualquer desenho. Só o teste na TV confirma.

## Fica a cargo da implementação
Medidas exatas, animações e como as miniaturas são carregadas.
