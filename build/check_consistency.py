# -*- coding: utf-8 -*-
import re
from pathlib import Path
from docx import Document

BASE = Path(r'D:\ai\sock-brand')
FILES = {
    'SRS': BASE / '袜业品牌SaaS平台_需求规格说明书_V1.0.docx',
    'TECH': BASE / '袜业品牌SaaS平台_技术方案与报价_V1.0.docx',
    'MANUAL': BASE / '袜业品牌SaaS平台_用户使用手册_V1.0.docx',
}
ENDS = ['平台运营端', 'PC 品牌官网', 'PC 租户后台', '微信公众号', '小程序用户端',
        'H5 分享页', '仓库发货端', '渠道商端', '供应商端', '独立 App']


def text_of(path):
    d = Document(str(path))
    parts = [p.text for p in d.paragraphs]
    for t in d.tables:
        for row in t.rows:
            for c in row.cells:
                parts.append(c.text)
    return '\n'.join(parts)


for key, path in FILES.items():
    txt = text_of(path)
    nums = [int(m) for m in re.findall(r'表(\d+)\s', txt)]
    uniq = sorted(set(nums))
    ok = uniq == list(range(1, len(uniq) + 1))
    missing = [e for e in ENDS if e not in txt]
    print('%-6s tables=%2d seq_ok=%s chars=%d project_ok=%s missing_ends=%s'
          % (key, len(uniq), ok, len(txt), '袜业品牌SaaS平台' in txt, missing))

t = text_of(FILES['TECH'])
print('days405=', '405' in t, 'price_low=', '607500' in t, 'price_high=', '891000' in t)
s = text_of(FILES['SRS'])
print('SRS_framework_leak=', any(w in s for w in ('Spring', 'MySQL', 'Redis', 'Vue')))
print('SRS_gb=', all(g in s for g in ('GB 5296.4', 'GB/T 29862', 'GB 18401', 'GB 31701'))
      if 'GB/T 29862' in s else 'check-manually')
print('MANUAL_toc_path_ok=', s.count('进入路径') , 'paths in manual=', text_of(FILES['MANUAL']).count('进入路径'))
