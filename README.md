# Robraym Poses

Widget Android em Java (pacote `com.robraym.pose`) que muda a pose do avatar
a cada desbloqueio do celular, com animação breve só no desbloqueio.
Tocar no widget abre o app do Muse (`com.facebook.aura`).

Versão atual: **6.3** (versionCode 54).

## O que tem no app

- Um único APK serve para duas pessoas: o app identifica a foto de avatar
  escolhida e anima as poses correspondentes.
  - Robraym: 9 poses (bola de energia, digitando, estrela, acordando,
    parado, acenando, café, comemorando e praia), 75 quadros cada a 15 fps.
  - Chuchuzinho (marshmallow rosinha): 11 poses, 75 quadros cada a 15 fps.
- Indicador de uso/ciclo semanal do Muse (barras finas acima do avatar),
  lido de um `usage.json` no Google Drive de cada pessoa — cada um com o
  seu arquivo, configurado no campo "Arquivo de uso" do app.
- Legenda mostra a reserva de tokens adicionais quando houver
  (ex.: `96% +1B`).
- Fonte da legenda e espessura das barras configuráveis no app, sem
  precisar atualizar; negrito opcional.
- Autoatualização via Google Drive: o app confere `version.json` a cada
  desbloqueio e avisa quando há versão nova.

## Compilar

Sem Gradle: `build.sh` usa `aapt2`, `javac`, `d8`, `zipalign` e `apksigner`.

```bash
JAVA_HOME=/caminho/do/jdk17 ANDROID_SDK=/caminho/do/android-sdk ./build.sh
```

Requer JDK 17 e Android SDK com `platforms/android-34` e
`build-tools/34.0.0`. Gera `robraym-poses.apk` (minSdk 26, targetSdk 34).
A assinatura usa a `debug.keystore` local (não versionada); para atualizar
por cima de uma instalação existente, assine sempre com a mesma chave.

> Nota: os quadros de animação (`app/src/main/res/drawable-nodpi/*.jpg`)
> e as imagens das poses são arquivos binários e não estão neste
> repositório; o código-fonte completo está aqui, mas compilar exige os
> quadros gerados a partir dos vídeos originais.

## Instalar

1. Instale o APK e abra o app uma vez.
2. Adicione o widget "Robraym Poses" na tela inicial.
3. Se parar de trocar de pose, deixe a bateria do app em "Sem restrições"
   (a otimização do Samsung pode segurar o receiver).
