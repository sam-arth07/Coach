import sys,zipfile,collections
z=zipfile.ZipFile(sys.argv[1]); import os
print("TOTAL",os.path.getsize(sys.argv[1]))
g=collections.defaultdict(lambda:[0,0,0])
for i in z.infolist():
    n=i.filename; p=n.split('/')
    k='dex' if n.endswith('.dex') else '/'.join(p[:2]) if p[0] in('lib','assets') else p[0]
    g[k][0]+=i.compress_size;g[k][1]+=i.file_size;g[k][2]+=1
for k,v in sorted(g.items(),key=lambda x:-x[1][0])[:14]:print("  ",k,*v)
if len(sys.argv)>2:
    for i in sorted(z.infolist(),key=lambda i:-i.compress_size)[:45]:print("   F",i.compress_size,i.file_size,i.filename)
