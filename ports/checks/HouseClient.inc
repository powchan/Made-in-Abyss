    private int step;
    private void nextAction(){timer=0;step++;}
    private void mouse(MinecraftClient mc,int x,int y,int button){
        var s=mc.currentScreen;
        if(!s.mouseClicked((s.width-312)/2+x,(s.height-222)/2+y,button))
            throw new AssertionError("Missed choice "+x+" "+y+" "+button);
    }
    private boolean household(MinecraftClient mc,String task)throws Exception{
        var p=mc.player;var w=mc.world;
        if(!Deepwell.inside(w))return false;
        if(task.equals("h-witness")){
            for(var other:w.getPlayers()){
                if(other==p)continue;
                var marker=other.getStatusEffect(Catalog.PLEDGE);
                if(marker!=null&&marker.getAmplifier()==10)return ++timer>=12;
            }
            return false;
        }
        if(task.equals("h-hit")||task.equals("h-first")||task.equals("h-rest")){
            if(mc.currentScreen!=null||!p.isOnGround())return false;
            long target=Long.parseLong(Files.readString(ROOT.resolve(NAME+"-"+task+".target")));
            if(task.equals("h-hit")){
                var other=w.getEntityById((int)target);
                if(other==null||other==p||p.squaredDistanceTo(other)>9||++timer<25)return false;
                mc.interactionManager.attackEntity(p,other);
                p.swingHand(Hand.MAIN_HAND);
            }else{
                if(!p.getMainHandStack().isOf(Catalog.PEARL)
                    ||p.getMainHandStack().getCount()!=(task.equals("h-first")?2:3)||++timer<25)return false;
                var pos=net.minecraft.util.math.BlockPos.fromLong(target);
                var hit=new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false);
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,hit);
            }
            return true;
        }
        int[] sequence=switch(task){
            case "h-vow" -> new int[]{32,60};
            case "h-post" -> new int[]{17,16,60};
            case "h-deliver" -> new int[]{25,9,11,60};
            case "h-collect" -> new int[]{8};
            case "h-receive" -> new int[]{17,11};
            case "h-retire" -> new int[]{34,60};
            case "h-meet" -> new int[]{-1};
            case "h-reunion" -> new int[]{11,60};
            case "h-remember" -> new int[]{13,-2};
            default -> throw new AssertionError(task);
        };
        if(step==0){
            if(mc.currentScreen!=null||!p.isOnGround())return false;
            boolean offer=task.equals("h-retire")||task.equals("h-deliver");
            if(offer&&!p.getMainHandStack().isOf(Catalog.SILK))return false;
            if(task.equals("h-post")&&!p.getMainHandStack().isOf(net.minecraft.item.Items.IRON_AXE))return false;
            if(task.equals("h-reunion")&&!p.getMainHandStack().isOf(Catalog.FRUIT))return false;
            long target=Long.parseLong(Files.readString(ROOT.resolve(NAME+"-"+task+".target")));
            if(task.equals("h-deliver")||task.equals("h-meet")||task.equals("h-reunion")||task.equals("h-remember")){
                var entity=w.getEntityById((int)target);
                if(entity==null)return false;
                var d=entity.getEyePos().subtract(p.getEyePos());
                p.setYaw((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
                p.setPitch((float)-Math.toDegrees(Math.atan2(d.y-.18,Math.hypot(d.x,d.z))));
                if(++timer<7)return false;
                if(!mc.interactionManager.interactEntity(p,entity,Hand.MAIN_HAND).isAccepted())
                    throw new AssertionError("Visit rejected "+entity.getId());
            }else{
                if(++timer<22)return false;
                var pos=net.minecraft.util.math.BlockPos.fromLong(target);
                var hit=new BlockHitResult(Vec3d.ofCenter(pos).add(0,.5,0),Direction.UP,pos,false);
                mc.interactionManager.interactBlock(p,Hand.MAIN_HAND,hit);
            }
            nextAction();return false;
        }
        if(!(mc.currentScreen instanceof dev.deepwell.client.LedgerScreen))return false;
        int cmd=sequence[step-1];
        var menu=p.currentScreenHandler;
        if(cmd==60){
            if(!menu.getSlot(24).getStack().isOf(net.minecraft.item.Items.RED_CONCRETE)||++timer<70)return false;
            mouse(mc,220,169,1);
        }else{
            if(++timer<15)return false;
            if((task.equals("h-meet")||task.equals("h-reunion"))&&
                (!menu.getSlot(6).getStack().isOf(net.minecraft.item.Items.GOLDEN_HELMET)||!menu.getSlot(7).getStack().isOf(Catalog.SILK)))
                throw new AssertionError("Remote mementos not synchronized");
            if(cmd==-2&&!menu.getSlot(9).getStack().isOf(Catalog.FRUIT))throw new AssertionError("No gift on shelf");
            if(cmd>=0){
                var visible=new java.util.ArrayList<Integer>();
                for(int i=0;i<36;i++)if(!menu.getSlot(i).getStack().isEmpty())visible.add(i);
                int index=visible.indexOf(cmd),columns=visible.size()>14?3:2;
                if(index<0)throw new AssertionError(task+" expected "+cmd+" got "+visible);
                mouse(mc,20+index%columns*(192/columns),42+23*(index/columns),0);
            }
        }
        if(step==sequence.length){step=0;return true;}
        nextAction();return false;
    }
