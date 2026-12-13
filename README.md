# Robraym Poses

Widget Android em Java que muda a pose do avatar Robraym a cada desbloqueio
do celular. Tocar no widget abre o app do Muse (`com.facebook.aura`).

## Como funciona

- `UnlockReceiver` escuta `ACTION_USER_PRESENT` (dispara a cada desbloqueio)
  e avança o índice da pose em `SharedPreferences`.
- `PoseStore` guarda as cinco poses e atualiza os widgets via `RemoteViews`,
  reaplicando o `PendingIntent` de toque a cada atualização.
- `PoseWidgetProvider` é o `AppWidgetProvider` do widget.
- `MainActivity` mostra a pose atual e um botão para avançar manualmente.

## Compilar

Sem Gradle: `build.sh` usa `aapt2`, `javac`, `d8`, `zipalign` e `apksigner`.

```bash
JAVA_HOME=/caminho/do/jdk17 ANDROID_SDK=/caminho/do/android-sdk ./build.sh
```

Requer JDK 17 e Android SDK com `platforms/android-34` e
`build-tools/34.0.0`. Gera `robraym-poses.apk` (minSdk 26, targetSdk 34).

## Instalar

1. Instale o APK e abra o app uma vez.
2. Adicione o widget "Robraym" na tela inicial.
3. Se parar de trocar de pose, deixe a bateria do app em "Sem restrições"
   (otimização do Samsung pode segurar o receiver).
