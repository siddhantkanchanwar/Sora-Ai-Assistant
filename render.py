from speak import *
import pathlib
lines=[s.strip().split('|') for s in open('prompts.txt')]
lines+=list(zip([str(i) for i in range(10)],'zero one two three four five six seven eight nine'.split(),'शून्य एक दो तीन चार पाँच छह सात आठ नौ'.split()))
for lang in ['en','hi']:
 v=voice(lang)
 d=pathlib.Path('assets/prompts')/lang;d.mkdir(parents=True,exist_ok=True)
 for key,en,hi in lines:
  path=d/(key+'.pcm')
  if path.exists():continue
  text=en if lang=='en' else hi
  a=v.generate(text,sid=0,speed=(.74 if lang=='en' else .79) if not key.isnumeric() else .85)
  assert a.sample_rate==22050
  x=np.asarray(a.samples)
  nonzero=np.where(abs(x)>.005)[0]
  x=x[max(0,nonzero[0]-1300):nonzero[-1]+2400]
  x=x*(.81/np.max(abs(x)))
  print(lang, key,round(len(x)/22050,2),int(len(text.split())*60*22050/len(x)),flush=True)
  path.write_bytes((x*32767).astype('<i2').tobytes())
