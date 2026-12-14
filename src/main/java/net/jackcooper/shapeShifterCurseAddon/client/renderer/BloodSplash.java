package net.jackcooper.shapeShifterCurseAddon.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import net.jackcooper.shapeShifterCurseAddon.effect.RegAddonEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** One liquid film. A second splash extends it without stacking opacity. */
public final class BloodSplash {
    private static Identifier film;
    private static int start, lastFrame;
    private static int viewerId;
    private static final int W=448, H=256;

    private BloodSplash() {}

    private static int paint(double depth,double light,double flow) {
        int red = MathHelper.clamp((int)(99+70*light+18*flow-33*depth),35,226);
        int green = (int)(2+12*light);
        int blue = (int)(20+17*light+6*flow);
        if(depth<.035) {red=75;green=4;blue=19;}
        else if(depth<.074 && light>.52) {red=253;green=89;blue=95;}
        return (depth<.045?0xd9000000:0xfc000000) | blue<<16 | green<<8 | red;
    }

    // Build a rippled meniscus and separate satellite droplets once, outside the per-frame animation.
    private static Identifier texture() {
        if (film != null) return film;
        NativeImage image = new NativeImage(W,H,true);
        for(int py=0;py<H;py++) for(int px=0;px<W;px++) {
            double x=(px-W*.5)/(W*.445), y=(py-H*.49)/(H*.465);
            double a=Math.atan2(y,x);
            double distance=Math.cbrt(Math.abs(x*x*x)+Math.abs(y*y*y));
            double border=1+.055*Math.sin(7*a+.8)+.065*Math.sin(5*a-1.4)+.038*Math.cos(13*a)
                    +.022*Math.sin(23*a)+.013*Math.sin(39*a);
            double sep=Math.sin(9*a+1.12*Math.sin(4*a)+.35*Math.cos(7*a));
            double d=1-distance+(border-1+.17*Math.exp(-sep*sep*19)*(.68+.42*Math.cos(5*a)))*Math.min(1,distance*distance*1.4);
            if (y>0) d+=.11*Math.exp(-Math.pow(Math.sin(14*x+.45)*5,2))*y*y;
            double flow=Math.sin(7*x-4*y+Math.sin(6*y))+Math.cos(12*y+3*x+Math.sin(7*x))*.45;
            // Curve the outer jets back before the texture edges, keeping the sides visible.
            double edgeX=Math.max(0,Math.abs((double)px/W-.5)-.43);
            double edgeY=Math.max(0,Math.abs((double)py/H-.5)-.44);
            d+=.025*flow-90*edgeX*edgeX-130*edgeY*edgeY;
            if (d<=0) continue;
            double light=(.48-.38*y+.17*Math.sin(a*9-.36)*distance*distance)*(1-.58*d)+.038*Math.sin(22*x+9*y+flow*4);
            image.setColor(px,py,paint(d,light,flow));
        }
        film=MinecraftClient.getInstance().getTextureManager().registerDynamicTexture(
                "ssca_blood_splash",new NativeImageBackedTexture(image));
        return film;
    }

    public static void draw(DrawContext context, float delta) {
        var p=MinecraftClient.getInstance().player;
        var effect=p==null || !p.isAlive()?null:p.getStatusEffect(RegAddonEffects.BLOOD_SPLASH);
        if (effect==null) { lastFrame=-1; return; }
        if (lastFrame<0 || p.getId()!=viewerId || p.age<lastFrame || p.age>lastFrame+5) {
            viewerId=p.getId();
            start=p.age;
        }
        lastFrame=p.age;
        float age=p.age-start+delta;
        float u=MathHelper.clamp((age+.35f)/3,0,1);
        float burst=1-(1-u)*(1-u)*(1-u);
        float slide=MathHelper.clamp((age-3)/47,0,1);
        float opacity=MathHelper.clamp((effect.getDuration()-delta)/10,0,1);
        opacity=opacity*opacity*(3-2*opacity);
        float spread=burst*(1+.065f*MathHelper.sin(MathHelper.clamp(age/6,0,1)*MathHelper.PI));
        int w=context.getScaledWindowWidth(), h=context.getScaledWindowHeight();
        // Reserve the lower health and hotbar rows at every GUI scale.
        int sw=Math.max(1,(int)(w*spread));
        int safeBottom=h-Math.min(52,h/4);
        int sh=Math.max(1,(int)(Math.min(safeBottom,h*.82f)*spread));
        int top=Math.min((h-sh)/2,safeBottom-sh)+(int)((slide*slide-.68f)*h*.029f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            RenderSystem.setShaderColor(1,1,1,opacity);
            context.drawTexture(texture(),(w-sw)/2,top,sw,sh,0,0,W,H,W,H);
            for (int i=0;i<10;i++) {
                float x=.5f+(.28f*MathHelper.sin(i*8.43f));
                float y=(top+sh*(.48f+.36f*MathHelper.sqrt(1-(x-.5f)*(x-.5f)*5)))/h;
                int length=(int)(slide*slide*(.03f+i%4*.017f)*h);
                if(length<2 || y*h+length>h-57) continue;
                int r=Math.max(2,(int)(h*.006f*(1+i%3)));
                context.drawTexture(film,(int)(x*w)-r,(int)(y*h)-r*3,r*2,length+r*3,160,115,7,6,W,H);
                context.drawTexture(film,(int)(x*w)-r*2,(int)(y*h)+length-r*2,4*r,4*r,0,0,W,H,W,H);
            }
            for (int i=0;i<41;i++) {
                float a=i*2.399963f, t=MathHelper.clamp((age-i%4*.4f)/5,0,1);
                float reach=1-(1-t)*(1-t);
                float dist=.389f+.009f*(i%10);
                float x=w*(.5f+MathHelper.cos(a)*dist*reach);
                float y=h*(.47f+MathHelper.sin(a)*dist*.95f*reach+slide*slide*(.044f+i%6*.017f));
                int r=Math.max(1,(int)(h*.0034f*(1+i%4)));
                float len=slide*slide*r*(1+i%6);
                if(y+2*r>safeBottom || x<w*.061f || x>w*.974f) continue;
                if(i%3==0)context.drawTexture(film,(int)x-r/2,(int)(y-len),r+1,(int)len+2,180,110,6,5,W,H);
                context.drawTexture(film,(int)x-r*2,(int)y-2*r,4*r,4*r,0,0,W,H,W,H);
            }
        } finally {
            RenderSystem.setShaderColor(1,1,1,1);
            RenderSystem.disableBlend();
        }
    }
}
