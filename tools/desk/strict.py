"""셰이더를 크롬(ANGLE)의 WebGL2로 엮어 본다. PC 드라이버가 눈감아 주는 ES 3.0 규칙 위반을 기기에 가기 전에 찾는다.
쓰는 법: GLSL_DUMP=build/glsl bash tools/desk/desk.sh run takes 320x640 night && python tools/desk/strict.py build/glsl"""
import glob, html, json, os, re, subprocess, sys, tempfile
d = sys.argv[1]; names = sorted({os.path.splitext(os.path.basename(f))[0] for f in glob.glob(d + '/*.vert')})
progs = [[n, open(f'{d}/{n}.vert', encoding='utf8').read(), open(f'{d}/{n}.frag', encoding='utf8').read()] for n in names]
page = '<meta charset=utf8><pre id=o></pre><script>const P=' + json.dumps(progs).replace('</', '<\\/') + ''';
const g=document.createElement('canvas').getContext('webgl2');let out='';if(!g)out='no webgl2';else{out='vertex uniforms '+g.getParameter(g.MAX_VERTEX_UNIFORM_VECTORS)+'\\n';for(const[n,v,f]of P){const s=(t,x)=>{const q=g.createShader(t);g.shaderSource(q,x);g.compileShader(q);return q};const a=s(g.VERTEX_SHADER,v),b=s(g.FRAGMENT_SHADER,f),p=g.createProgram();g.attachShader(p,a);g.attachShader(p,b);g.linkProgram(p);
const l=[g.getShaderInfoLog(a),g.getShaderInfoLog(b),g.getProgramInfoLog(p)].filter(Boolean).join(' | ');out+=(g.getProgramParameter(p,g.LINK_STATUS)?'ok   ':'FAIL ')+n+' '+(g.getProgramParameter(p,g.LINK_STATUS)?'':l)+'\\n'}}document.getElementById('o').textContent=out</script>'''
tmp = tempfile.mkdtemp(); f = os.path.join(tmp, 'p.html'); open(f, 'w', encoding='utf8').write(page)
chrome = next(c for c in (r'C:\Program Files\Google\Chrome\Application\chrome.exe', r'C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe') if os.path.exists(c))
r = subprocess.run([chrome, '--headless=new', '--user-data-dir=' + os.path.join(tmp, 'profile'), '--enable-unsafe-swiftshader', '--virtual-time-budget=20000', '--dump-dom', 'file:///' + f.replace('\\', '/')], capture_output=True, timeout=110)
m = re.search(r'<pre id="?o"?>(.*?)</pre>', r.stdout.decode('utf8', 'replace'), re.S); sys.stdout.reconfigure(encoding='utf8'); t = html.unescape(m.group(1)) if m else 'no answer'; print(t); sys.exit('FAIL' in t or 'ok' not in t)
