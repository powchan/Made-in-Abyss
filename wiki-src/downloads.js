// The list comes from a release manifest, with one row per tested loader.
function mountBuildChooser(){
    const box=by('build-chooser')
    if(!box)return
    const packages=DB.downloads
    const version=by('build-minecraft'),loader=by('build-loader')
    const release=packages[0].version
    const base='https://github.com/powchan/Made-in-Abyss/releases/download/v'+release+'/'
    const prefix=base+'Made-in-Abyss-'+release+'-'
    by('build-guide').href=DB.web?prefix+'Guide.pdf':'来自深渊-探窟入门.pdf'
    by('build-wiki').textContent=DB.web?'离线 Wiki':'在线 Wiki'
    by('build-wiki').href=DB.web?prefix+'Wiki.zip':'https://powchan.github.io/made-in-abyss/wiki/'
    const read=(key,fallback)=>{
        try{return sessionStorage.getItem('deepwell.download.'+key)||fallback}catch{return fallback}
    }
    const save=(key,value)=>{
        try{sessionStorage.setItem('deepwell.download.'+key,value)}catch{}
    }
    let preferred=read('loader','fabric')
    const games=Array.from(new Set(packages.map(x=>x.game)))
    for(const game of games) version.add(new Option(game,game))
    version.value=[read('game','1.20.4'),'1.20.4',games[0]].find(game=>games.includes(game))
    const options=()=>packages.filter(x=>x.game===version.value)
    function show(){
        const row=options().find(x=>x.loader===loader.value)
        const name=row.filename,forge=row.loader==='forge'
        by('build-java').textContent='Java '+row.java
        by('build-file').textContent=name
        by('build-sha').textContent=row.sha256
        by('build-jar').href=base+name
        by('build-jar').setAttribute('aria-label','下载 '+name)
        by('build-loader-link').textContent=(forge?'Forge ':'Fabric Loader ')+row.loader_version
        by('build-loader-link').href=forge?
            'https://files.minecraftforge.net/net/minecraftforge/forge/index_'+row.game+'.html':
            'https://fabricmc.net/use/installer/'
        const dep=by('build-api')
        dep.hidden=forge
        if(forge){
            dep.removeAttribute('href')
            dep.textContent=''
        }else{
            dep.href='https://modrinth.com/mod/fabric-api/version/'+row.api_id
            dep.textContent='Fabric API '+row.api
        }
        by('build-steps').textContent=forge?
          '用 Forge 启动。把模组 JAR 放进该实例的 mods 文件夹。':
          '用 Fabric 启动。把模组 JAR 和对应版本的 Fabric API 一起放入 mods 文件夹。'
        by('build-legacy').hidden=!row.game.startsWith('1.19')
        const warning=by('build-specific')
        let message=''
        if(forge){
            if(['1.19','1.19.1','1.19.2'].includes(row.game))
                message='新建世界时等数据包加载完再点“创建新的世界”。刚打开界面就按回车，可能漏加载深渊维度。'
            if(row.game==='1.21')
                message='建议使用实测的 Forge '+row.loader_version+'。Forge 51.0.33 的空白独立服在本机偶尔无法正常退出。'
            if(row.game==='1.21.3')
                message='Forge '+row.loader_version+' 可能提示 forge:bucket_milk 缺少贴图。未装本模组时也复现了这条警告。'
        }
        warning.hidden=!message
        warning.textContent=message
    }
    function changeGame(){
        const variants=options()
        loader.replaceChildren()
        for(const row of variants)loader.add(new Option(row.loader==='forge'?'Forge':'Fabric',row.loader))
        loader.value=variants.some(x=>x.loader===preferred)?preferred:variants[0].loader
        loader.disabled=variants.length===1
        by('build-limit').textContent=loader.disabled?'本版仅提供 '+loader.selectedOptions[0].textContent:''
        show()
    }
    version.addEventListener('change',()=>{save('game',version.value);changeGame()})
    loader.addEventListener('change',()=>{preferred=loader.value;save('loader',preferred);show()})
    changeGame()
}
