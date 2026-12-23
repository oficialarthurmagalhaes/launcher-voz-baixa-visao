#!/bin/bash
# Gera o APK só com ferramentas do Ubuntu: aapt, dalvik-exchange, zipalign, apksigner, libandroid-23-java
set -e; cd "$(dirname "$0")"
export JAVA_TOOL_OPTIONS=; J=/usr/lib/android-sdk/platforms/android-23/android.jar
O=$(mktemp -d); trap 'rm -rf $O' EXIT; mkdir -p $O/g $O/c
[ -f AndroidManifest.xml ] && aapt package -f -M AndroidManifest.xml -S res -I $J -J $O/g -F $O/a.apk
javac -Xlint:-options -encoding UTF-8 -source 8 -target 8 -bootclasspath $J -d $O/c $(find src $O/g -name '*.java')
[ "$1" = check ] && { echo OK; exit; }
dalvik-exchange --dex --min-sdk-version=26 --output=$O/classes.dex $O/c
(cd $O && aapt add a.apk classes.dex >/dev/null)
zipalign -f 4 $O/a.apk $O/b.apk
# Senha da chave: variável ALOVO_SENHA ou arquivo senha-chave.txt. Nenhum dos dois vai para o Git.
if [ -z "$ALOVO_SENHA" ]; then
  [ -f senha-chave.txt ] || { [ -f chave.jks ] && { echo "Falta a senha da chave.jks"; exit 1; }; (umask 077; openssl rand -hex 20 > senha-chave.txt); }
  ALOVO_SENHA=$(cat senha-chave.txt)
fi
export ALOVO_SENHA
[ -f chave.jks ] || keytool -genkeypair -keystore chave.jks -storepass:env ALOVO_SENHA -keypass:env ALOVO_SENHA -alias app -keyalg RSA -keysize 2048 -validity 10000 -dname CN=AloVo
apksigner sign --ks chave.jks --ks-pass env:ALOVO_SENHA --out AloVo.apk $O/b.apk
apksigner verify -v --min-sdk-version 26 AloVo.apk; ls -l AloVo.apk
