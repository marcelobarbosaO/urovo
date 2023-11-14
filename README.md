# Hotelaria - WebbView Hospitalar 2.0

Compilação Automatizada do Projeto: Você pode usar o comando Gradle para compilar as diferentes versões do aplicativo. Por exemplo, para compilar a versão "dev", você pode usar: **./gradlew assembleDevRelease**

Segue os demais comandos para gerar os **builds** de cada ambiente (Dev, Hml, Prod e PSC):

#### ALL

```bash
$ ./gradlew assembleRelease
```

**Build de saida em:** /app/build/outputs/apk/\[dev, hml, prod, ppsc\]/release/apex-hotelaria-\[dev, hml, prod, ppsc\]-release.apk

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


### Interface para verificar uma Nova Versão

Este procedimento compara o Version Code atual do aplicativo com o valor mais recente parametrizado na tabela TB_PROPRIEDADE. Se o número definido em APEX_APK_HOTEL_VCODE for superior, um alerta será exibido para iniciar o processo de download.

```javascript
function initCheckNewVersionApk() {
    var request_body = {
        version: 2,
        url: "https://www...apex-hotelaria-dev-release.apk"
    };

    var str_json = JSON.stringify(request_body);
    interface.initCheckNewVersionApk(str_json)
}
```

### Chaves das Propriedades: HOSPDES, HOSPHOMO, HOSPPROD e PSC

- APEX_APK_UPDATE_GLOBA = "S ou N"
- APEX_APK_HOTEL_VCODE = 1
- APEX_APK_HOTEL_URL = "https://..."

### ...
