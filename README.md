# Hotelaria - WebbView Hospitalar 2.0

Compilação Automatizada do Projeto: Você pode usar o comando Gradle para compilar as diferentes versões do aplicativo. Por exemplo, para compilar a versão "dev", você pode usar: **./gradlew assembleDevRelease**

Segue os demais comandos para gerar os **builds** de cada ambiente (Dev, Hml, Prod e PSC):

#### HOSPDES

```bash
$ ./gradlew assembleDevRelease
```

**Build de saida em:** /app/build/outputs/apk/dev/release/apex-hotelaria-dev-release.apk

#### HOSPHOMO

```bash
$ ./gradlew assembleHmlRelease
```

**Build de saida em:** /app/build/outputs/apk/hml/release/apex-hotelaria-hml-release.apk

#### HOSPPROD

```bash
$ ./gradlew assembleProdRelease
```

**Build de saida em:** /app/build/outputs/apk/prod/release/apex-hotelaria-prod-release.apk

#### HOSPPSC

```bash
$ ./gradlew assemblePpscRelease
```

**Build de saida em:** /app/build/outputs/apk/ppsc/release/apex-hotelaria-ppsc-release.apk

...