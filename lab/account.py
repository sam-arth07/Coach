"""Makes a Clerk test account (+1 201 555 01xx and +clerk_test never send anything) for the emulator to sign in to."""
import subprocess,json,secrets,sys
B='https://glowing-fawn-34.clerk.accounts.dev/v1/'; tok=''
def call(path,**d):
    global tok
    a=['curl','-s','-D','/tmp/h','-H','Authorization: '+tok]
    for k,v in d.items(): a+=['--data-urlencode',f'{k}={v}']
    o=subprocess.run(a+[B+path+('&' if '?' in path else '?')+'_is_native=1'],capture_output=True,text=True).stdout
    for l in open('/tmp/h'):
        if l.lower().startswith('authorization:'): tok=l.split(':',1)[1].strip()
    return json.loads(o or '{}')
env=call('environment'); at=env['user_settings']['attributes']
print('ATTRS',{k:{x:v.get(x) for x in('required','used_for_first_factor','verifications')} for k,v in at.items() if v.get('enabled')})
mail='coach'+secrets.token_hex(4)+'+clerk_test@example.com'
f={'phone_number':sys.argv[1]}
r=call('client/sign_ups',**f); s=r.get('response') or r
print('ONLY PHONE',s.get('status'),s.get('missing_fields'),s.get('unverified_fields'),s.get('errors'))
extra={'email_address':mail,'password':secrets.token_urlsafe(24),'first_name':'Test','last_name':'Account','username':'t'+secrets.token_hex(5),'legal_accepted':'true'}
need=[x for x in s.get('missing_fields',[]) if x in extra]
r=call('client/sign_ups',**f,**{k:extra[k] for k in need}); s=r.get('response') or r; print('WITH',need,s.get('status'),s.get('missing_fields'),s.get('unverified_fields'),s.get('errors'))
for u in s.get('unverified_fields',[]):
    st='phone_code' if u.startswith('phone') else 'email_code'; i=s['id']
    call(f'client/sign_ups/{i}/prepare_verification',strategy=st)
    r=call(f'client/sign_ups/{i}/attempt_verification',strategy=st,code='424242'); q=r.get('response') or r
    print(st,q.get('status'),q.get('missing_fields'),q.get('errors'))
