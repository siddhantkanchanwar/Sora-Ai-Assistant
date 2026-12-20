import os,json,vosk,subprocess
import numpy as np
out=open("recognized.tsv","w")
import wave
vosk.SetLogLevel(-1)
for lang,cmds in [('model',{'wake':'Hello Sora','sim':'On sim two','name':'Mom','full':'Hello Sora call mom using sim two','partial':'Hello Sora call mom','cancel':'Cancel','confirm':'Yes confirm','other':'Call Dad on sim one'}),('hi',{'wake':'हेलो सोरा','sim':'सिम दो से','name':'मम्मी','full':'हेलो सोरा मम्मी को सिम दो से कॉल करो','confirm':'हाँ पक्का','cancel':'नहीं'})]:
 m=vosk.Model('assets/'+lang)
 hi=lang=='hi'
 g=['[unk]']+(['हेलो सोरा','हैलो सो रा','हेलो सारा','हां पक्का','नहीं','रद्द'] if hi else ['hello so ra call','hello sara call','yes confirm','no','cancel','from sim one','on sim two','on sim one','from sim two','using sim one','using sim two','with sim one','with sim two'])
 for name in (['मम्मी','पापा','राहुल'] if hi else ['mom','dad','rahul','aman','sid','amit','papa','brother','sister','sara','mummy','uncle','bro','neha','riya','sam','alex','david','james']):
  if m.vosk_model_find_word(name)<0:continue
  g+=[name,name+' को सिम एक से कॉल करो',name+' को सिम दो से कॉल करो'] if hi else [name,'call '+name+' using sim one','call '+name+' on sim two']

 for k,s in cmds.items():
  fn='inputs/'+lang+k
  audio=open(fn+".raw","rb").read()
  r=vosk.KaldiRecognizer(m,16000,json.dumps(g,ensure_ascii=False));r.SetWords(True)
  for i in range(0,len(audio),3200):
   if r.AcceptWaveform(audio[i:i+3200]):
    o=json.loads(r.Result())
    if not o.get('text'):continue
    words=o['result']
    text=o['text']
    if text.startswith('[unk] ') and words[0]['end']-words[0]['start']<.25:
     text=text[6:];words=words[1:]
    if text.startswith(('hello ','हेलो ','हैलो ')):
     words=words[3 if text.startswith(('hello so ra','हेलो सो रा','हैलो सो रा')) else 2:]
    assert all(w['conf']>=(.75 if k in ('confirm','cancel') else .42) for w in words),o
    print(lang+k,text,sep='\t',file=out)
    print(fn,o['text'],[(w['word'],round(w['conf'],2),round(w['end']-w['start'],2)) for w in o['result'] if w['conf']<.75 or w['word']=='[unk]'],flush=True)
