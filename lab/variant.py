import sys,subprocess,re,base64,json
o=dict(a.split('=',1) for a in sys.argv[1:])
show=lambda f:subprocess.run(['git','show','c5e53a963a7eff9883993d21371f20ab7961a624:'+f],capture_output=True,text=True,check=True).stdout
g='androidApp/build.gradle.kts'; s=show(g)
if o.get('off'):
    s=re.sub(r'isMinifyEnabled = true.*?keepRules \{[^\n]*\n','isMinifyEnabled = false\n',s,flags=re.S).replace('localeFilters += "en"','')
s=re.sub(r'(isMinifyEnabled = \w+)',r'\1\n            signingConfig = signingConfigs.getByName("debug")',s)
c='androidApp/src/main/kotlin/com/example/coach/CoachApp.kt'; a=show(c)
if o.get('jwt'):
    b=lambda x: base64.urlsafe_b64encode(json.dumps(x).encode()).decode().rstrip('=')
    t=b({'alg':'none','kid':'k'})+'.'+b({'sub':'user_1','exp':1900000000,'iat':1800000000,'sid':'s1','aud':'a'})+'.c2ln'
    a=a.replace('        PushAndroid.install','''        val jwt = com.auth0.android.jwt.JWT("%s")
        android.util.Log.e("LABJWT", "exp=${jwt.expiresAt?.time} sub=${jwt.subject} sid=${jwt.getClaim("sid").asString()} header=${jwt.header}")
        PushAndroid.install'''%t,1)
    s=s.replace('    implementation(projects.shared)','    implementation(projects.shared)\n    implementation("com.auth0.android:jwtdecode:2.0.4")',1)
open(g,'w').write(s); open(c,'w').write(a)
n='shared/src/commonMain/kotlin/com/example/coach/core/network/NetworkConfig.kt'; s=show(n)
if o.get('mock'): s=s.replace('useRemoteBackend: Boolean = true','useRemoteBackend: Boolean = false')
open(n,'w').write(s)
st=show('settings.gradle.kts')
if o.get('r8'): st=st.replace('pluginManagement {','pluginManagement {\n    buildscript {\n        repositories {\n            google()\n            mavenCentral()\n        }\n        dependencies { classpath("com.android.tools:r8:%s") }\n    }'%o['r8'],1)
open('settings.gradle.kts','w').write(st)
