# Barra e ícone no estilo Fire TV — Plano de implementação

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Barra de TV sempre escura, com botões redondos que mostram o nome em foco, abas em cartões com miniatura, e o novo ícone "play no globo".

**Architecture:** Só recursos e views da interface de TV. O tema escuro reaproveita `ThemeOverlay.TVBro.Video`; o nome no foco é uma subclasse de `ImageButton`; os cartões usam uma cópia reduzida da miniatura que o app já salva.

**Tech Stack:** Kotlin, Views XML, Robolectric, Python + Pillow (gerar os ícones).

**Spec:** `docs/superpowers/specs/2026-12-28-barra-e-icone-fire-tv-design.md`
Prévia aprovada: https://claude.ai/artifact/2ntpN6XoaK8M9FjqVzbSwY (Barra A, ícone 1)

## Global Constraints

- Só a interface de TV muda; celular, menus, painéis e telas ficam iguais.
- Ordem dos botões, editor da barra, atalhos e navegação não mudam. Todo botão continua focável (apagado quando não age).
- Layouts e drawables usam atributos `?attr/tbColorDs…`, nunca hex.
- Ícone: fundo `#0F171E`, globo `#1A98FF`, play branco. Sem texto no ícone e no banner. Nome do app não muda.
- Sem dependências novas. minSdk 24 (o Fire TV é API 25).
- Arquivos do repositório usam CRLF.
- Trabalhar no branch `feat/fire-tv-ui`; um commit por tarefa; não fazer push.
- Testes: `export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"` e
  `./gradlew :app:testFossGeckoExcludedDebugUnitTest :app:common:testDebugUnitTest` → `BUILD SUCCESSFUL`.

## Review Focus

1. Abrir a barra com o tema escurecido: nada pode quebrar por `context` não ser a Activity (Tarefa 1).
2. Muitas abas num aparelho com 900 MB: os cartões não podem guardar miniaturas em tamanho de tela (Tarefa 3).
3. Aba sem miniatura, ou arquivo apagado/corrompido: mostra o ícone do site, sem erro (Tarefas 3 e 4).
4. Aba fechada ou view reciclada enquanto a miniatura carrega: a imagem não pode cair no cartão errado (Tarefa 4).
5. Nome longo no foco ("3 vídeos na página", alemão) ou muitos botões: o campo de endereço encolhe, mas os botões continuam alcançáveis (Tarefa 2).

---

### Task 1: Barra sempre escura

**Files:**
- Modify: `app/src/main/res/layout/activity_main.xml` (`rlActionBar`, `llTabOptionsHint`), `view_bar_layout_editor.xml` (o `ActionBar` da prévia)
- Modify: `activity/main/view/ActionBar.kt` (~linhas 67 e 244), `view/tabs/TabsView.kt` (~linha 40)
- Test: Create `app/src/test/java/com/phlox/tvwebbrowser/activity/main/view/DarkBarThemeTest.kt`

**Interfaces:**
- Produces: views da barra com contexto `ContextThemeWrapper`; a Activity se obtém com `View.activity` (`common/.../utils/Extensions.kt`).

- [ ] **Step 1: Teste que falha** — montar como `VideoThemeTest` (tema claro), inflar `ActionBar` e `TabsView` com `ContextThemeWrapper(activity, R.style.ThemeOverlay_TVBro_Video)`:
  `barAndTabsInflateOverAThemedContext` (não lança) e `theBarIsDarkInTheLightTheme` (inflar `R.layout.activity_main`; `findViewById<View>(R.id.vActionBar).context.themeColor(R.attr.tbColorDsBgChrome)` == `0xFF272727`).
- [ ] **Step 2: Rodar** `--tests "*DarkBarThemeTest"` → FAIL (`ClassCastException`).
- [ ] **Step 3: Implementar** — `android:theme="@style/ThemeOverlay.TVBro.Video"` nas três views; trocar `context as AppCompatActivity` e o `context` passado a `ActiveModelsRepository.get` pela Activity desembrulhada. Procurar outros usos de `context` como Activity em `view/` que a barra crie. Atualizar o comentário do overlay em `themes.xml`.
- [ ] **Step 4: Rodar** → PASS. **Step 5: Commit** `TV bar always uses the dark tokens`.

### Task 2: Botões redondos, endereço em pílula, nome no foco

**Files:**
- Create: `activity/main/view/LabeledImageButton.kt`, `res/color/ds_bar_icon.xml`, `res/drawable/ds_bar_button_bg.xml`, `ds_bar_address_bg.xml`, `ds_bar_gap.xml`
- Modify: `view_actionbar.xml`, `view_bar_button.xml`, `values/styles.xml`, `attrs.xml`, `colors.xml`, `themes.xml`, `dimens.xml`, `ActionBar.kt` (remover `separator()`); Delete `view_bar_separator.xml`
- Test: Create `.../view/LabeledImageButtonTest.kt`; ajustar `ActionBarLayoutTest.kt`

**Interfaces:**
- Produces: `class LabeledImageButton : AppCompatImageButton` — o rótulo é o `contentDescription`; só aparece com foco ou hover. Estilo `Widget.TVBro.ImageButton.Ds.Bar`. Tokens `tbColorDsBarFocus` (branco) e `tbColorDsOnBarFocus` (`#1B1B1B`).

- [ ] **Step 1: Testes que falham**
  `aButtonIsRoundWithoutFocus` (largura medida == altura); `theFocusedButtonWidensForItsName` (focado: largura > altura); `theNameFollowsTheDescription` (descrição mais longa com foco → mais largo); `aVeryLongNameIsCapped` (descrição de 200 caracteres → largura ≤ `ds_bar_label_max` 220dp + altura); `theFocusedIconIsDark` (`imageTintList` no estado `state_focused` == `0xFF1B1B1B`).
- [ ] **Step 2: Rodar** `--tests "*LabeledImageButtonTest"` → FAIL.
- [ ] **Step 3: Implementar** — a view calcula a largura em `onMeasure`, mantém o ícone no círculo da esquerda (padding direito = espaço do texto) e desenha o texto em `onDraw` com reticências; pede novo layout ao mudar foco, hover ou descrição. Usar em `ibMenu`, `ibMore` e `view_bar_button` (largura `wrap_content`). Fundo pílula (raio 100dp): foco/hover `tbColorDsBarFocus`, ativado `tbColorDsControlSelected`, normal `tbColorDsControl`. Grupos sem contorno, espaçados por `ds_bar_gap` (8dp, `showDividers="middle"`). Endereço: pílula, foco com borda `tbColorDsBarFocus`. `ibSite`/microfone usam o mesmo foco branco, sem rótulo (continuam `ImageButton`).
- [ ] **Step 4: Rodar** toda a suíte de `view/` → PASS. **Step 5: Commit** `Round bar buttons that show their name when focused`.

### Task 3: Miniatura pequena para os cartões

**Files:**
- Modify: `browser/TabFilesStore.kt` (~127), `browser/BrowserController.kt` (~368)
- Test: `browser/BrowserControllerTabsTest.kt`

**Interfaces:**
- Produces: `TabFilesStore.loadThumbnail(name: String, maxWidth: Int): Bitmap?`;
  `suspend fun BrowserController.loadCardThumbnail(tab: BrowserTab, maxWidth: Int): Bitmap?` — sempre uma cópia com largura ≤ `maxWidth`; **não** grava em `tab.thumbnail`.

- [ ] **Step 1: Testes que falham**
  `aCardThumbnailIsASmallCopy` (miniatura 960×540 em memória, `maxWidth=300` → largura ≤ 300, objeto diferente);
  `aCardThumbnailFromFileIsNotKeptInTheTab` (`tab.thumbnail` continua `null`);
  `noCardThumbnailWithoutAFile` (sem hash, e com hash de arquivo apagado → `null`);
  `aCorruptThumbnailFileGivesNull`.
- [ ] **Step 2: Rodar** `--tests "*BrowserControllerTabsTest"` → FAIL.
- [ ] **Step 3: Implementar** — em memória: `createScaledBitmap`; do arquivo: `inSampleSize` em `Dispatchers.IO` e depois ajustar à largura.
- [ ] **Step 4: Rodar** → PASS. **Step 5: Commit** `Load small thumbnails for tab cards`.

### Task 4: Abas em cartões

**Files:**
- Modify: `view_horizontal_webtab_item.xml`, `view_tabs.xml`, `view/tabs/TabsAdapter.kt`, `view/tabs/TabsView.kt`, `TvShell.kt` (`showMenuOverlay`), `dimens.xml`, `activity_main.xml`
- Create: `res/drawable/ds_tab_card_bg.xml`, `res/animator/ds_tab_card_focus.xml`; substituir `ds_tab_bg.xml` e `ds_new_tab_button_bg.xml`
- Test: Create `.../view/TabCardsTest.kt`

**Interfaces:**
- Consumes: `loadCardThumbnail` (Tarefa 3).
- Produces: no item, `ivThumbnail`, `ivFavicon`, `tvTitle`. Medidas: cartão 148×84dp, `ds_size_tab_height` 108dp, espaço 16dp, "+" 84×84dp, foco em escala 1.1.

- [ ] **Step 1: Testes que falham**
  `aTabWithAThumbnailShowsIt` (favicon escondido); `aTabWithoutOneShowsTheSiteIcon`;
  `aRecycledCardDropsTheOldThumbnail` (ligar aba com miniatura e depois aba sem → `ivThumbnail.drawable == null`);
  `theTitleIsShown`.
- [ ] **Step 2: Rodar** `--tests "*TabCardsTest"` → FAIL.
- [ ] **Step 3: Implementar** — limpar a imagem no `bind` antes de carregar e conferir `vb.root.tag === tabState` depois; escala via `stateListAnimator`, com `clipChildren/clipToPadding=false` até `rlActionBar`; foco = borda branca, aba atual = borda `tbColorDsSelected`. Em `showMenuOverlay`, depois de capturar a miniatura da aba atual, chamar `vb.vTabs.onTabUpdated(currentTab)`. Manter os listeners de OK, Baixo, Menu e toque longo como estão.
- [ ] **Step 4: Rodar** → PASS. **Step 5: Commit** `Tabs as cards with thumbnails`.

### Task 5: Novo ícone e banner

**Files:**
- Modify: `mipmap-*/ic_launcher.webp` (48, 72, 96, 144, 192), `mipmap-*/banner.webp` em `main` **e** `geckoIncluded` (320×180, 480×270, 640×360, 960×540, 1280×720), `drawable/ic_launcher_foreground.xml`, `values/ic_launcher_background.xml`, `mipmap-anydpi-v26/ic_launcher.xml`
- Create: `drawable/ic_launcher_monochrome.xml`

Geometria (quadro 100×100, fundo `#0F171E`): círculo c(50,50) r33, traço 5 `#1A98FF`; elipse rx 14.85 ry 33; linha horizontal de x17 a x83; disco r18 `#0F171E` por cima; triângulo (43,37) (65,50) (43,63) branco.

- [ ] **Step 1:** Script Pillow no scratchpad (desenhar em 2048 px e reduzir). O ícone webp é quadrado, sem margem nem transparência; o banner centraliza o desenho na altura toda.
- [ ] **Step 2:** Adaptativo: o desenho dentro da zona segura de 66dp de 108dp; monocromático sem o disco, só globo (interrompido no meio) e play.
- [ ] **Step 3:** Conferir tamanhos com Pillow (cada arquivo com as medidas acima, alfa mínimo 255) e olhar uma folha de contato.
- [ ] **Step 4:** `./gradlew :app:assembleFossGeckoExcludedDebug` → `BUILD SUCCESSFUL`. **Step 5: Commit** `New launcher icon and banner`.

### Task 6: Teste na TV e documentação

**Files:**
- Modify: `AGENTS.md` (seções "Look" e "Shells": barra escura, `LabeledImageButton`, cartões)

- [ ] **Step 1:** Suíte completa → `BUILD SUCCESSFUL`.
- [ ] **Step 2:** `adb install -r` do APK `fossGeckoExcluded` debug em `192.168.15.18:5555` (pacote `com.phlox.tvwebbrowser.foss.dev`; não tocar no original).
- [ ] **Step 3:** Com capturas de tela: alcançar todos os botões e abas pelo D-pad; nome no foco; miniaturas e títulos; menu da aba (Baixo); dica "Opções da aba"; editor da barra em Ajustes; ícone na tela inicial (registrar se o Fire OS deixar faixas cinza).
- [ ] **Step 4: Commit** `Document the new TV bar`.
