# Atalhos de sites na tela inicial do Fire TV

## Objetivo
Um ícone por site no Fire TV; abrir o ícone abre o TV Bro direto naquele site.
Criado no PC com um comando: informa o site, o IP do Fire TV e, se quiser, uma imagem.

## Uso
    .\tools\atalho\criar-atalho.ps1 -Site globoplay.globo.com -Ip 192.168.15.18 [-Imagem logo.png] [-Nome "Globoplay"]

## Como funciona
- O script monta um mini app (uma tela invisível) que abre o TV Bro no endereço, reaproveitando a aba
  que já estiver nele, e se fecha. Assina, instala por ADB e informa o resultado.
- Cada site vira um app próprio; rodar de novo para o mesmo site atualiza o atalho.
- Nome: o do domínio, ou `-Nome`. Ícone: `-Imagem`; sem ela, o ícone do próprio site; se não houver,
  um quadrado com a primeira letra.
- Abre o TV Bro do fork (`com.phlox.tvwebbrowser.foss.dev`). Se ele não estiver instalado, o atalho avisa.
- Usa só o que já está no PC (JDK e ferramentas do Android), sem instalar nada.

## Alternativas
1. Script com as ferramentas do Android direto (escolhida): rápido, um arquivo de código e o script.
2. Módulo modelo compilado pelo Gradle: mais lento e mexe no projeto do navegador.
3. Criar o atalho na própria TV: descartada por você em favor do PC.

## Fora do escopo
Criar ou remover atalhos pela TV; alterar o app do navegador. Remover é desinstalar o app no Fire TV.

## Risco
Ainda não está confirmado que o Fire TV mostra apps instalados assim na lista de apps (o app de teste
não apareceu quando olhei). O primeiro passo é instalar um atalho e você conferir; se não aparecer,
paramos e reavaliamos.
