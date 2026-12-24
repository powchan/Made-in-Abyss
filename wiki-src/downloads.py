"""Installation controls are filled from the same per-artifact release manifest."""
from pathlib import Path
import json, os, re

def catalog():
    path=Path(__file__).with_name('distributions.json')
    if os.environ.get('DEEPWELL_DRAFT')=='1':
        path=path.parent.parent/'.cache/matrix/downloads-preview.json'
    versions=json.loads(path.read_text('utf8'))
    builds=json.loads((Path(__file__).resolve().parents[1]/'ports/versions.json').read_text('utf8'))
    seen=set()
    for row in versions:
        assert re.fullmatch(r"1\.\d+(?:\.\d+)?",row['game'])
        assert row['version']=='2.1.0'
        assert row['loader'] in ('fabric','forge')
        assert (row['game'],row['loader']) not in seen
        seen.add((row['game'],row['loader']))
        build=builds[row['game']]
        if row['loader']=='fabric':
            assert build['api']==row['api'] and build['loader']==row['loader_version']
            assert re.fullmatch('[A-Za-z0-9]{8}',build['api_id'])
            row['api_id']=build['api_id']
        else:
            assert build['forge']==row['loader_version']
        assert row['filename']==f"Made-in-Abyss-{row['game']}-{row['loader'].capitalize()}-{row['version']}.jar"
        assert re.fullmatch('[a-f0-9]{64}',row['sha256'])
        assert bool(row['api'])==(row['loader']=='fabric')
    assert ('1.20.4','fabric') in seen
    return versions

def chooser():
    return '''<section id="build-chooser" aria-label="选择模组版本">
        <div class="bv-top"><strong>下载适合你的版本</strong><a href="#guide-install">查看安装教程 ↗</a></div>
        <div class="bv-fields">
          <label for="build-minecraft">Minecraft <select id="build-minecraft"></select></label>
          <label for="build-loader">加载器 <select id="build-loader"></select></label>
          <span id="build-java"></span>
          <a id="build-jar" class="bv-jar"><svg class="si" width="17" height="17" viewBox="0 0 24 24" aria-hidden="true"><path d="M12 3v12m-5-5 5 5 5-5M4 15v5h16v-5"/></svg>下载 JAR</a>
        </div>
        <div aria-live="polite" aria-atomic="true">
          <div class="bv-hints"><span id="build-limit"></span><a id="build-loader-link" target="_blank" rel="noopener"></a><a id="build-api" target="_blank" rel="noopener"></a></div>
          <div class="bv-note" id="build-steps"></div>
          <div class="bv-note" id="build-specific" hidden></div>
          <div class="bv-note" id="build-legacy" hidden>1.19 系列用探窟刷。工作台同一列从上到下放羽毛、铜锭、木棍。<a href="#brush">查看发掘方法</a></div>
        </div>
        <div class="bv-tail">
          <details><summary><span id="build-file"></span><span class="bv-verify">查看校验值</span></summary><span>SHA-256　</span><code id="build-sha"></code></details>
          <div class="bv-docs">
            <svg class="si" width="16" height="16" aria-hidden="true"><use href="#g-book"/></svg>
            <a id="build-guide" target="_blank" rel="noopener">入门手册 PDF</a>
            <a id="build-wiki" target="_blank" rel="noopener"></a>
          </div>
        </div>
    </section>'''
