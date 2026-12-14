"""Run inside the phone's Eta Linux environment. No install or push."""
import os,re,subprocess as sp,sys,time,json,hashlib
from pathlib import Path
os.chdir(Path(__file__).resolve().parent.parent)
def git(*args):
    return sp.check_output(['git',*args],text=True).strip()
def require(ok,msg):
    if not ok: raise SystemExit(msg)
def clean():
    require(git('branch','--show-current')=='yi' and not git('status','--porcelain'),'请先在 yi 分支检查并提交改动')
def code():
    return int(re.search(r'(?m)^\s*versionCode\s*=\s*(\d+)',Path('app/build.gradle.kts').read_text())[1])
def verify():
    entries=json.loads(Path('yi/features.json').read_text())
    require(entries,'缺少检查项')
    for file,strings in entries.items():
        path=Path(file)
        require(path.is_file() and path.stat().st_size>0,'缺少 '+file)
        for s in strings:
            require(s in path.read_text(),file+' 缺少 '+s)
    require(not git('ls-files','-u'),'存在未解决冲突')
    print('通过检查：',len(entries),'个文件，版本',code())
def snapshot():
    clean()
    verify()
    dest=Path('/workspace/eta-work')/('backup-'+str(code())+'-'+git('rev-parse','--short','HEAD'))
    dest.mkdir(exist_ok=True)
    base=git('rev-list','--max-parents=0','HEAD').splitlines()[0]
    git('diff','--binary',base,'HEAD','--output='+str(dest/'full.patch'))
    git('archive','-o',str(dest/'source.tar.gz'),'HEAD')
    (dest/'commit.txt').write_text(git('rev-parse','HEAD')+'\n')
    print(dest)
def bump():
    clean()
    path=Path('app/build.gradle.kts')
    text=path.read_text()
    m=re.search(r'versionName = "(\d+\.\d+\.)(\d+)"',text)
    require(m,'缺少三段式版本')
    new=m[1]+str(int(m[2])+1)
    today=int(time.strftime('%Y%m%d',time.gmtime(time.time()+8*3600))+'01')
    n=max(today,code()+1)
    path.write_text(text.replace(m[0],'versionName = "'+new+'"').replace('versionCode = '+str(code()),'versionCode = '+str(n)))
    print(new,n)
if __name__=='__main__':
    args=sys.argv[1:]
    if args==['check']:verify()
    elif args==['save']:snapshot()
    elif args==['bump']:bump()
    elif args==['build']:
        snapshot()
        sp.run(['sh','yi/build.sh'],check=True)
    else:raise SystemExit('yi.py check | save | bump | build')
