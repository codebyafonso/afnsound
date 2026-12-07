# 🎧 AfnSound

<p align="center">
  <img src="docs/img/banner.png" alt="AfnSound" width="720">
</p>

**Player de música Android** feito para uso pessoal: baixe o áudio de músicas do YouTube direto no aparelho, organize sua biblioteca do seu jeito e ajuste o som para fone ou caixa.

> Feito com Kotlin + Jetpack Compose + Media3. O design foi desenhado no FigCraft e implementado com auditoria de fidelidade tela a tela.

## ✨ Funcionalidades

- 📲 **Baixar por link** — compartilhe o link de qualquer app, confira os dados (título, artista, gênero) e salve o áudio
- 📝 **Busca pelo nome** — digitou o nome da música? O app procura no YouTube e mostra os resultados para escolher
- 📋 **Playlists, favoritos, fila e busca** — biblioteca local com Room
- ▶️ **Player em segundo plano** — notificação, tela de bloqueio, botões do fone (Media3/ExoPlayer)
- 🎚️ **Equalizador de 5 bandas** com presets (Graves, Voz, **Paredão**, Paredão+) e personalizado
- 🔊 **Reforço de graves e volume** com proteção anti-distorção, **expansão estéreo** e transição entre faixas
- 🌍 **Descobrir parecidas** — indicações baseadas no artista e gênero da faixa, com seleção múltipla para baixar
- 📥 **Importar playlist** do Spotify (lê os dados e busca cada faixa no YouTube) ou lista `artista - música`
- 🆕 **Atualização automática (OTA)** — o GitHub Actions compila e publica, e o app avisa e instala a nova versão sozinho
- 🎨 Formatos de áudio: M4A (padrão), MP3 e Opus

## 📱 Telas

| Início | Player | Playlist | Ajustes |
|:---:|:---:|:---:|:---:|
| ![Início](docs/img/inicio.png) | ![Player](docs/img/player.png) | ![Playlist](docs/img/playlist.png) | ![Equalizador](docs/img/equalizador.png) |

| Baixar | Biblioteca | Busca | Confirmar dados |
|:---:|:---:|:---:|:---:|
| ![Baixar](docs/img/baixar.png) | ![Biblioteca](docs/img/biblioteca.png) | ![Busca](docs/img/busca.png) | ![Confirmar](docs/img/confirmar.png) |

| Fila | Nova playlist | Opções da faixa | Artista |
|:---:|:---:|:---:|:---:|
| ![Fila](docs/img/fila.png) | ![Nova playlist](docs/img/nova-playlist.png) | ![Opções](docs/img/opcoes.png) | ![Artista](docs/img/artista.png) |

## 🛠️ Stack

| Camada | Tecnologia |
|---|---|
| UI | Kotlin, Jetpack Compose, Material 3 |
| Player | Media3 / ExoPlayer + MediaSessionService |
| Dados | Room (biblioteca e playlists), DataStore de preferências |
| Download | yt-dlp-android + FFmpeg (atualização automática do extrator) |
| Áudio | Equalizer, BassBoost, LoudnessEnhancer, Virtualizer, DynamicsProcessing |
| CI/CD | GitHub Actions → release `latest` + APK; atualização OTA no app |
| Design | FigCraft (fonte de verdade visual) |

## 🔄 Como funciona a atualização automática

1. Cada `push` na `main` dispara o **GitHub Actions**, que compila o APK e publica na release `latest` (com `latest.json` de versão)
2. O app confere a release ao abrir e periodicamente (WorkManager)
3. Achando versão mais nova, dispara **notificação** → toque → baixa e abre o instalador

## 🚀 Build

```bash
./gradlew assembleDebug          # versão padrão
./gradlew assembleDebug -PverCode=2 -PverName=0.1.2   # versão numerada (usada no CI)
```

Instale o `app-debug.apk` gerado em `app/build/outputs/apk/debug/`. Requer `local.properties` com `sdk.dir` apontando para o Android SDK.

## 🗂️ Estrutura

```
app/src/main/java/com/afn/sound/
├── ui/          # Telas Compose (home, download, biblioteca, ajustes, player...)
├── player/      # ExoPlayer, MediaSession, efeitos de áudio
├── download/    # yt-dlp, fila de downloads, importação de playlists
├── data/        # Room (faixas, playlists), preferências
└── update/      # Verificação de atualização (OTA)
```

## ⚠️ Aviso

Projeto **pessoal e de estudo**, feito para uso próprio. O download de áudio do YouTube pode contrariar os Termos de Serviço da plataforma — use por sua conta e risco, respeitando os direitos das obras.
