import subprocess,re,time,sys,html
PKG='com.example.coach'
def sh(*a,t=60): 
    try: return subprocess.run(['adb','shell',*a],capture_output=True,text=True,timeout=t).stdout
    except subprocess.TimeoutExpired: return ''
def nodes():
    for _ in range(6):
        x=sh('uiautomator dump /sdcard/u.xml >/dev/null 2>&1; cat /sdcard/u.xml')
        r=[]
        for m in re.finditer(r'<node [^>]*>',x):
            a=dict(re.findall(r'([\w-]+)="([^"]*)"',m[0])); r.append(a)
        if r: return r
        time.sleep(1)
    return []
lab=lambda a: html.unescape(a.get('text') or a.get('content-desc') or '')
def show(tag):
    print('---',tag,'|',' / '.join(l for l in map(lab,nodes()) if l)[:1500],flush=True)
def centre(a):
    b=list(map(int,re.findall(r'\d+',a['bounds']))); return (b[0]+b[2])//2,(b[1]+b[3])//2
def tap(*want,wait=25,cls=None,last=False,optional=False):
    end=time.time()+wait
    while time.time()<end:
        f=[a for a in nodes() if (cls and cls in a.get('class','')) or any(lab(a)==w or (w.endswith('*') and w[:-1] in lab(a)) for w in want)]
        if f:
            x,y=centre(f[-1 if last else 0]); sh('input','tap',str(x),str(y)); print('tap',want or cls,x,y); time.sleep(1.5); return True
        time.sleep(1)
    print('NOT FOUND',want,cls); show('at miss')
    if not optional: finish(1)
    return False
def see(*want,wait=60):
    end=time.time()+wait
    while time.time()<end:
        if any(w in lab(a) for a in nodes() for w in want): show('saw %s'%(want,)); return True
        time.sleep(1.5)
    print('NEVER SAW',want); show('instead'); return False
def crashes():
    pid=sh('pidof',PKG).strip()
    print('== APP LOG',pid); print('\n'.join(subprocess.run(['adb','logcat','-d','-v','brief','--pid='+(pid or '1')],capture_output=True,text=True).stdout.splitlines()[-300:] if False else [l for l in subprocess.run(['adb','logcat','-d','-v','brief','--pid='+(pid or '1')],capture_output=True,text=True).stdout.splitlines() if not re.search('EGL|Ime|Gralloc|OpenGL|Autofill|Insets|OnBack|Choreo|FrameT|InputMeth',l)][-60:]))
    l=subprocess.run(['adb','logcat','-d','-v','brief','*:W'],capture_output=True,text=True).stdout
    k=[x for x in l.splitlines() if re.search(r'AndroidRuntime|Clerk|clerk|ProGuard|ClassNotFound|NoSuchMethod|TypeToken|Serializ|Firebase|FATAL',x)]
    print('== LOG'); print('\n'.join(k[-40:]))
def finish(c): crashes(); sys.exit(c)
def start(): sh('monkey','-p',PKG,'-c','android.intent.category.LAUNCHER','1')
apk=sys.argv[1]; full=len(sys.argv)>2; mock=full and sys.argv[2]=='mock'
print('######',apk)
for p in ('categories','coaches?limit=2'): print('API',p,subprocess.run(['curl','-s','-m','90','https://coach-backend-trin.onrender.com/'+p],capture_output=True,text=True).stdout[:300])
subprocess.run(['adb','uninstall',PKG],capture_output=True)
print(subprocess.run(['adb','install','-g',apk],capture_output=True,text=True).stdout)
subprocess.run(['adb','logcat','-c']); start()
see('Get Started') or finish(1)
tap('Get Started'); show('role')
tap('Just look around first'); see('All coaches',wait=120); time.sleep(5); show('guest home')
sh('input swipe 500 1600 500 500'); time.sleep(2); show('scrolled')
sh('am','force-stop',PKG); start(); see('Get Started')
tap('Get Started'); tap('I want to learn'); time.sleep(3); show('phone')
tap('+91'); time.sleep(1); show('countries'); tap('United States')
tap(cls='EditText'); sh('input','text',sys.argv[3] if len(sys.argv)>3 else '2015550147')
sh('input','keyevent','111'); time.sleep(1)
tap(cls='CheckBox',wait=5,optional=True); show('ready'); tap('Text me the code')
if not see('Enter your code',wait=40): finish(1)
if not full: finish(0)
sh('input','text','424242')
for i in range(12): show('t%d'%i); time.sleep(.5)
if not see('Smile, last step',wait=120): finish(1)
time.sleep(6); show('camera'); tap('Take photo'); 
if not see('Looking good',wait=30): finish(1)
tap('Use this photo'); see("You're all set",wait=120) or finish(1)
tap('Find your coach'); see('All coaches',wait=60); time.sleep(4); show('home')
if mock:
    sh('input swipe 500 1800 500 900'); time.sleep(2); ns=[a for a in nodes() if '₹' in lab(a) or 'Verified' in lab(a)]; show('coaches')
    if ns: x,y=centre(ns[0]); sh('input','tap',str(x),str(y)); time.sleep(3)
    show('coach detail'); sh('input swipe 500 1800 500 600'); show('detail 2')
    if tap('Book a session',wait=8,optional=True): time.sleep(3); show('book'); sh('input','keyevent','4'); time.sleep(2)
    if tap('Send a message',wait=8,optional=True): time.sleep(3); show('message')
    finish(0 if sh('pidof',PKG).strip() else 1)
sh('am','force-stop',PKG); start(); see('All coaches',wait=60); show('restored session')
tap('Sessions',wait=8,optional=True); time.sleep(4); show('sessions'); sh('input','keyevent','4'); time.sleep(2)
tap('Queries',wait=8,optional=True); time.sleep(4); show('queries'); sh('input','keyevent','4'); time.sleep(2)
show('home again')
sh('input','tap','100','180'); time.sleep(4); show('profile?')
if tap('Delete account',wait=10,optional=True):
    tap('Delete my account'); tap('Delete account',last=True); time.sleep(10); show('after delete')
finish(0)
