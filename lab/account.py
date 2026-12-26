"""Signs the test account in, says what Clerk still wants from it, and deletes it."""
import subprocess,json,sys
B='https://glowing-fawn-34.clerk.accounts.dev/v1/'; tok=''
def call(path,method='POST',**d):
    global tok
    a=['curl','-s','-X',method,'-D','/tmp/h','-H','Authorization: '+tok]
    for k,v in d.items(): a+=['--data-urlencode',f'{k}={v}']
    o=subprocess.run(a+[B+path+('&' if '?' in path else '?')+'_is_native=1'],capture_output=True,text=True).stdout
    for l in open('/tmp/h'):
        if l.lower().startswith('authorization:'): tok=l.split(':',1)[1].strip()
    return json.loads(o or '{}')
e=call('environment','GET')
print('ORG',e.get('organization_settings')); us=e['user_settings']
print('SIGNIN',us.get('sign_in')); print('SIGNUP',{k:v for k,v in us.get('sign_up',{}).items()}); print('ACTIONS',us.get('actions'))
r=call('client/sign_ins',strategy='phone_code',identifier=sys.argv[1]); s=r.get('response') or r
print(s.get('status'),r.get('errors'))
r=call(f"client/sign_ins/{s['id']}/attempt_first_factor",strategy='phone_code',code='424242'); print((r.get('response') or r).get('status'),r.get('errors'))
c=call('client','GET')['response']
for x in c['sessions']: print('SESSION',x['status'],'tasks',x.get('tasks'),x.get('current_task')); sid=x['id']
r=call('me?_clerk_session_id='+sid,'DELETE'); print('DELETE',json.dumps(r.get('response') or r)[:400])
r=call('client/sign_ins',strategy='phone_code',identifier=sys.argv[1]); print('AFTER',r.get('errors') or (r.get('response') or {}).get('status'))
