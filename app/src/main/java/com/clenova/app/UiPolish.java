package com.clenova.app;

/** Pure design tokens shared by native screens. Brand blue stays distinct from readable action colors. */
final class UiPolish {
    static final int BRAND_BLUE=0xff0055ff, CTA_BLUE=0xff004ae5, MAROON=0xff681b36;
    static final int LIGHT_MUTED=0xff526078;
    static final int CARD_RADIUS=22, BUTTON_RADIUS=24, CARD_PAD_X=16, CARD_PAD_Y=14;
    static final int SHEET_RADIUS=28, SHEET_PAD=18, NAV_RADIUS=32;
    static final int ICON_TARGET=48, ICON_SIZE=22, HEADER_HEIGHT=56, HEADER_GAP=8;
    static final float ICON_STROKE=1.9f;
    static final int PRIMARY_HEIGHT=52, SECONDARY_HEIGHT=48;
    static final int TITLE_SP=30, SECTION_SP=17, ACTION_SP=15;
    static final int FAST_MOTION_MS=140, STANDARD_MOTION_MS=220, SHEET_CLOSE_MS=180;
    static final class Palette {
        final int background,card,ink,muted,accent,tint,success,danger,divider,border,ripple,signature,signatureTint;
        Palette(boolean dark){
            background=dark?0xff080b10:0xfff4f7fc;
            card=dark?0xff131923:0xffffffff;
            ink=dark?0xfff4f7ff:0xff101828;
            muted=dark?0xffa8b6cc:LIGHT_MUTED;
            accent=dark?0xff80b0ff:BRAND_BLUE;
            tint=dark?0xff182e56:0xffe8efff;
            success=dark?0xff61d883:0xff187344;
            danger=dark?0xffff8078:0xffb82d28;
            divider=dark?0xff2b3a50:0xffe1e7f0;
            border=dark?0xff304059:0xffdce5f1;
            ripple=dark?0x26ffffff:0x160055ff;
            signature=dark?0xfff0b5c8:MAROON;
            signatureTint=dark?0xff392133:0xfffaeef3;
        }
    }
    static final Palette LIGHT=new Palette(false), DARK=new Palette(true);
    static Palette palette(boolean dark){return dark?DARK:LIGHT;}
    static boolean dark(String preference,boolean systemDark){return "Dark".equals(preference)||("System".equals(preference)&&systemDark);}
    static int gutter(int widthDp){return widthDp>=600?24:widthDp<360?16:18;}
    static int toolColumns(int widthDp,float fontScale){
        // Budget actual card width, including gutters and gap.
        float scale=Math.max(1f,fontScale);
        return widthDp<320||scale>=1.5f||(widthDp-2*gutter(widthDp)-TOOL_GRID_GAP)/2f<136f*scale?1:2;
    }
    static final int AGENT_GLOW_RED=0xffff486b, AGENT_GLOW_BLUE=0xff246bff;
    static int agentFocusStroke(boolean dark){return dark?0xff80b0ff:BRAND_BLUE;}
    static final int FIELD_RADIUS=14, FIELD_MIN_HEIGHT=48, TOOL_GRID_GAP=9;
    static int toolInk(boolean dark,int tone){switch(tone){case 1:return dark?0xffc6a8ff:0xff8754d6;case 2:return palette(dark).signature;case 3:return dark?0xffffc778:0xff9a5b17;case 4:return dark?0xff75d9ca:0xff08786d;default:return palette(dark).accent;}}
    static int toolTint(boolean dark,int tone){switch(tone){case 1:return dark?0xff322449:0xfff1e9ff;case 2:return palette(dark).signatureTint;case 3:return dark?0xff422e1a:0xfffff2dd;case 4:return dark?0xff173c39:0xffe3f5f0;default:return palette(dark).tint;}}
    static int actionFill(int fill){
        if(fill==BRAND_BLUE||fill==LIGHT.accent||fill==DARK.accent||fill==0xff007aff||fill==0xff0060ce||fill==0xff0064d2||fill==0xff409cff)return CTA_BLUE;
        if(fill==0xffe43e35||fill==0xffff453a||fill==0xffff6961||fill==DARK.danger||fill==0xffd92d20)return LIGHT.danger;
        return fill;
    }
    static int buttonFill(int fill,int text){return text==0xffffffff?actionFill(fill):fill;}
    static int fontWeight(int value){return Math.max(400,Math.min(700,((value+50)/100)*100));}
    static double luminance(int color){
        return .2126*linear((color>>>16)&255)+.7152*linear((color>>>8)&255)+.0722*linear(color&255);
    }
    private static double linear(int value){double v=value/255d;return v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4);}
    static double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    static boolean compactHeight(int heightDp,float fontScale){return heightDp<620||fontScale>=1.3f;}
    static int mediaGridColumns(int widthDp,float fontScale){return widthDp<360||fontScale>=1.3f?2:3;}
    static int mediaPreviewHeight(int widthDp,int heightDp,float fontScale,boolean video){
        int height=Math.max(1,heightDp),width=Math.max(1,widthDp);
        int budget=Math.max(1,(int)(height*(fontScale>=1.3f?.40f:.48f)));
        int desired=video?Math.min(360,(int)(width*.60f)):440;
        return Math.max(1,Math.min(budget,desired));
    }
    static int compressorPreviewHeight(int heightDp){return Math.max(88,Math.min(180,heightDp/4));}
    static int cleanParticlesPerRow(boolean pixels,boolean low,int rows){
        if(rows<=0)return 0;
        int cap=low?(pixels?192:144):(pixels?560:480);
        return Math.max(1,Math.min(low?(pixels?32:12):(pixels?88:24),cap/rows));
    }
    static int waveSteps(boolean low){return low?32:64;}
    static int waveParticles(boolean low){return low?22:42;}
    // Keep Agent actions readable when the available viewport or font scale is constrained.
    static boolean agentExpandedApproval(int heightDp,float fontScale){return heightDp<640||fontScale>=1.3f;}
    static int agentComposerLines(int heightDp,float fontScale){return heightDp<480||fontScale>=1.6f?2:3;}
    static int agentInstructionSize(float fontScale){return fontScale>=1.3f?18:20;}
    /** A narrow or scaled tool workspace needs a stacked action row. */
    static boolean stackToolActions(int widthDp,float fontScale){return widthDp<340||fontScale>=1.3f;}
    static boolean stackToolFooter(int widthDp,int heightDp,float fontScale){return heightDp>=460&&stackToolActions(widthDp,fontScale);}
    // Compact layouts keep secondary decoration from competing with enlarged text.
    static boolean stackMetric(int widthDp,float fontScale){return widthDp<340||fontScale>=1.5f;}
    static int suggestionHeight(float fontScale){return fontScale>=1.3f?64:58;}
    static int suggestionIcon(float fontScale){return fontScale>=1.3f?32:38;}
    static int agentNavStart(boolean selected){return selected?0xff2345b5:0xff244ac6;}
    static int agentNavEnd(boolean selected){return selected?0xff0038bc:CTA_BLUE;}
    static int safetyTint(boolean dark){return dark?0xff18372b:0xffe8f6ec;}
    private UiPolish(){}
}
