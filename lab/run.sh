set -u
out=androidApp/build/outputs; apk=$out/apk/release/androidApp-release.apk; mkdir -p /tmp/apks /tmp/r8
v() { name=$1; shift; flags=$1; shift
  python3 lab/variant.py "$@"; rm -f $apk
  echo "##### $name"
  ./gradlew :androidApp:assembleRelease $flags -q > /tmp/out.txt 2>&1 || { echo FAILED; grep -v "^\s*at " /tmp/out.txt | head -60; cat $out/mapping/release/missing_rules.txt 2>/dev/null; return 1; }
  python3 lab/apk.py $apk; cp $apk /tmp/apks/$name.apk
}
v sdkrules ""
v wide "" clerk=wide
v final "" clerk=1
AN=$(ls $ANDROID_HOME/cmdline-tools/*/bin/apkanalyzer | tail -1)
$AN dex packages --proguard-mappings $out/mapping/release/mapping.txt $apk 2>/dev/null | grep "^P" | awk -F'\t' '{n=split($NF,a,"."); if (n<=3) print $4, $3, $NF}' | sort -rn | head -70
v final-compat "-Pandroid.enableR8.fullMode=false" clerk=1
v final-nores "" clerk=1 nores=1
v final-noloc "" clerk=1 noloc=1
v final-newr8 "-Dcom.android.tools.r8.dumpkeepradiushtmltodirectory=/tmp/r8" clerk=1 r8=9.4.14
f=$(ls /tmp/r8/*.html | head -1)
google-chrome --headless --no-sandbox --virtual-time-budget=20000 --dump-dom "file://$f" > /tmp/dom.html 2>/dev/null
python3 - <<'P'
import re
d=open('/tmp/dom.html').read()
d=re.sub(r'(?s)<(script|style).*?</\1>','',d); d=re.sub(r'<[^>]+>',' ',d); d=re.sub(r'\s+',' ',d)
print("== REPORT",len(d)); print('\n'.join(d[:9000].split('OBFUSCATE')))
P
