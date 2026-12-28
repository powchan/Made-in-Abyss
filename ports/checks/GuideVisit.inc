    private int leaf;
    private int excess;
    protected void step(MinecraftClient client) throws Exception {
        if(client.getOverlay()!=null)return;
        if(phase==0){
            if(!(client.currentScreen instanceof TitleScreen))return;
            Files.createDirectories(results);
            var notes=new Notebook(3.5F,6,1.5F,0x00555555,89,8,true);
            client.setScreen(notes);
            next(18);return;
        }
        if(!(client.currentScreen instanceof Notebook book))return;
        if(phase==1){
            if(leaf==0){
                checkType(client);
                require(book.keyPressed(GLFW.GLFW_KEY_HOME,0,0),"No home key");
            }
            photo(client,String.format(java.util.Locale.ROOT,"guide-%02d",leaf+1));
            if(++leaf<Notebook.PAGES){
                require(book.keyPressed(GLFW.GLFW_KEY_RIGHT,0,0),"No right arrow");
                wait=9;frame=0;
            }else{
                require(book.keyPressed(GLFW.GLFW_KEY_6,0,0),"No route tab");
                next(9);
            }
        }else if(phase==2){
            var targets=book.children().stream().filter(o->o instanceof ButtonWidget)
                    .map(o->(ButtonWidget)o).filter(b->b.visible && b.getWidth()==45).toList();
            require(targets.size()==7,"Missing travel buttons "+targets.size());
            targets.get(4).onPress();
            next(10);
        }else{
            photo(client,"jump-sea");
            var msg=leaf+" pages; "+excess+" overflows. Clicked layer V from the contents.";
            Deepwell.LOG.info("[PLAYTEST] {}",msg);
            Files.writeString(results.resolve("PASS.txt"),msg);
            stop=true;client.scheduleStop();
        }
    }
    private void size(MinecraftClient client,String key,int width,int limit,Object... args){
        var title=net.minecraft.text.Text.translatable(key,args);
        var renderer=client.textRenderer;
        int n=renderer.wrapLines(title,width).size();
        if(n>limit||title.getString().equals(key)){
            Deepwell.LOG.info("[PLAYTEST] SIZE {} got {} allowed {} width {} natural {}",key,n,limit,width,renderer.getWidth(title));
            excess++;
        }
    }
    private void checkType(MinecraftClient mc){
        String k="deepwell.book.";
        for(int i=0;i<Notebook.PAGES;i++)size(mc,k+i,226,1);
        for(int i=0;i<6;i++)size(mc,k+"tab."+i,44,1);
        for(int i=0;i<5;i++)size(mc,k+"rank"+i,254,2);
        for(String name:"start advanced dig mail cook instruments".split(" "))size(mc,k+name,278,6,8);
        for(String name:"route refuge village forest spines shell scale price display cities ambush depth farm tame suit runestone chest map".split(" "))size(mc,k+name,254,4);
        size(mc,k+"measure",278,4);size(mc,k+"rise",278,4,"3.5","6","1.5");size(mc,k+"rest",278,2);
        size(mc,k+"ascent",278,5);size(mc,k+"normal",278,4);size(mc,k+"strict",278,4);size(mc,k+"cleanse",278,2);
        size(mc,k+"hover",278,1);size(mc,k+"index",278,1,14,7);
        for(int i=19;i<Notebook.PAGES;i++)for(int j=0;j<3;j++)size(mc,k+"page."+i+"."+j,254,4);
        for(Stratum layer:Stratum.values()){
            size(mc,k+"area."+layer.id,120,1);
            size(mc,layer==Stratum.CITY?"deepwell.book.city_short":layer.key(),Notebook.DEPTH_X-Notebook.AREA_X-4,1);
            int span=mc.textRenderer.getWidth(layer.top()+" ~ "+layer.bottom());
            if(span>Notebook.NOTE_X-Notebook.DEPTH_X-4){
                Deepwell.LOG.info("[PLAYTEST] SIZE height {} is {} wide",layer.id,span);
                excess++;
            }
            size(mc,"deepwell.note."+layer.id,78,1);
            size(mc,"deepwell.route."+layer.id,211,1);
        }
    }
}
