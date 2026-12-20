import numpy as np,pathlib,subprocess
for line in open('render.log'):
 lang,key,duration,wpm=line.split()
 if float(wpm)<155:continue
 p=pathlib.Path('assets/prompts')/lang/(key+'.pcm')
 speed=max(.78,150/float(wpm))
 audio=subprocess.check_output(['ffmpeg','-loglevel','error','-f','s16le','-ar','22050','-ac','1','-i',str(p),'-af','atempo='+str(speed),'-f','s16le','-'])
 p.write_bytes(audio)
 print(p,round(len(audio)/44100,2),flush=True)
