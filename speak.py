import sherpa_onnx as so, numpy as np, wave, time, sys, os
def voice(lang):
 d='assets/voices/'
 model=so.OfflineTtsVitsModelConfig(model=d+lang+'.onnx',tokens=d+lang+'.txt',data_dir=d+'espeak-ng-data',noise_scale=0.48,noise_scale_w=0.45)
 return so.OfflineTts(so.OfflineTtsConfig(model=so.OfflineTtsModelConfig(vits=model,num_threads=3),max_num_sentences=1,silence_scale=0.8))
def save(path,a,sr=22050):
 x=np.array(a); print(path, 'seconds',round(len(x)/sr,2),'peak',np.max(abs(x)),flush=True)
 with wave.open(path,'wb') as w:
  w.setparams((1,2,sr,len(x),'NONE',''))
  w.writeframes((np.clip(x,-1,1)*30000).astype('<i2').tobytes())
if __name__=='__main__':
 for lang in ['en','hi']:
  v=voice(lang)
  for i,s in enumerate(['Hi, I am Sora. I can help you make a call.', 'I heard sim two. Who should I call?', 'Mom. Number ending in one, two, three, four. On sim two. Say yes confirm, or cancel.', 'Call Rahul using sim two.'] if lang=='en' else ['नमस्ते, मैं सोरा हूँ। मैं कॉल करने में आपकी मदद कर सकती हूँ।','सिम दो से किसे कॉल करूँ?', 'मम्मी। आखिरी अंक एक, दो, तीन, चार। सिम दो से। हाँ पक्का बोलें या नहीं।']):
   t=time.time(); a=v.generate(s,sid=0,speed=.88);save(lang+str(i)+'.wav',a.samples,a.sample_rate); print('time',round(time.time()-t,2))
