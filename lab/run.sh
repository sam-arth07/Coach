set -u
apk=androidApp/build/outputs/apk/release/androidApp-release-unsigned.apk
v() { name=$1; shift; flags=$1; shift
  python3 lab/variant.py "$@"; rm -f $apk
  echo "##### $name"
  ./gradlew :androidApp:assembleRelease $flags -q > /tmp/out.txt 2>&1 || { echo FAILED; grep -v "^\s*at " /tmp/out.txt | head -60; cat androidApp/build/outputs/mapping/release/missing_rules.txt 2>/dev/null; return 1; }
  python3 lab/apk.py $apk ${BIG:-}
}
BIG=1 v baseline ""
v compat "-Pandroid.enableR8.fullMode=false" min=1
v full "" min=1
BIG=1 v full+res "" min=1 res=1
echo "== missing"; cat androidApp/build/outputs/mapping/release/missing_rules.txt
echo "== config"; grep -v "^\s*$" androidApp/build/outputs/mapping/release/configuration.txt
echo "== config end"
v full+res+locale "" min=1 res=1 loc=1
v full+res+locale+abi "" min=1 res=1 loc=1 abi=1
mkdir -p /tmp/r8
v newr8 "-Dcom.android.tools.r8.dumpkeepradiushtmltodirectory=/tmp/r8" min=1 res=1 loc=1 abi=1 r8=9.4.14
ls -la /tmp/r8 androidApp/build/outputs/mapping/release
f=$(ls /tmp/r8/*.html | head -1)
[ -n "$f" ] && { google-chrome --headless --no-sandbox --virtual-time-budget=20000 --dump-dom "file://$f" > /tmp/dom.html 2>/dev/null
python3 - <<'P'
import re
d=open('/tmp/dom.html').read()
d=re.sub(r'(?s)<(script|style).*?</\1>','',d); d=re.sub(r'<[^>]+>','\n',d); d=re.sub(r'\n\s*\n+','\n',d)
print("== REPORT",len(d)); print(d[:60000])
P
}
