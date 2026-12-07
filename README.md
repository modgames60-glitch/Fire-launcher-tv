# FireLauncher

Launcher nativo para Amazon Fire TV (Kotlin, sem dependências), no visual da imagem de referência.

## Estrutura da pasta
```
FireLauncher/
├── .github/workflows/build-apk.yml   <- gera o APK sozinho no GitHub
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/firelauncher/MainActivity.kt   <- toda a tela e a lógica
│       └── res/ (strings.xml, drawable/ic_launcher.xml)
├── build.gradle
├── settings.gradle
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
├── .gitignore
└── README.md
```

## 1. Gerar o APK pelo GitHub (sem Android Studio)
1. Crie um repositório novo no GitHub (pode ser privado).
2. Envie TODO o conteúdo desta pasta para a raiz do repositório (inclusive a pasta oculta `.github`).
   - Pelo computador: `git init`, `git add .`, `git commit -m "launcher"`, `git branch -M main`, `git remote add origin URL_DO_REPO`, `git push -u origin main`.
3. No GitHub abra a aba **Actions** > **Build APK**. Ele roda sozinho a cada envio (ou clique em **Run workflow**).
4. Quando ficar verde, abra a execução e baixe **FireLauncher-apk** em *Artifacts*. Dentro do zip está o `app-debug.apk`.

## 2. Preparar o Fire TV
Configurações > Minha Fire TV > Opções do desenvolvedor: ative **Depuração ADB** e **Apps de fontes desconhecidas**.
O IP fica em Configurações > Minha Fire TV > Sobre > Rede.

## 3. Instalar
```
adb connect IP_DA_TV:5555
adb install -r app-debug.apk
```
Abra em "Seus aplicativos" (aparece como Launcher).
Alternativa sem computador: coloque o APK na TV com o app Downloader.

## 4. Usar no botão Início (opcional, com cuidado)
O Fire OS não deixa escolher outro launcher. Para o botão Início abrir este:
```
adb shell pm disable-user --user 0 com.amazon.tv.launcher
```
Para REVERTER (guarde este comando):
```
adb shell pm enable com.amazon.tv.launcher
```

## Ajustes
Os pacotes dos apps (LIVE_TV, YOUTUBE, NETFLIX, PRIME, DISNEY, FILES) ficam no topo do `MainActivity.kt`.
O botão Desligar só deixa a tela preta; o Fire TV não permite que apps desliguem a TV.
