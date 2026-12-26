import sys,subprocess
o=dict(a.split('=',1) for a in sys.argv[1:])
show=lambda f:subprocess.run(['git','show','f1708bd:'+f],capture_output=True,text=True,check=True).stdout
f='androidApp/build.gradle.kts'; s=show(f)
ign='optimization.keepRules { ignoreFrom("com.clerk:clerk-android-api") }' if o.get('clerk') else ''
rules=', "proguard-rules.pro"' if o.get('clerk')=='1' else ', "../lab/wide.pro"' if o.get('clerk')=='wide' else ''
if o.get('off'): s=s.replace('isMinifyEnabled = false','isMinifyEnabled = false\n            signingConfig = signingConfigs.getByName("debug")')
else: s=s.replace('isMinifyEnabled = false','''isMinifyEnabled = true
            isShrinkResources = %s
            %s
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt")%s)
            signingConfig = signingConfigs.getByName("debug")'''%('false' if o.get('nores') else 'true',ign,rules))
if not o.get('noloc') and not o.get('off'): s=s.replace('    buildTypes {','    androidResources { localeFilters += "en" }\n    buildTypes {',1)
open(f,'w').write(s)
st=show('settings.gradle.kts')
if o.get('r8'):
    st=st.replace('pluginManagement {','pluginManagement {\n    buildscript {\n        repositories {\n            google()\n            mavenCentral()\n        }\n        dependencies { classpath("com.android.tools:r8:%s") }\n    }'%o['r8'],1)
open('settings.gradle.kts','w').write(st)

f='shared/src/commonMain/kotlin/com/example/coach/core/network/NetworkConfig.kt'; s=show(f)
if o.get('mock'): s=s.replace('useRemoteBackend: Boolean = true','useRemoteBackend: Boolean = false')
open(f,'w').write(s)
