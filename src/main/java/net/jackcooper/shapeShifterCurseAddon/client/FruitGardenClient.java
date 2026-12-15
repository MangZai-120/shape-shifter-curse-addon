package net.jackcooper.shapeShifterCurseAddon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.jackcooper.shapeShifterCurseAddon.SscAddon;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.FruitGarden;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.GrudgeVines;
import net.jackcooper.shapeShifterCurseAddon.ability.fruit.PlantKind;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.FruitTurretRenderer;
import net.jackcooper.shapeShifterCurseAddon.client.renderer.GrudgeVineRenderer;
import net.jackcooper.shapeShifterCurseAddon.skill.FormSkillLoadout;
import net.jackcooper.shapeShifterCurseAddon.util.AbilityUseGuard;
import net.jackcooper.shapeShifterCurseAddon.util.FormIdentifiers;
import net.jackcooper.shapeShifterCurseAddon.util.FormUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class FruitGardenClient {
    private static final List<Identifier> ICONS=PlantKind.TYPES.stream()
            .map(k -> new Identifier("ssc_addon","textures/gui/fruit/"+k.key+".png")).toList();
    private static final List<Text> NAMES = PlantKind.TYPES.stream()
            .<Text>map(kind -> Text.translatable("plant.ssc_addon." + kind.key)).toList();
    private static final Text CONFIRM = Text.translatable("gui.ssc_addon.fruit_confirm");
    private static final Map<Vec3d,Marker> MARKERS=new HashMap<>();
    private static final Map<LivingEntity,Integer> WRAPS=new WeakHashMap<>();
    private static final GrudgeVineRenderer VINES = new GrudgeVineRenderer();
    private static final RenderLayer METER=RenderLayer.getEntityTranslucentEmissive(new Identifier("minecraft","textures/misc/white.png"));
    private static ClientWorld current;
    private static ClientPlayerEntity owner;
    private static boolean wheel, held, thrown;
    private static int selected=-1;
    private static long nextSelectSound;
    private static double dx,dy;
    private record Marker(long end,long stale,boolean mine) {}

    private FruitGardenClient() {}

    public static void register() {
        DewPulseParticle.register();
        ClientPlayNetworking.registerGlobalReceiver(GrudgeVines.MARKER,(mc,h,buf,reply) -> {
            var dimension=buf.readIdentifier();
            int id=buf.readVarInt();
            Vec3d pos=new Vec3d(buf.readDouble(),buf.readDouble(),buf.readDouble());
            int left=buf.readVarInt();
            boolean mine=buf.readBoolean();
            if (!Double.isFinite(pos.lengthSquared()) || left<0 || left>620 || buf.isReadable()) return;
            AbilityVisualLifecycle.receiveOwner(mc,h,dimension,id,() -> {
                world(mc.world);
                long now=current.getTime();
                if(left==0)MARKERS.remove(pos);
                else MARKERS.put(pos,new Marker(now+left,now+13,mine));
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h,mc)->world(null));
        ClientTickEvents.END_CLIENT_TICK.register(FruitGardenClient::tick);
        HudRenderCallback.EVENT.register(FruitGardenClient::draw);
        WorldRenderEvents.AFTER_ENTITIES.register(FruitGardenClient::markers);
    }

    private static void world(ClientWorld w) {
        if(current==w)return;
        current=w;
        MARKERS.clear();
        WRAPS.clear();
        owner=null;
        held=thrown=wheel=false;
    }

    private static boolean allowed(MinecraftClient mc) {
        return mc.player!=null && mc.player.isAlive() && !mc.player.isSpectator() && mc.currentScreen==null
                && mc.isWindowFocused() && FormUtils.isBatParasiticFruit(mc.player)
                && !AbilityUseGuard.blocked(mc.player) && !mc.player.hasStatusEffect(SscAddon.PURIFIED);
    }

    private static boolean pressed(ClientPlayerEntity p,int index) {
        var form=FormIdentifiers.BAT_PARASITIC_FRUIT;
        int slot=FormSkillLoadout.slotOf(p,form,index);
        return slot>=0 && SscAddonKeybindings.slotPressed(form.getPath(),slot==0);
    }

    private static void tick(MinecraftClient mc) {
        world(mc.world);
        if(current==null)return;
        if(!MARKERS.isEmpty()) {
            MARKERS.values().removeIf(m->m.stale<current.getTime() || m.end<=current.getTime());
            if(current.getTime()%4==0) for (var point:MARKERS.keySet()) {
                double angle=current.getTime()*.32;
                current.addParticle(ParticleTypes.COMPOSTER,point.x+Math.cos(angle)*.26,point.y+.13,
                        point.z+Math.sin(angle)*.26,0,.015,0);
            }
        }
        if(owner!=mc.player){owner=mc.player;wheel=held=thrown=false;}
        if(!allowed(mc)) {wheel=false;return;}
        boolean plant=pressed(owner,2), vine=pressed(owner,3);
        if(plant && !held){
            var cd=SkillCooldownClient.get(FruitGarden.TURRET);
            wheel=FruitGarden.canPay(owner) && (cd==null || cd.remainingNow(current.getTime())==0);
            dx=dy=0;selected=-1;
            nextSelectSound = 0;
            if (wheel) mc.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.38f, .2f));
        }
        if(!plant)wheel=false;
        if(vine && !thrown && !wheel)send(FruitGarden.THROW);
        held=plant;
        thrown=vine;
    }

    private static void send(int action) {
        if(!ClientPlayNetworking.canSend(FruitGarden.INPUT))return;
        var buf=PacketByteBufs.create();
        buf.writeByte(action);
        ClientPlayNetworking.send(FruitGarden.INPUT,buf);
    }

    public static boolean open() {return wheel;}

    public static boolean look(double x,double y) {
        if(!wheel)return false;
        dx+=x;dy+=y;
        double len=Math.hypot(dx,dy);
        if(len>95){dx*=95/len;dy*=95/len;}
        int previous = selected;
        selected=len<7 ? -1 : Math.floorMod((int)Math.round(Math.atan2(dx,-dy)*5/(2*Math.PI)),5);
        if (selected >= 0 && selected != previous && current.getTime() >= nextSelectSound) {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(
                    SoundEvents.BLOCK_NOTE_BLOCK_PLING.value(), .84f + selected * .11f, .16f));
            nextSelectSound = current.getTime() + 2;
        }
        return true;
    }

    public static boolean confirm() {
        if(!wheel)return false;
        wheel=false;
        var mc=MinecraftClient.getInstance();
        if(selected>=0 && allowed(mc) && owner==mc.player && pressed(owner,2))send(selected);
        return true;
    }

    private static void draw(DrawContext ctx,float delta) {
        if(!wheel)return;
        var mc=MinecraftClient.getInstance();
        if(!allowed(mc))return;
        var text=mc.textRenderer;
        int x=ctx.getScaledWindowWidth()/2,y=(ctx.getScaledWindowHeight()-36)/2;
        float scale=Math.min(1,Math.min(ctx.getScaledWindowHeight()-47,ctx.getScaledWindowWidth())/235f);
        var ms=ctx.getMatrices();
        ms.push();ms.translate(x,y,0);ms.scale(scale,scale,1);
        RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);
        var b=Tessellator.getInstance().getBuffer();
        b.begin(VertexFormat.DrawMode.QUADS,VertexFormats.POSITION_COLOR);
        for (var kind:PlantKind.TYPES) {
            int index=kind.ordinal();
            boolean on=selected==index;
            double mid=index*MathHelper.TAU/5;
            for(int j=0;j<20;j++) {
                double a=mid-.593+j*.0593;
                for(int k=0;k<4;k++){
                    double u=k<2?a:a+.0593;
                    boolean edge=k==1 || k==2;
                    float radius=edge ? on?97:91 : 26;
                    int rgb=on ? kind.color:0x13282b;
                    b.vertex(ms.peek().getPositionMatrix(),(float)Math.sin(u)*radius,(float)-Math.cos(u)*radius,0)
                            .color(rgb>>16,rgb>>8&255,rgb&255,on?(edge?220:110):217).next();
                }
            }
        }
        BufferRenderer.drawWithGlobalProgram(b.end());
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        for (var kind:PlantKind.TYPES) {
            double a=kind.ordinal()*MathHelper.TAU/5;
            int ix=(int)(Math.sin(a)*60),iy=(int)(-Math.cos(a)*60);
            int w=selected==kind.ordinal()?38:32;
            ctx.drawTexture(ICONS.get(kind.ordinal()),ix-w/2,iy-w/2-4,w,w,0,0,64,64,64,64);
            ctx.drawCenteredTextWithShadow(text, NAMES.get(kind.ordinal()), ix, iy+13, 0xffffff);
        }
        int width=text.getWidth(CONFIRM)/2;
        ctx.fill(-width-6,98,width+6,114,0xb0142029);
        ctx.drawCenteredTextWithShadow(text,CONFIRM,0,102,0xf7ffcd);
        ms.pop();
    }

    private static void markers(WorldRenderContext ctx) {
        if(MARKERS.isEmpty() || ctx.world()!=current || ctx.consumers()==null || ctx.matrixStack()==null)return;
        Vec3d eye=ctx.camera().getPos();
        var ms=ctx.matrixStack();
        for(var entry:MARKERS.entrySet()){
            var pos=entry.getKey();
            if(eye.squaredDistanceTo(pos)>2304)continue;
            ms.push();ms.translate(pos.x-eye.x,pos.y-eye.y,pos.z-eye.z);
            float t=current.getTime()+ctx.tickDelta();
            VINES.marker(ms.peek(), ctx.consumers(), pos.hashCode(), t);
            if(entry.getValue().mine) {
                ms.translate(0,.27,0);ms.multiply(ctx.camera().getRotation());ms.translate(-.48,0,0);
                FruitTurretRenderer.meter(ms,ctx.consumers().getBuffer(METER),MathHelper.clamp((entry.getValue().end-current.getTime())/600f,0,1),0xc880fb);
            }
            ms.pop();
        }
    }

    public static void renderVines(LivingEntity target,float delta,MatrixStack ms,VertexConsumerProvider v,int light) {
        boolean bound=GrudgeVines.bound(target);
        if(!bound && WRAPS.isEmpty())return;
        Integer since=WRAPS.get(target);
        if(bound && (since==null || since<0)){since=target.age;WRAPS.put(target,since);}
        if(since==null)return;
        if(!bound && since>=0){since=-target.age-1;WRAPS.put(target,since);}
        float elapsed=bound?target.age-since+delta:target.age+since+1+delta;
        if(!bound && elapsed>=6){WRAPS.remove(target);return;}
        float f=bound ? MathHelper.clamp(elapsed/6,0,1) : 1-elapsed/6;
        VINES.bind(ms.peek(), v, light, target.getId(), target.age + delta, f, target.getWidth(), target.getHeight());
    }
}
