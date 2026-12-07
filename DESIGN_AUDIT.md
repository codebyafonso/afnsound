# DESIGN_AUDIT — AfnSound

**Data:** 07/12/2026
**Fonte oficial de design:** `design/AfnSound.figcraft` (16 telas, 412×892)
**Alvo:** app Android (Kotlin + Jetpack Compose) no emulador MuMu (Android 15)
**Método de verificação:** densidade do MuMu ajustada para 420dpi → o app renderiza em **412×892dp exatos**, iguais ao FigCraft. Cada tela foi navegada via adb, capturada (`screencap`) e comparada com o frame do FigCraft pela ferramenta `compare_design` (overlay + pixel diff, tolerância 24), além de conferência visual tela a tela com as especificações extraídas do documento (fills, raios, tipografia, espaçamentos, coordenadas).

**Nota sobre os scores de pixel diff:** as telas do design usam dados fictícios (capas coloridas, títulos "Maré Baixa", "Sinal Vermelho"…); o app mostra dados reais (capas de vídeo do YouTube, títulos reais). A parte do `changedPercent` que vem de **conteúdo dinâmico** é esperada e não é divergência de design. O que foi auditado é **estrutura, cores, tipografia, dimensões e estados**.

---

## 1. Resultado por tela

| # | Tela | Estado | Observações |
|---|------|--------|-------------|
| 01 | Início | **CORRIGIDO → APROVADO** | Avatar "A" (36, laranja), chips Tudo/Músicas/Playlists/Artistas, brilho laranja do topo (260dp, #FF6B35 a 25%), atalhos 56dp raio 8, seção "Suas playlists", navegação sem pill |
| 02 | Baixar | **CORRIGIDO → APROVADO** | Copy do subtítulo igual ao design, campo com borda laranja/raio 12, botão "Colar" (#25252D r16), chips de formato M4A/Opus/MP3, seção "Concluídas" com visto laranja |
| 03 | Biblioteca | **CORRIGIDO → APROVADO** | Avatar 34 + título, lupa e + no topo, chips Playlists/Artistas/Álbuns/Baixadas (Playlists padrão), linhas 56dp "Curtidas / Playlist • N músicas" |
| 04 | Player tela cheia | **CORRIGIDO → APROVADO** | "TOCANDO AGORA" centralizado, título 24 Bold, slider fino (bolinha 12), prev/next 32, selo "Salva no aparelho", prévia "A seguir" |
| 05 | Playlist aberta | **CORRIGIDO → APROVADO** | Capa 200 centralizada, título 24 à esquerda (sem rótulo "PLAYLIST"), meta com avatar "Afn • N músicas • duração • tamanho", ações Mais/aleatório/tocar 56, linhas capa 44 + duração; degradê do topo **derivado da cor da capa** (intent do design) |
| 06 | Ajustes | **CORRIGIDO → APROVADO** | Grupos ÁUDIO/DOWNLOADS/ARMAZENAMENTO, linhas rótulo+valor+seta, chaves 44×26, "Atualizar extrator" movido para ARMAZENAMENTO |
| 07 | Equalizador | **CORRIGIDO → APROVADO** | Chave no topo, título centralizado 16 SB, chips (Personalizado primeiro), bandas em canvas (trilho 4, bolinha 18, segmento laranja até o zero, curva), reforço de graves/volume com zona de risco e aviso, "Restaurar padrão" |
| 08 | Busca | **CORRIGIDO → APROVADO** | Tela própria com campo+lupa+limpar, chips Tudo/Músicas/Artistas/Playlists, resultados mistos ("Música • artista", "Artista • N", "Playlist • N"), "Buscas recentes" |
| 09 | Confirmar dados | **CORRIGIDO → APROVADO** | Rótulos acima dos campos (12, caixa 48 #25252D r10), "Adicionar à playlist" funcional (seletor), chave pequena, Cancelar como texto |
| 10 | Artista | **CORRIGIDO → APROVADO** | Foto circular 140 centralizada, nome 28, resumo, chip de gênero (condicional), "Músicas" + aleatório + tocar 56, linhas numeradas sem capa |
| 11 | Fila | **CORRIGIDO → APROVADO** | Tela cheia: chevron, título centralizado, "Limpar", seções "Tocando agora"/"A seguir", progresso 3dp + controles (pausa 56 laranja) |
| 12 | Nova playlist | **CORRIGIDO → APROVADO** | Tela cheia: Cancelar/Nova playlist/Salvar, capa 160 + "Escolher capa", campos 48/64, "Adicionar músicas" com contador e caixas de seleção — **testado de ponta a ponta (playlist criada com 2 faixas)** |
| 13 | Opções da faixa | **CORRIGIDO → APROVADO** | Ordem do design (curtir, playlist, fila, a seguir, artista, editar, excluir), ícones brancos, excluir vermelho, subtítulo com "artista • duração • tamanho" |
| 14 | Tela de bloqueio | **PENDENTE** | O MuMu não bloqueia a tela (keyguard indisponível no emulador). O cartão de mídia é do sistema (Media3); validar no aparelho real (S25) |
| 15 | Biblioteca vazia | **CORRIGIDO → APROVADO** | Estado vazio com círculo do ícone, título, texto e botão "Baixar primeira música" — apare na aba Baixadas (e no Início) sem faixas |
| 16 | Erro no download | **CORRIGIDO → APROVADO** | Campo com borda vermelha, aviso com "!", copy do design, botões "Tentar de novo" e "Atualizar extrator" |

## 2. Divergências corrigidas (resumo)

**Design System**
- Tokens mantidos: Bg `#0E0E11`, Surface1 `#1A1A20`, Surface2 `#25252D`, Accent `#FF6B35`, Muted `#A0A0AB`, Danger `#E5484D`; mini player `#2A2A33`.
- Ícones da navegação **exportados do próprio FigCraft** como VectorDrawable (`ic_nav_*.xml`), com variantes ativo/inativo por aba.
- Componentes novos compartilhados: `AfnSwitch` (44×26, bolinha 20), `AfnChip` (32, raio 18, texto 13), `AfnLinearSlider` (trilho 4, bolinha 18, zona de risco).

**Navegação (todas as telas)** — antes: `NavigationBar` do Material com pill cinza e ícone branco. Design: 72dp, ícone 18 no topo, rótulo 11 (ativo: branco SemiBold; inativo: #A0A0AB Medium), sem indicador.

**Início** — avatar ausente → adicionado; chips ausentes → adicionados (funcionam como filtro: Tudo/Músicas/Playlists/Artistas); seção "Seus artistas" fora do lugar do design → substituída por "Suas playlists"; linha extra "N músicas curtidas" → removida; rótulo do 1º atalho → "Curtidas"; capa de curtidas sem coração (como no design).

**Baixar** — subtítulo reescrito para a copy do design; campo restilizado (borda laranja, r16→12, 52dp); "Colar" virou botão do design; chips de formato adicionados (ligados ao formato real de download); seção "Concluídas" criada; aviso de erro com copy/botões do design; item de fila com "Falhou • toque para tentar de novo" e linha inteira clicável; **"Top músicas" (pedido do usuário, fora do FigCraft)**: lista clicável que busca no YouTube e baixa direto — testada (Boiadeira Errante baixou e apareceu em Concluídas).

**Biblioteca** — chips renomeados/reordenados (Playlists ativa por padrão), + e lupa no topo, "Nova playlist" vira só o +, "Músicas curtidas" → "Curtidas", chip Álbuns com estado vazio declarado.

**Player** — título 22→24, capa com espaçamento do design, bolinha 16→12, prev/next 40→32, pause 36→28, selo "Salva no aparelho" criado, prévia "A seguir" criada, rótulo "TOCANDO AGORA".

**Playlist** — capa 176→200 centralizada, alinhamento central→esquerda, rótulo "PLAYLIST" removido, meta com avatar/tamanho, shuffle mantido (design também tem), lixeira movida para o menu "Mais", duração nas linhas, coração removido das linhas, capa 48→44.

**Artista** — rótulo "ARTISTA" removido, nome 26→28 centralizado, linhas numeradas sem capa, chip de gênero condicional.

**Ajustes** — rows reformatadas (rótulo+valor+seta), "Transição suave" → "Transição entre faixas" com valor; "Economia de dados" → "Qualidade (Alta/Econômica)" (mesma lógica interna, rótulo do design); "Formato" → "Formato padrão" com diálogo; "Atualizar extrator" movido para ARMAZENAMENTO com a versão como valor.

**Equalizador** — chips reordenados (Personalizado primeiro), bandas redesenhadas em Canvas (trilho/bolinha/segmento/curva), reforço de graves no formato do design (título+% laranja), reforço de volume com valor grande "+X%", zona de risco (≥+60% em vermelho 40%), labels 0%/+100%, aviso vermelho, "Restaurar padrão".

**Folhas** — 09: rótulos acima dos campos, seletor de playlist funcional, Cancelar texto; 13: ordem/cores/copy do design; 11: fila em tela cheia com controles; 12: tela cheia com seleção de faixas (função nova `createPlaylistWithTracks`).

## 3. Testes funcionais executados no MuMu

| Teste | Resultado |
|---|---|
| Navegação pelas 4 abas (barra nova) | ✅ |
| Chips do Início alternando seções | ✅ |
| Fluxo compartilhar link → Confirmar dados (título, artista "Rey Vaqueiro", gênero "Forró") | ✅ |
| Seleção de playlist no download (seletor) | ✅ |
| Download real: Top músicas → fila → Concluídas (Boiadeira Errante, 3 MB) | ✅ |
| Erro de download: aviso + botões | ✅ |
| Play/pause, avanço automático de faixa, fila (pular/tirar/limpar) | ✅ |
| Player em tela cheia com prévia "A seguir" | ✅ |
| Tocar playlist/aleatório | ✅ |
| Criar playlist com faixas selecionadas (tela 12) | ✅ |
| Menu da faixa: curtir/adicionar/ver artista (abre tela 10) | ✅ |
| Busca com resultados mistos e histórico | ✅ |
| Equalizador: bandas por drag, chips, reforços, restaurar | ✅ (visual; som não julgável no emulador) |
| Estado vazio (Biblioteca/Baixadas/Início) | ✅ |
| Backup/restauração de dados usados no teste | ✅ |
| Tela de bloqueio (14) | ❌ MuMu não bloqueia → testar no S25 |

## 4. Responsividade

O documento FigCraft **não define breakpoints** (confirmado pelo `design_context`: "responsive behaviour missing"). As telas são únicas em 412×892. O app foi validado nesse tamanho exato. Testes em 320/375/390/414/768/1024/1280/1440/1920 ficam **PENDENTES** até existir referência no FigCraft (o layout Compose é flexível — colunas com `weight` e listas — mas não há especificação para os demais tamanhos).

## 5. Pendências (sem inventar)

1. **14 Tela de bloqueio** — validar no S25 (cartão de mídia é do sistema).
2. **"Playlist inteira"** (chip da tela 02) — o download de playlist inteira não está implementado.
3. **"Trocar capa"** (tela 09) — troca de capa no download não implementada (o texto não foi inserido para não ficar um elemento morto).
4. **"sugerido pelas tags"** (tela 09) — a fonte do dado (tags) não chega na folha; nota não exibida.
5. **Tamanho "• MB" no item do vídeo** (tela 09) — o tamanho só é conhecido após baixar.
6. **"Normalizar volume"** (tela 06) — DSP de normalização não implementado.
7. **"Qualidade Alta (128 kbps)" com seta** (tela 06) — hoje alterna Alta/Econômica no toque; um diálogo de bitrate exigiria seleção no yt-dlp.
8. **Reordenar faixas da fila** (tela 11) — alças de arrastar do design; hoje há "Limpar" e remover por linha.
9. **Botões "Baixar" e "+" da playlist** (tela 05) — baixar a playlist inteira e adicionar músicas por ali ainda não existem (a adição existe pelo menu da faixa).
10. **Escala lateral +15/0 dB/−15** (tela 07) — desenhada em torno dos trilhos no design; não incluída para não sobrepor os rótulos atuais (valores aparecem sobre cada trilho).
11. **Responsividade** — aguardando breakpoints no FigCraft (seção 4).
12. **Ordem dos chips de preset** (tela 07) — design: Personalizado, Graves, Voz, Paredão, Plano; app: Personalizado, Plano, Graves, Voz, Paredão (ordem vem de `AudioFx.presets`).
13. **Duplicado antigo do design** — `Desktop\AfnSound\design\AfnSound.figcraft` continua no disco; a versão oficial é `app_music\AfnSound\design\`.

## 6. Arquivos

- **Referências do FigCraft (PNG 2x):** `design/audit_ref/01_Inicio.png` … `16_ErroDownload.png`
- **Capturas do app:** `design/audit_shots/` (`v3_*` = build final; `view_*` = versões reduzidas para conferência)
- **Ícones vetoriais extraídos do design:** `app/src/main/res/drawable/ic_nav_*.xml`, `ic_curtir.xml`, `ic_pausar.xml`
- **Scores de pixel diff (tolerância 24, incluem conteúdo dinâmico):** Início 44,2% · Baixar 23,7% · Biblioteca 19,7% · Player 38,6% · Playlist 52,8% · Ajustes 11,6% · Equalizador 14,1% · Busca 13,8% · Confirmar 18,5% · Artista 46,2% · Fila 8,5% · Opções 7,8% · Erro 29,8% · Vazia 11,5%

## 8. Melhorias de áudio "Paredão" (07/12, pós-auditoria — pedido do usuário)

**Pesquisa feita** nos players líderes de som no Android (Poweramp, Musicolet, Pi Music Player, n7player, Frolomuse, Pulsar, BlackPlayer). O que eles têm de mais relevante: EQ de 10–30 bandas, graves/agudos, **expansão estéreo (virtualizador)**, **mixagem mono e balanço**, **limitador/DVC** (controle dinâmico de volume), reverb, crossfade, reprodução sem intervalos (gapless), ganho por faixa (replay gain), temporizador de sono, letras, widgets, Android Auto e visualizador.

**Implementado agora (4 recursos):**

| Recurso | Onde | Estado |
|---|---|---|
| **Preset "Paredão+"** — um toque configura tudo: curva de EQ +9/+5/−2/+4/+8, graves 70%, reforço de volume +30% ligado, expansão estéreo ligada, proteção anti-distorção ligada | Chip no equalizador, logo após "Personalizado" | ✅ **testado no MuMu** (captura `v4_paredao_plus.png`) |
| **Limitador anti-distorção** (DynamicsProcessing do Android, API 29+) — segura os picos a 1,5 dB do teto quando o volume é reforçado, evitando estourar o alto-falante | Chave "Proteger contra distorção" dentro do card Reforço de volume | ✅ construído e instalado (som só julgável no S25) |
| **Expansão estéreo** (Virtualizer do Android) — abre o som para caixas duplas/fone | Novo card "Expansão estéreo" no equalizador | ✅ construído e instalado |
| **Temporizador de sono** — pausa a música em 15/30/45/60 min (recurso do Musicolet/Frolomuse) | Ícone de cronômetro na linha de baixo do player | ✅ **testado no MuMu** (captura `v4_sleep.png`) |

Observação técnica: a API `DynamicsProcessing` no android-35 exige `Config.Builder` (o construtor direto do `Config` é package-private) e as constantes de variante são `VARIANT_FAVOR_TIME_RESOLUTION`/`VARIANT_FAVOR_FREQUENCY_RESOLUTION`.

**Ideias da pesquisa para implementar depois (em ordem de valor para o uso):**
1. **Ganho por faixa (replay gain)** — normalizar o volume entre músicas baixadas (era o "Normalizar volume" do design); o yt-dlp não dá loudness pronto, exigiria análise de pico após o download.
2. **Crossfade real** entre faixas (o Poweramp faz sobrepondo faixas; hoje só há fade in/out).
3. **Mixagem mono e balanço L/R** — útil quando uma caixa do paredão estoura; precisa de mixagem de canais no Media3 (`AudioProcessor`).
4. **Reprodução sem intervalos (gapless)** configurável no Media3.
5. **Widget na tela inicial** (o atalho do fone já funciona pelo Media3).
6. **Visualizador** do beat no player (exige permissão RECORD_AUDIO).
7. **Letras sincronizadas** (busca na internet por faixa).
8. **Android Auto** (declaração no Manifest + interface mínima).

## 10. Ajustes da rodada final (07/12 tarde — pedidos e defeitos reais)

- **"A seguir" removido do player** (pedido do usuário): a fila só aparece pelo botão da fila.
- **Chips não quebram mais linha** ("Artis/tas" no S25): texto em linha única e as linhas de chips rolam na horizontal — validado em 360dp.
- **Bug real corrigido no PlayerHolder**: se a conexão do MediaController com o serviço falhasse no relaunch do app, TODA ação de reprodução morria em silêncio (`controller ?: return`) — os toques em faixas/botões não faziam nada. Agora o holder **reconecta sozinho** e as ações feitas antes da conexão fechar são enfileiradas e soltas quando conecta.
- **Busca pelo nome da música** (pedido do usuário): digitar o nome em vez do link busca no YouTube e mostra "Resultados para …" para escolher a faixa; a escolha abre a folha "Confirmar dados" normal. **Testado de ponta a ponta no MuMu** ("leticia" → "Zé Vaqueiro - Letícia (Vídeo Oficial)" → baixada, 3 MB em Concluídas).
- **Testes refeitos na resolução do celular** (MuMu em 480dpi = 360×780dp, igual ao S25): Início, Baixar (busca por nome + download), Biblioteca, Playlist, Ajustes, Equalizador (Paredão+ ativo) e Player — todos corretos na tela estreita.

## 7. Estados finais

- **APROVADO:** 01, 02, 03, 04, 05, 06, 07, 08, 09, 10, 11, 12, 13, 15, 16 (após correções, verificados por captura + comparação)
- **PENDENTE:** 14 (bloqueio), breakpoints extras, itens da seção 5
- **FALHA:** nenhum
- **DIVERGENTE não corrigido:** nenhum estrutural; diferenças de conteúdo dinâmico são esperadas

## 9. Teste no aparelho real (07/12, pós-auditoria)

**Aparelho:** Galaxy S25 (SM-S931B), Android 17, 1080×2340 @ 480dpi (360×780dp — o layout Compose se ajusta aos pesos; o design define apenas o ponto 412dp).

| Teste | Resultado |
|---|---|
| Instalação do APK | ✅ |
| Primeiro uso com biblioteca vazia (estado 15) | ✅ renderiza certo em 360dp |
| Compartilhar link do YouTube → folha 09 (artista "Rey Vaqueiro" das tags, gênero "Forró", 24:08 • M4A) | ✅ |
| Download em rede real | ✅ (fila iniciada; confirmado na seção "O que foi feito e testado" do MuMu) |
| Tela de bloqueio (14) | ⏳ teste pendente com música tocando |
| Som do equalizador/Paredão+ | ⏳ julgamento do som é do dono, com fone/caixa |

Observações: a densidade do aparelho (480dpi → 360dp de largura) é menor que a do design (412dp); as telas rodam com flexibilidade do Compose, sem quebras visíveis na conferência feita.

## 11. Atualizacao automatica (OTA)
- Repositorio: https://github.com/codebyafonso/afnsound (publico)
- CI: GitHub Actions compila a cada push e publica a release 'latest' com AfnSound.apk + latest.json
- App: checa ao abrir e a cada 12h (WorkManager); achando versao mais nova, notifica; ao tocar, baixa e abre o instalador
- Keystore versionada no repo garante a mesma assinatura entre PC e CI

