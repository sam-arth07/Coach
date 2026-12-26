set -u
export ANDROID_AVD_HOME=$HOME/avd; mkdir -p $ANDROID_AVD_HOME
echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules >/dev/null
sudo udevadm control --reload-rules; sudo udevadm trigger --name-match=kvm
B=$(ls -d $ANDROID_HOME/cmdline-tools/*/bin | tail -1); export PATH=$B:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH
yes | sdkmanager --install emulator platform-tools "system-images;android-34;google_apis;x86_64" 2>&1 | tr "\r" "\n" | tail -5
echo no | avdmanager create avd -n t -k "system-images;android-34;google_apis;x86_64" -d pixel_6 2>&1 | tail -5; emulator -list-avds
nohup emulator -avd t -no-window -no-audio -no-boot-anim -gpu swiftshader_indirect -camera-front emulated -camera-back emulated -memory 4096 >/tmp/emu.txt 2>&1 &
timeout 120 adb wait-for-device || { cat /tmp/emu.txt; ls -la /dev/kvm; df -h /; exit 1; }; for i in $(seq 100); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && break; sleep 3; done
for s in window_animation_scale transition_animation_scale animator_duration_scale; do adb shell settings put global $s 0; done
sleep 10
dirname $(command -v adb) >> $GITHUB_PATH; adb devices; adb shell getprop ro.build.version.sdk
