"""variant.py key=value... : rewrites the release build type."""
import sys,re
o=dict(a.split('=',1) for a in sys.argv[1:])
f='androidApp/build.gradle.kts'
import subprocess
s=subprocess.run(['git','show','f1708bd:'+f],capture_output=True,text=True,check=True).stdout
b=''
if o.get('min'):
    b='''isMinifyEnabled = true
            isShrinkResources = %s
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")'''%('true' if o.get('res') else 'false')
else: b='isMinifyEnabled = false'
s=s.replace('isMinifyEnabled = false',b)
x=''
if o.get('abi'): x+='    defaultConfig { ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") } }\n'
if o.get('loc'): x+='    androidResources { localeFilters += "en" }\n'
s=s.replace('    buildTypes {',x+'    buildTypes {',1)
open(f,'w').write(s)
st=subprocess.run(['git','show','f1708bd:settings.gradle.kts'],capture_output=True,text=True,check=True).stdout
if o.get('r8'):
    st=st.replace('pluginManagement {','pluginManagement {\n    buildscript {\n        repositories {\n            google()\n            mavenCentral()\n        }\n        dependencies { classpath("com.android.tools:r8:%s") }\n    }'%o['r8'],1)
open('settings.gradle.kts','w').write(st)
