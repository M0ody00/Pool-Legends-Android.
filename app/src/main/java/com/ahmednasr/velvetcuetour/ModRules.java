package com.ahmednasr.velvetcuetour;
/** Explicit local arcade rules, never used by the normal engine unless selected. */
public final class ModRules {
 public static final String[] NAMES={"GIANT POCKETS","LASER AIM","ONE SHOT CHAOS","MAGNET POCKETS","SUPER SPIN","NO SCRATCH MERCY","POWER BREAK MADNESS","TRICKSTER TABLE","GHOST POCKETS","LUCKY RAIL","TURBO WHITE","ASSISTED BANK","GOLDEN BREAK","TIME RUSH","TWO SHOT WIN","RANDOM POCKET","TARGET BALL","CUSTOM RULESET","EASY FUN","CRAZY PHYSICS","CHEAT MYTH","PRACTICE PACK","PARTY PACK"};
 public static final String[] AR={"جيوب عملاقة","تصويب ليزر","ضربة الفوضى","جيوب مغناطيسية","دوران خارق","فرصة للبيضاء","بريك مدمر","طاولة الخدع","جيوب شبحية","ارتداد الحظ","البيضاء السريعة","ارتداد مساعد","البريك الذهبي","سباق الوقت","ضربتان للفوز","جيب عشوائي","كرة الهدف","قوانين مخصصة","متعة سهلة","فيزياء مجنونة","أساطير الغش","حزمة التدريب","حزمة الحفلة"};
 public static final String[] DESC={"Pocket mouths +40%; standard 8-ball rules.","Full aim prediction and up to two cushion reflections.","First shot clears every coloured ball; black remains for a separate legal final shot.","Moving balls near pockets are gently attracted.","Spin response x2; standard winning rules.","First cue-ball scratch per player is forgiven; other fouls still count.","Opening strike x1.65; later shots normal.","Fast cloth and lively cushions.","Pocket mouths +30% with extended attraction.","Extra lively cushion rebound.","Cue-ball speed x1.35 on every stroke.","Extended aim with bank reflections.","Opening strike x1.5 and enlarged pockets.","60 seconds to pot five coloured balls.","Clear three target balls within two shots.","Pot a coloured ball into the marked pocket within five shots.","Pot the marked ball within five shots.","Choose pocket size, aim, spin, break, mercy and black protection.","Large pockets, long aim and scratch mercy.","Fast cloth, strong spin and lively rebound.","Opening clear, laser and protected black.","Long aim and forgiving scratch.","Magnetic pockets and boosted break."};
 public static final String[] AR_DESC={"تكبير فتحات الجيوب ٤٠٪ مع قواعد الثماني.","مسار تصويب كامل وانعكاسان على الحواف.","الضربة الأولى تدخل كل الكرات الملونة وتبقى السوداء لضربة أخيرة منفصلة.","تنجذب الكرات المتحركة قرب الجيوب تدريجياً.","مضاعفة تأثير الدوران مع قواعد الفوز المعتادة.","السماح بأول سقوط للبيضاء لكل لاعب مع احتساب الأخطاء الأخرى.","قوة البريك ×١٫٦٥ ثم قوة عادية.","قماش سريع وحواف ذات ارتداد أقوى.","جيوب أكبر ٣٠٪ وجذب ممتد.","ارتداد أقوى من الحواف.","سرعة البيضاء ×١٫٣٥ لكل ضربة.","خط طويل يوضح انعكاس الحواف.","بريك ×١٫٥ وجيوب أكبر.","أدخل خمس كرات ملونة في ٦٠ ثانية.","أدخل ثلاث كرات هدف خلال ضربتين.","أدخل كرة ملونة في الجيب المحدد خلال خمس ضربات.","أدخل الكرة المحددة خلال خمس ضربات.","خصص الجيوب والتصويب والدوران والبريك والسماح وحماية السوداء.","جيوب كبيرة وتصويب طويل وسماح بالخطأ.","قماش سريع ودوران وارتداد قوي.","تنظيف البداية وتصويب ليزر وحماية السوداء.","تصويب طويل وسماح بالخطأ.","جيوب مغناطيسية وبريك أقوى."};
 public final int id; public final double pocket,spin,breakPower,speed,magnet,bounce,friction;public final int aim,challenge;public final boolean mercy,protect,clear;
 ModRules(int id,double p,int a,double s,double b,double v,double m,double r,double f,boolean mercy,boolean protect,boolean clear,int challenge){this.id=id;pocket=p;aim=a;spin=s;breakPower=b;speed=v;magnet=m;bounce=r;friction=f;this.mercy=mercy;this.protect=protect;this.clear=clear;this.challenge=challenge;}
 public static ModRules of(int i){switch(i){
 case 0:return rule(i,1.4,0,1,1,1,0,1,1,false,false,false,0);
 case 1:return rule(i,1,2,1,1,1,0,1,1,false,false,false,0);
 case 2:return rule(i,1,2,1,1.4,1,0,1,1,false,true,true,0);
 case 3:return rule(i,1,0,1,1,1,72,1,1,false,false,false,0);
 case 4:return rule(i,1,0,2,1,1,0,1,1,false,false,false,0);
 case 5:return rule(i,1,0,1,1,1,0,1,1,true,false,false,0);
 case 6:return rule(i,1,0,1,1.65,1,0,1,1,false,false,false,0);
 case 7:return rule(i,1,0,1,1,1,0,1.12,.64,false,false,false,0);
 case 8:return rule(i,1.3,0,1,1,1,100,1,1,false,false,false,0);
 case 9:return rule(i,1,0,1,1,1,0,1.14,1,false,false,false,0);
 case 10:return rule(i,1,0,1,1,1.35,0,1,1,false,false,false,0);
 case 11:return rule(i,1,2,1,1,1,0,1,1,false,false,false,0);
 case 12:return rule(i,1.2,0,1,1.5,1,0,1,1,false,false,false,0);
 case 13:return rule(i,1.2,1,1,1,1,0,1,1,false,true,false,1);
 case 14:return rule(i,1.2,1,1,1,1,0,1,1,false,true,false,2);
 case 15:return rule(i,1.2,1,1,1,1,0,1,1,false,true,false,3);
 case 16:return rule(i,1,1,1,1,1,0,1,1,false,true,false,4);
 case 18:return rule(i,1.4,2,1,1,1,0,1,1,true,true,false,0);
 case 19:return rule(i,1,1,2,1.4,1,0,1.12,.64,false,true,false,0);
 case 20:return rule(i,1.3,2,1,1.4,1,72,1,1,true,true,true,0);
 case 21:return rule(i,1,2,1,1,1,0,1,1,true,true,false,0);
 case 22:return rule(i,1.2,1,1,1.5,1,72,1,1,true,true,false,0);
 default:return custom(0,1,0,0,false,true);
 }}
 static ModRules rule(int i,double p,int a,double s,double b,double v,double m,double r,double f,boolean mercy,boolean protect,boolean clear,int challenge){return new ModRules(i,p,a,s,b,v,m,r,f,mercy,protect,clear,challenge);}
 public static ModRules custom(int p,int a,int s,int b,boolean mercy,boolean protect){return rule(17,1+.2*Math.max(0,Math.min(2,p)),Math.max(0,Math.min(2,a)),1+.5*Math.max(0,Math.min(2,s)),1+.3*Math.max(0,Math.min(2,b)),1,0,1,1,mercy,protect,false,0);}
 public String name(boolean arabic){return (arabic?AR:NAMES)[id];}
 public String description(boolean arabic){return (arabic?AR_DESC:DESC)[id];}
 public static void main(String[] args){int n=0;for(int i=0;i<NAMES.length;i++){ModRules m=of(i);if(m.id!=i||m.pocket<1||m.pocket>1.4||m.spin<1||m.breakPower>1.66||m.aim<0||m.aim>2||m.description(true).isEmpty())throw new AssertionError("rule "+i);n++;}for(int p=0;p<3;p++)for(int a=0;a<3;a++)for(int s=0;s<3;s++)for(int b=0;b<3;b++){ModRules m=custom(p,a,s,b,true,true);if(m.aim!=a||m.pocket<1||!m.mercy)throw new AssertionError("custom");n++;}System.out.println("MOD_RULE_TESTS_PASSED="+n);}
}
