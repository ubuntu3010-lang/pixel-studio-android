"""Rebuild the ten static home pages and their sitemap with python3 tools/site.py."""
from html import escape
import json
from pathlib import Path
import re

tools = Path(__file__).resolve().parent
docs = tools.parent / 'docs'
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


def render(code, words):
    assert len(words) == 44 and words[0] == code and all(words)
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
        'applicationCategory': 'UtilitiesApplication', 'operatingSystem': 'Android 7+',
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
    html = html.replace('@LANG@',locale(code)).replace('@SHORT@',code.upper())
    html = html.replace(f'<option value="{code}"', f'<option selected value="{code}"')
    html = html.replace('title="Live"', f'title="{escape(words[14])}"').replace('title="Schedule"', f'title="{escape(words[16])}"')
    return re.sub(r'data-t="(\d+)">', lambda m: m[0] + escape(words[int(m[1])]), html)


for lang, text in translations.items():
    page = docs / ('index.html' if lang == 'en' else path(lang))
    page.write_text(render(lang, text), encoding='utf-8')
entries = '\n'.join(f'  <url><loc>{url(c)}</loc></url>' for c in languages)
(docs / 'sitemap.xml').write_text(
    '<?xml version="1.0" encoding="UTF-8"?>\n'
    '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">\n'
    + entries + '\n</urlset>\n', encoding='utf-8')
