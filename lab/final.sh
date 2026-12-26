set -u
out=androidApp/build/outputs; apk=$out/apk/release/androidApp-release.apk; mkdir -p /tmp/apks /tmp/r8
v() { name=$1; shift; flags=$1; shift
  python3 lab/variant.py "$@"; rm -f $apk
  echo "##### $name"
  ./gradlew :androidApp:assembleRelease $flags -q > /tmp/out.txt 2>&1 || { echo FAILED; grep -v "^\s*at " /tmp/out.txt | head -60; cat $out/mapping/release/missing_rules.txt 2>/dev/null; return 1; }
  python3 lab/apk.py $apk; cp $apk /tmp/apks/$name.apk
}
v final "" x=1
v jwt "" jwt=1
v mock "" mock=1
