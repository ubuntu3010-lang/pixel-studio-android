"""Rebuild the localized home and comparison pages and their sitemap with python3 tools/site.py."""
from html import escape
import json
from pathlib import Path
import re

tools = Path(__file__).resolve().parent
docs = tools.parent / 'docs'
comparison = json.loads((tools / 'comparison.json').read_text(encoding='utf-8'))
form = 'https://docs.google.com/forms/d/e/1FAIpQLSc7B40K_mjGKd1t7zZAfNli7tuU0CBrWpmsRViS_MTp_8k-Xw/viewform'
base = 'https://ubuntu3010-lang.github.io/pixel-studio-android/'
template = (tools / 'site-source.html').read_text(encoding='utf-8')
source = (docs / 'site/copy.js').read_text(encoding='utf-8')
translations = json.loads(source.split('=', 1)[1].strip().rstrip(';'))
languages = dict(re.findall(r'<option value="([a-z]+)" lang="[a-z]+">([^<]+)</option>', template))
assert languages.keys() == translations.keys()
apk = re.search(r'href="([^"]+/PixelStudio-[^"]+\.apk)"', template).group(1)


def locale(code):
    return 'zh-Hans' if code == 'zh' else code


def path(code):
    return './' if code == 'en' else code + '.html'


def url(code):
    return base if code == 'en' else base + path(code)


def compare_path(code):
    return 'compare.html' if code == 'en' else 'compare-' + code + '.html'


def render(code, words):
    assert len(words) == 58 and words[0] == code and all(words)
    title, summary = map(escape, words[34:36])
    meta = [
        f'<title>{title}</title>',
        f'<meta name="description" content="{summary}">',
        f'<link rel="canonical" href="{url(code)}">',
        *[f'<link rel="alternate" hreflang="{locale(c)}" href="{url(c)}">' for c in languages],
        f'<link rel="alternate" hreflang="x-default" href="{base}">',
        '<meta property="og:type" content="website">',
        f'<meta property="og:url" content="{url(code)}">',
        f'<meta property="og:title" content="{title}">',
        f'<meta property="og:description" content="{summary}">',
        f'<meta property="og:image" content="{base}site/cover.png">',
        '<meta property="og:image:alt" content="Pixel Studio">',
        '<meta name="twitter:card" content="summary_large_image">',
    ]
    app = {
        '@context': 'https://schema.org', '@type': 'SoftwareApplication',
        'name': 'Pixel Studio', 'url': url(code), 'description': words[35],
        'softwareVersion': '1.0-alpha.24', 'applicationCategory': 'UtilitiesApplication', 'operatingSystem': 'Android 7+',
        'downloadUrl': apk, 'image': base + 'site/mark.png',
        'inLanguage': [locale(c) for c in languages],
        'offers': {'@type': 'Offer', 'price': '0', 'priceCurrency': 'EUR'},
    }
    meta.append('<script type="application/ld+json">' + json.dumps(app, ensure_ascii=False).replace('<',r'\u003c') + '</script>')
    links = []
    for c, name in languages.items():
        current = ' aria-current="page"' if c == code else ''
        links.append(f'<a href="{path(c)}" hreflang="{locale(c)}" lang="{locale(c)}"{current}>{name}</a>')
    html = template.replace('@METADATA@','\n'.join(meta)).replace('@LANGUAGES@','\n'.join(links))
    tracks = []
    for c, name in languages.items():
        default = ' default' if c == code and c != 'fr' else ''
        tracks.append(f'<track kind="subtitles" srclang="{locale(c)}" label="{name}" src="site/captions/{c}.vtt"{default}>')
    html = html.replace('@TRACKS@', '\n'.join(tracks))
    google_lang = 'zh-CN' if code == 'zh' else code
    html = html.replace('@FORM@', form + '?hl=' + google_lang).replace('@FEEDBACK@', escape(words[26]))
    html = html.replace('@COMPARE@', compare_path(code))
    html = html.replace('@LANG@',locale(code)).replace('@SHORT@',code.upper())
    html = html.replace(f'<option value="{code}"', f'<option selected value="{code}"')
    html = html.replace('title="Live"', f'title="{escape(words[14])}"').replace('title="Schedule"', f'title="{escape(words[16])}"')
    return re.sub(r'data-t="(\d+)">', lambda m: m[0] + escape(words[int(m[1])]), html)


def render_comparison(code, words):
    lines = [escape(line) for line in comparison[code]]
    assert len(lines) == 22 and comparison[code][0] == words[49]
    home, here = path(code), base + compare_path(code)
    title, summary = lines[:2]
    alternates = '\n'.join(
        f'<link rel="alternate" hreflang="{locale(c)}" href="{base}{compare_path(c)}">'
        for c in languages)
    links = []
    for c, name in languages.items():
        current = ' aria-current="page"' if c == code else ''
        links.append(f'<a href="{compare_path(c)}" hreflang="{locale(c)}" lang="{locale(c)}"{current}>{name}</a>')
    rows = []
    for i in (5, 2, 8, 11):
        rows.append(f"""<section class="pair">
<h2>{lines[i]}</h2>
<div><h3>Pixel Studio</h3><p>{lines[i+1]}</p></div>
<div><h3>iPixel Color</h3><p>{lines[i+2]}</p></div>
</section>""")
    mark = '<img src="site/mark.svg" width="36" height="36" alt="">Pixel Studio'
    return f"""<!doctype html>
<html lang="{locale(code)}"><head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<title>{title}</title>
<meta name="description" content="{summary}">
<link rel="canonical" href="{here}">
{alternates}
<link rel="alternate" hreflang="x-default" href="{base}compare.html">
<meta property="og:type" content="article"><meta property="og:title" content="{title}">
<meta property="og:description" content="{summary}"><meta property="og:url" content="{here}">
<meta property="og:image" content="{base}site/cover.png">
<link rel="icon" href="site/mark.svg" type="image/svg+xml">
<link rel="stylesheet" href="site/style.css?v=28"></head><body>
<header><nav><a class="brand" href="{home}">{mark}</a>
<a href="#languages" lang="{locale(code)}" aria-label="{escape(words[32])}">{code.upper()}</a>
<a class="small" href="{home}#download">{escape(words[3])}</a></nav></header>
<main class="comparison">
<div class="intro"><h1>{title}</h1><p>{summary}</p>
<ol class="routine">
<li><time>07:30</time>{lines[19]}</li>
<li><time>07:32</time>{lines[20]}</li>
<li><time>22:16</time>{lines[21]}</li>
</ol>
<div class="actions"><a class="cta" href="{home}?mode=timer">{lines[17]}</a>
<a class="text" href="{home}#ipixel-color">{lines[18]}</a></div></div>
{''.join(rows)}
<section class="sources"><h2>{lines[14]}</h2><p>{lines[15]}</p>
<div class="more">
<a href="https://github.com/ubuntu3010-lang/pixel-studio-android/releases/tag/v1.0-alpha.24">Pixel Studio Alpha 24</a>
<a href="https://play.google.com/store/apps/details?id=com.wifiled.ipixels&amp;hl={code}">iPixel Color · Google Play</a>
<a href="https://www.lampa.it/pdf/9/95/95780-M-01.pdf?t=1734591086#page=2">{lines[16]} · PDF</a>
</div></section></main>
<footer><a class="brand" href="{home}">{mark}</a><a href="{home}#feedback">{escape(words[4])}</a></footer>
<div id="languages" class="languages">{''.join(links)}</div>
</body></html>
"""


addresses = []
for lang, text in translations.items():
    page = docs / ('index.html' if lang == 'en' else path(lang))
    page.write_text(render(lang, text), encoding='utf-8')
    (docs / compare_path(lang)).write_text(render_comparison(lang, text), encoding='utf-8')
    addresses.extend([url(lang), base + compare_path(lang)])
entries = '\n'.join(f'  <url><loc>{address}</loc><lastmod>2026-12-31</lastmod></url>' for address in addresses)
(docs / 'sitemap.xml').write_text(
    '<?xml version="1.0" encoding="UTF-8"?>\n'
    '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n'
    + entries + '\n</urlset>\n', encoding='utf-8')
