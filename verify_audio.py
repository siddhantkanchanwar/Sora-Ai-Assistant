import zipfile, wave, numpy as np, os, sys, hashlib
z=zipfile.ZipFile('Sora-0.3.apk')
def gap(ms):return bytes(int(22050*ms/1000)*2)
def prompt(lang,keys):
 x=gap(150)
 for k in keys.split():
  x+=z.read('assets/prompts/'+lang+'/'+k+'.pcm')
  x+=gap(130 if len(k)==1 else 170 if k=='ending' else 350)
 return x
def save(f,x):
 with wave.open(f+'.wav','wb') as w:
  w.setparams((1,2,22050,len(x)//2,'NONE',''));w.writeframes(x)
 print(f,round(len(x)/44100,2),'s',flush=True)
for lang in ['en','hi']:
 for n in z.namelist():
  if n.startswith('assets/prompts/'+lang+'/') and n.endswith('.pcm'):
   a=np.frombuffer(z.read(n),dtype='<i2')
   assert len(a)>2205 and np.max(abs(a))>5000 and np.max(abs(a))<32767,n
 test=prompt(lang,'test demo')
 who=prompt(lang,'who2')
 review=prompt(lang,'mom ending 0 1 4 7 sim2 confirm')
 save(lang+'-test',test)
 save(lang+'-sim',who)
 save(lang+'-readback',review)
 save('Sora-'+lang,test+gap(300)+who+gap(300)+review)
 print(lang,'WPM',round((15 if lang=='en' else 18)*60*44100/len(test)))
print('checking zip and models...',flush=True)
assert z.testzip()==None
for path in ['assets/voices/en.onnx','assets/voices/hi.onnx','assets/model/am/final.mdl','assets/hi/am/final.mdl']:
 assert z.read(path)==open(path,'rb').read()
print('verified all packaged files and model bytes')
