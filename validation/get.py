import subprocess,os,concurrent.futures,xml.etree.ElementTree as ET,zipfile
os.chdir("deps")
pool=concurrent.futures.ThreadPoolExecutor(14)
def fetch(item):
 g,a,v,t=item
 url=('https://dl.google.com/dl/android/maven2/' if g.startswith('androidx') else 'https://repo.maven.apache.org/maven2/')+g.replace('.','/')+'/'+a+'/'+v+'/'+a+'-'+v+'.'+t
 path=g+'-'+a+'-'+v+'.'+t
 if not os.path.exists(path):
  if subprocess.call(['curl','--retry','1','-fsSL',url,'-o',path])!=0:print('failed',url,flush=True);return []
 if t=='aar':
  open(path+'.jar','wb').write(zipfile.ZipFile(path).read('classes.jar'))
 if t!='pom':return []
 results=[]
 root=ET.parse(path)
 for d in root.findall('./{*}dependencies/{*}dependency'):
  field=lambda key:d.findtext('{*}'+key,'')
  if field('scope')=='test' or field('optional')=='true':continue
  ver=field('version')
  if not ver or '$' in ver:continue
  results.append((field('groupId'),field('artifactId'),ver,field('type') or 'jar'))
 return results
q=[('org.robolectric',a,'4.16.1','jar') for a in 'robolectric annotations junit pluginapi resources sandbox utils utils-reflector plugins-maven-dependency-resolver shadows-framework shadowapi'.split()]
q+=[('junit','junit','4.13.2','jar'),('org.hamcrest','hamcrest-core','1.3','jar'),('com.google.guava','failureaccess','1.0.3','jar')]
seen=set()
while q:
 work=[]
 for g,a,v,t in q:
  if (g,a) in seen or a=='nativeruntime-dist-compat':continue
  seen.add((g,a))
  if g.startswith('org.robolectric'):work.append((g,a,v,'pom'))
  work.append((g,a,v,t))
 q=[]
 for r in pool.map(fetch,work):q.extend(r)
print(len(seen))
