"""Parse Uthara masapanchangam pages (Firecrawl JSON) into pirannaal fixtures:
   me_year,month_index,star_index,date(yyyy-mm-dd)"""
import json, re, sys, glob
sys.stdout.reconfigure(encoding='utf-8')

STARS = ["അശ്വതി","ഭരണി","കാർത്തിക","രോഹിണി","മകയിരം","തിരുവാതിര","പുണർതം","പൂയം","ആയില്യം","മകം","പൂരം","ഉത്രം","അത്തം","ചിത്തിര","ചോതി","വിശാഖം","അനിഴം","തൃക്കേട്ട","മൂലം","പൂരാടം","ഉത്രാടം","തിരുവോണം","അവിട്ടം","ചതയം","പൂരുരുട്ടാതി","ഉത്രട്ടാതി","രേവതി"]
MONTHS = ["ചിങ്ങം","കന്നി","തുലാം","വൃശ്ചികം","ധനു","മകരം","കുംഭം","മീനം","മേടം","ഇടവം","മിഥുനം","കർക്കടകം"]
ALIASES = {"മകീര്യം":"മകയിരം","മകയീരം":"മകയിരം","പുണര്‍തം":"പുണർതം","കർക്കിടകം":"കർക്കടകം","കര്‍ക്കിടകം":"കർക്കടകം",
           "തിരുവാതിര":"തിരുവാതിര","പൂരോരുട്ടാതി":"പൂരുരുട്ടാതി","പൂരൂരുട്ടാതി":"പൂരുരുട്ടാതി","ഉതൃട്ടാതി":"ഉത്രട്ടാതി","ഉത്തൃട്ടാതി":"ഉത്രട്ടാതി",
           "ഉത്രട്ടാതി":"ഉത്രട്ടാതി","വിശാഖം":"വിശാഖം","തൃക്കേട്ട":"തൃക്കേട്ട","ആയില്ല്യം":"ആയില്യം","കാര്‍ത്തിക":"കാർത്തിക",
           "കർക്കടകം":"കർക്കടകം","മിഥുനം":"മിഥുനം","കുംഭം":"കുംഭം"}

def norm(s):
    s = s.replace('‍', '').replace('‌', '')
    for a, b in [("ര്‍","ർ"),("ന്‍","ൻ"),("ല്‍","ൽ"),("ള്‍","ൾ"),("ണ്‍","ൺ"),("ര്","ർ") ]:
        if a == "ര്": continue
        s = s.replace(a, b)
    return s

def idx(name, table):
    n = norm(name.strip())
    n = norm(ALIASES.get(n, n))
    for i, t in enumerate(table):
        if norm(t) == n: return i
    return None

rows = set()
problems = []
for f in sys.argv[1:]:
    md = json.load(open(f, encoding='utf-8')).get('markdown', '')
    md = norm(md)
    cur = None  # (date, me, month)
    for raw in md.split('\n'):
        line = raw.strip().strip('*').strip()
        m = re.match(r'തീയതി\s*:\s*(\d{1,2})-(\d{1,2})-(\d{4})\s*\(?\s*(\d{4})\s+(\S+)\s+(\d{1,2})', line)
        if m:
            d, mo, y, me, mname, mday = m.groups()
            mi = idx(mname, MONTHS)
            if mi is None: problems.append(('month', mname)); cur = None; continue
            cur = (f"{y}-{int(mo):02d}-{int(d):02d}", int(me), mi)
            continue
        if cur and (line.startswith('പിറന്നാൾ') or line.startswith('പിറന്നാള്')):
            body = line.split(':', 1)[1].strip() if ':' in line else ''
            if body.startswith('ഇല്ല'):
                # "ഇല്ല (X നക്ഷത്രത്തിന്റെ പിറന്നാൾ ആചരിക്കേണ്ടത് <month> N ആണ്)" -> skip; the target day lists it.
                continue
            for name in re.split(r'[,،、]| ഉം |\s+-\s+', body):
                name = name.strip().strip('.').strip()
                if not name: continue
                name = re.sub(r'\(.*?\)', '', name).strip()
                si = idx(name, STARS)
                if si is None: problems.append(('star', name, cur)); continue
                rows.add((cur[1], cur[2], si, cur[0]))

for r in sorted(rows, key=lambda r: r[3]):
    print(f"{r[0]},{r[1]},{r[2]},{r[3]}")
for p in problems[:30]:
    print('#PROBLEM', p, file=sys.stderr)
print(f'#rows {len(rows)} problems {len(problems)}', file=sys.stderr)
