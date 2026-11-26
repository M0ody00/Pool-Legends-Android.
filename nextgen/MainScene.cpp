#include "MainScene.h"
#include "CueCatalog.h"
#include "BuildFlavor.h"
#include "platform/android/jni/JniHelper.h"
#include "audio/AudioEngine.h"
#include "2d/CameraBackgroundBrush.h"
#include <cmath>
#include <algorithm>
#include <sstream>
#include <iomanip>
#include <cctype>
#include <android/log.h>
using namespace ax;
static constexpr const char* BR="com/ahmednasr/velvetcuetour/NativeBridge";
static constexpr float PI=3.14159265359f;
static float cueClamp(float v,float a,float b){return std::max(a,std::min(v,b));}
static bool callBool(const char* n,const char* sig,float a,float b,float c=0,float d=0){JniMethodInfo t;if(!JniHelper::getStaticMethodInfo(t,BR,n,sig))return false;jboolean r=std::string(sig)=="(FF)Z"?t.env->CallStaticBooleanMethod(t.classID,t.methodID,a,b):t.env->CallStaticBooleanMethod(t.classID,t.methodID,a,b,c,d);if(t.env->ExceptionCheck()){t.env->ExceptionClear();r=false;}t.env->DeleteLocalRef(t.classID);return r;}
static void log(const char* s){__android_log_print(ANDROID_LOG_INFO,"AXCUE","%s",s);}
bool MainScene::init(){if(!Scene::init())return false;auto l=EventListenerTouchOneByOne::create();l->setSwallowTouches(true);l->onTouchBegan=AX_CALLBACK_2(MainScene::down,this);l->onTouchMoved=AX_CALLBACK_2(MainScene::move,this);l->onTouchEnded=AX_CALLBACK_2(MainScene::up,this);l->onTouchCancelled=AX_CALLBACK_2(MainScene::cancel,this);_eventDispatcher->addEventListenerWithSceneGraphPriority(l,this);auto key=EventListenerKeyboard::create();key->onKeyReleased=[this](EventKeyboard::KeyCode c,Event*){if(c==EventKeyboard::KeyCode::KEY_ESCAPE||c==EventKeyboard::KeyCode::KEY_BACK)back();};_eventDispatcher->addEventListenerWithSceneGraphPriority(key,this);cueId=std::max(0,std::min(268,JniHelper::callStaticIntMethod(BR,"loadCue")));loadSettings();if(POOL_DEV_BUILD){readTuning();applyTuning();}home();music();scheduleUpdate();log("AXMOL_SCENE_READY");return true;}
void MainScene::loadSettings(){
 int v=JniHelper::callStaticIntMethod(BR,"loadSettings"); if(v>0){--v;quality=v&3; if(quality>2)quality=1; difficulty=(v>>2)&3; room=std::min(6,(v>>4)&7); guideOn=(v&128)!=0;musicOn=(v&256)!=0;}
 _director->setAnimationInterval(quality==0?1.0/30:1.0/60);
 for(int i=0;i<269;i++){favorites[i]=JniHelper::callStaticIntMethod(BR,"isFavorite",i)!=0;levels[i]=std::max(0,std::min(5,JniHelper::callStaticIntMethod(BR,"cueLevel",i)));}credits=JniHelper::callStaticIntMethod(BR,"credits");
}
void MainScene::saveSettings(){int v=quality|(difficulty<<2)|(room<<4)|(guideOn?128:0)|(musicOn?256:0);JniHelper::callStaticVoidMethod(BR,"saveSettings",v+1);}
void MainScene::browseCue(int delta){int dir=delta<0?-1:1,steps=std::abs(delta);for(int k=0;k<steps;k++){int next=cuePreview;for(int j=0;j<269;j++){next=(next+dir+269)%269;if(!favoritesOnly||favorites[next]){cuePreview=next;break;}}}cues();}
void MainScene::clear(){if(page)page->removeFromParent();page=Node::create();addChild(page);buttons.clear();guide=nullptr;powerFill=nullptr;arenaCamera=nullptr;meshBalls.fill(nullptr);board=nullptr;status=nullptr;powerText=nullptr;cue=nullptr;balls.fill(nullptr);shadows.fill(nullptr);highlights.fill(nullptr);gesture=0;activeTouch=-1;auto size=_director->getVisibleSize();origin=_director->getVisibleOrigin();W=size.width;H=size.height;page->setPosition(origin);}
Sprite* MainScene::sprite(const std::string& file,float x,float y,float w,float h,int z,Node* parent){auto s=Sprite::create(file);if(!s)return nullptr;s->setPosition(x,y);auto size=s->getContentSize();s->setScaleX(w/size.width);s->setScaleY(h/size.height);(parent?parent:page)->addChild(s,z);return s;}
Label* MainScene::label(const std::string& text,float x,float y,float size,Color3B color){auto l=Label::createWithTTF(text,"fonts/Marker Felt.ttf",size);if(!l)return nullptr;l->setPosition(x,y);l->setColor(color);page->addChild(l,20);return l;}
void MainScene::button(float x,float y,float w,float h,const std::string& title,std::function<void()> f,bool primary){sprite(primary?"elite/button_gold.png":"elite/button.png",x+w/2,y+h/2,w,h,10);label(title,x+w/2,y+h/2,20,primary?Color3B(255,241,192):Color3B(220,239,247));buttons.push_back({Rect(x,y,w,h),std::move(f),title});}
int MainScene::cueStat(int id,int kind)const{int base=kind==0?(id==0?65:70+(17*id)%31):kind==1?(id==0?65:65+(13*id)%36):(id==0?60:60+(23*id)%41);return std::min(100,base+3*levels[id]);}
static constexpr const char* CLUBS[]={"Moe's Pub","Rack n' Roll Bar","Slick Willie's","Chateau Billiard","Manhattan Sky Loft","Nine Ball Palace","Royal Snooker Club"};
static constexpr const char* ROOM_KEYS[]={"moesPub","rackAndRollBar","slickWilliesPoolHall","chateauBilliard","manhattanSkyloft","nineBallPalace","royalSnookerClub"};
static const Color3B CLASSIC_GOLD(232,188,112),CLASSIC_CREAM(244,233,215);
void MainScene::classicPanel(const std::string& name,float x,float y,float w,float h,int z){sprite("classic/ui/"+name+".png",(x+w*.5f)*W/1280,H-y-h*.5f,w*W/1280,h,z);}
void MainScene::classicText(const std::string& value,float x,float y,float size,Color3B color,bool left){
 auto t=Label::createWithSystemFont(value,"sans-serif",size);if(!t)t=Label::createWithTTF(value,"fonts/Marker Felt.ttf",size);if(!t)return;
 t->setColor(color);t->setAnchorPoint(Vec2(left?0:.5f,.5f));t->setPosition(x*W/1280,H-y+size*.32f);t->setScaleX(W/1280);page->addChild(t,20);
}
void MainScene::classicButton(float x,float y,float w,float h,const std::string& title,std::function<void()> action,bool primary){
 classicPanel(primary?"primary":"secondary",x,y,w,h,10);
 classicText(title,x+w*.5f,y+h*.5f+7,std::min(23.f,h*.46f),CLASSIC_CREAM,false);
 buttons.push_back({Rect(x*W/1280,H-y-h,w*W/1280,h),std::move(action),title});
}
void MainScene::classicFit(const std::string& file,float x,float y,float w,float h,int z){
 auto s=Sprite::create(file);if(!s)return;auto size=s->getContentSize();if(size.width<=0||size.height<=0)return;
 float factor=std::min(w*W/1280/size.width,h/size.height);s->setScale(factor);s->setPosition((x+w*.5f)*W/1280,H-y-h*.5f);page->addChild(s,z);
}
void MainScene::classicBackdrop(int r,int alpha){
 sprite("classic/rooms/"+std::to_string(r)+"/backgroundBlur.png",W/2,H/2,W,H);
 auto shade=DrawNode::create();shade->drawSolidRect(Vec2(0,0),Vec2(W,H),Color4F(.03f,.055f,.10f,alpha/255.f));page->addChild(shade,1);
}
void MainScene::home(){
 screen=0;paused=false;spin=false;clear();classicBackdrop(room,192);
 classicPanel("header",25,18,1230,84,2);classicPanel("homeLeft",26,119,676,544,2);classicPanel("homeRight",720,119,535,442,2);
 classicFit(JniHelper::callStaticIntMethod(BR,"classicAvatar")==1?"classic/ui/avatar8ball_yellow.png":"classic/ui/avatar8ball_blue.png",38,25,70,70,3);
 classicText(JniHelper::callStaticStringMethod(BR,"classicPlayer"),124,53,25,CLASSIC_CREAM,true);
 int xp=JniHelper::callStaticIntMethod(BR,"classicXP");
 classicText("LEVEL "+std::to_string(1+xp/100)+" • "+std::to_string(xp)+" XP",124,81,17,CLASSIC_GOLD,true);
 classicText("COINS "+std::to_string(JniHelper::callStaticIntMethod(BR,"credits")),790,65,24,CLASSIC_GOLD,false);
 classicButton(1000,36,230,52,"PROFILE",[this]{profile();});
 classicText(tuning.title=="POOL LEGENDS"?"CLASSIC CUE TOUR":tuning.title,60,177,43,CLASSIC_CREAM,true);
 classicText("GLOBAL CHAMPION",62,212,20,CLASSIC_GOLD,true);
 classicText("CHOOSE YOUR GAME",60,307,19,Color3B(181,202,208),true);
 classicButton(380,268,300,62,"WORLD HUB",[this]{world();},true);
 classicButton(60,342,300,72,"PLAY VS CPU",[this]{venueOpponent=1;previewRoom=room;venues();},true);
 classicButton(380,342,300,72,"TWO PLAYERS",[this]{venueOpponent=2;previewRoom=room;venues();});
 classicButton(60,432,300,72,"PRACTICE",[this]{venueOpponent=0;previewRoom=room;venues();});
 classicButton(380,432,300,72,"RESUME",[this]{int p=JniHelper::callStaticIntMethod(BR,"resume");if(p>=0){opp=p;matchKind=JniHelper::callStaticIntMethod(BR,"matchKind");matchLevel=JniHelper::callStaticIntMethod(BR,"matchLevel");room=std::max(0,std::min(6,JniHelper::callStaticIntMethod(BR,"matchRoom")));music();match(false);}});
 classicButton(60,526,300,64,"CAREER",[this]{challenges(1);});
 classicButton(380,526,300,64,"TRICK SHOTS",[this]{challenges(2);});
 classicText("OFFLINE PLAY • NO ADS",60,635,18,Color3B(157,183,192),true);
 classicText("FEATURED CLUB",745,151,18,CLASSIC_GOLD,true);
 classicFit(std::string("Graphics/hd/")+ROOM_KEYS[room]+"_MenuImage.png",740,165,495,326,3);
 classicPanel("clubName",730,493,515,63,4);classicText(CLUBS[room],987,534,27,CLASSIC_CREAM,false);
 classicButton(730,581,250,68,"CUES",[this]{openCatalog(0);},true);
 classicButton(997,581,250,68,"SETTINGS",[this]{options();});
 classicText("269 CUES • PRECISION PHYSICS • WORLD EDITION",640,695,16,Color3B(184,203,208),false);
 log("CLASSIC_NATIVE_HOME_RENDERED");
}
void MainScene::venues(){
 screen=9;paused=true;clear();classicBackdrop(previewRoom,153);
 classicButton(28,22,110,48,"BACK",[this]{home();});
 classicText("CHOOSE YOUR CLUB",160,53,31,CLASSIC_CREAM,true);classicText("Swipe to explore • original club artwork",160,82,16,Color3B(170,187,189),true);
 for(int k=-1;k<=1;k++){int id=(previewRoom+k+7)%7;float x=k==0?320:k<0?30:1000,y=k==0?100:220,w=k==0?640:250,h=k==0?475:260;
  classicPanel(k==0?"clubMain":"clubSide",x,y,w,h,2);classicFit(std::string("Graphics/hd/")+ROOM_KEYS[id]+"_MenuImage.png",x+12,y+9,w-24,h-66,3);
  classicText(CLUBS[id],x+w/2,y+h-30,k==0?29:19,CLASSIC_CREAM,false);
  if(k==0)classicText(id==5?"9 BALL":id==6?"SNOOKER":"8 BALL",x+w/2,y+h-7,16,CLASSIC_GOLD,false);
  else buttons.push_back({Rect(x*W/1280,H-y-h,w*W/1280,h),[this,k]{previewRoom=(previewRoom+k+7)%7;venues();},"CLUB"});
 }
 classicButton(65,592,220,64,"< PREV",[this]{previewRoom=(previewRoom+6)%7;venues();});
 classicButton(450,583,380,75,"PLAY",[this]{room=previewRoom;saveSettings();music();start(room==5?9:room==6?6:8,venueOpponent);},true);
 classicButton(995,592,220,64,"NEXT >",[this]{previewRoom=(previewRoom+1)%7;venues();});
 auto dots=DrawNode::create();for(int i=0;i<7;i++)dots->drawSolidCircle(Vec2((580+i*20)*W/1280,H-683),i==previewRoom?7:4,0,24,i==previewRoom?Color4F(.91f,.74f,.44f,1):Color4F(.55f,.6f,.62f,1));page->addChild(dots,5);
 __android_log_print(ANDROID_LOG_INFO,"AXCUE","CLASSIC_NATIVE_VENUES_RENDERED %d",previewRoom);
}
int MainScene::cueTime(int id)const{return std::min(40,(id==0?25:25+(19*id)%16)+levels[id]);}
int MainScene::cueRank(int id)const{return cueStat(id,0)+cueStat(id,1)+cueStat(id,2)+2*cueTime(id);}
void MainScene::openCatalog(int fromMatch){cuePreview=cueId;cueReturn=fromMatch;cueFilter=cueSort=cueListPage=0;favoritesOnly=false;JniHelper::callStaticVoidMethod(BR,"clearCueQuery");cueList();}
static std::string lowerCue(std::string s){for(char& c:s)c=static_cast<char>(std::tolower(static_cast<unsigned char>(c)));return s;}
void MainScene::cueList(){
 screen=10;paused=true;clear();classicBackdrop(room,210);classicButton(28,22,110,48,"BACK",[this]{if(cueReturn)match(false);else home();});
 classicText("CUES",160,53,31,CLASSIC_CREAM,true);classicText("269 original cue designs • tap artwork for HD detail",160,82,16,CLASSIC_CREAM,true);
 std::string query=JniHelper::callStaticStringMethod(BR,"cueQuery");
 std::vector<int> ids;for(int i=0;i<269;i++){if(cueFilter==1&&!favorites[i])continue;if(cueFilter==2&&cueRank(i)<300)continue;if(cueFilter==3&&cueRank(i)>=300)continue;if(lowerCue(cueNames[i]).find(lowerCue(query))==std::string::npos)continue;ids.push_back(i);}
 if(cueSort==1)std::stable_sort(ids.begin(),ids.end(),[this](int a,int b){return cueRank(a)>cueRank(b);});else if(cueSort==2)std::stable_sort(ids.begin(),ids.end(),[](int a,int b){return lowerCue(cueNames[a])<lowerCue(cueNames[b]);});
 cueListPage=std::max(0,std::min(cueListPage,std::max(0,((int)ids.size()-1)/3)));
 classicButton(932,21,155,50,"SEARCH",[]{JniHelper::callStaticVoidMethod(BR,"editNativeText",1);});
 classicButton(1098,21,155,50,cueSort==0?"SORT":cueSort==1?"POWER":"NAME",[this]{cueSort=(cueSort+1)%3;cueListPage=0;cueList();});
 const char* tabs[]={"ALL","FAVORITES","ELITE","CLASSIC"};for(int i=0;i<4;i++)classicButton(28+i*309,91,298,48,tabs[i],[this,i]{cueFilter=i;favoritesOnly=i==1;cueListPage=0;cueList();},cueFilter==i);
 classicText(query.empty()?"Swipe vertically • coins "+std::to_string(JniHelper::callStaticIntMethod(BR,"credits")):"Search: "+query,32,163,18,CLASSIC_GOLD,true);
 classicText(std::to_string(ids.size())+" cues / page "+std::to_string(cueListPage+1),1090,163,18,CLASSIC_CREAM,false);
 for(int k=0;k<3&&cueListPage*3+k<(int)ids.size();k++){int id=ids[cueListPage*3+k];float y=181+k*166;
  classicPanel(id==cueId?"cueSelected":"cueRow",28,y,1222,154,2);
  classicText(cueNames[id],47,y+30,25,CLASSIC_CREAM,true);classicText(std::string(cueRank(id)>=335?"LEGENDARY":cueRank(id)>=300?"ELITE":"CLASSIC")+" • LV "+std::to_string(levels[id]+1),690,y+29,16,CLASSIC_GOLD,false);
  classicFit("elite/cues/"+std::to_string(id)+".png",48,y+36,744,80,3);
  int time=cueTime(id);
  classicText("FORCE "+std::to_string(cueStat(id,0)),830,y+30,17,CLASSIC_CREAM,true);
  classicText("AIM "+std::to_string(cueStat(id,1)),830,y+59,17,CLASSIC_CREAM,true);
  classicText("SPIN "+std::to_string(cueStat(id,2)),830,y+88,17,CLASSIC_CREAM,true);
  classicText("TIME "+std::to_string(time),830,y+117,17,CLASSIC_CREAM,true);
  classicButton(535,y+115,255,30,levels[id]>=5?"MAX LEVEL":"UPGRADE "+std::to_string(100*(levels[id]+1)),[this,id]{int n=JniHelper::callStaticIntMethod(BR,"upgrade",id);if(n>=0)levels[id]=n;cueList();});
  classicButton(1040,y+22,190,57,id==cueId?"USING":"USE",[this,id]{cueId=cuePreview=id;JniHelper::callStaticVoidMethod(BR,"saveCue",id);if(cueReturn)match(false);else cueList();},id!=cueId);
  classicButton(1040,y+90,190,44,favorites[id]?"SAVED":"SAVE",[this,id]{favorites[id]=!favorites[id];JniHelper::callStaticVoidMethod(BR,"saveFavorite",id,(int)favorites[id]);cueList();});
  buttons.push_back({Rect(48*W/1280,H-y-116,744*W/1280,80),[this,id]{cuePreview=id;inspectPart=0;compareCue=-1;inspectCue();},"INSPECT"});
 }
 if(ids.empty())classicText("No matching cues",640,360,34,CLASSIC_CREAM,false);
 classicButton(32,689,150,28,"< PREV",[this]{cueListPage--;cueList();});
 classicButton(1098,689,150,28,"NEXT >",[this]{cueListPage++;cueList();});
 classicText("Force • Aim • Spin • Time are local gameplay ratings",640,711,15,CLASSIC_CREAM,false);
 log("CLASSIC_NATIVE_CUE_LIST_RENDERED");
}
void MainScene::inspectCue(){
 screen=17;paused=true;clear();classicBackdrop(room,220);classicButton(28,22,110,48,"BACK",[this]{cueList();});classicText("CUE INSPECT",160,53,31,CLASSIC_CREAM,true);classicText("Full detail • tap detail to zoom tip and grip",160,82,16,CLASSIC_CREAM,true);
 int id=cuePreview;classicPanel("clubMain",42,110,1196,255,2);classicText(cueNames[id],64,151,32,CLASSIC_CREAM,true);classicText(std::string(cueRank(id)>=335?"LEGENDARY":cueRank(id)>=300?"ELITE":"CLASSIC")+" • LEVEL "+std::to_string(levels[id]+1),1060,150,19,CLASSIC_GOLD,false);
 std::string file="elite/cues/"+std::to_string(id)+".png";
 if(inspectPart==0)classicFit(file,65,164,1150,180,3);
 else{auto art=Sprite::create(file);if(art){auto r=art->getTextureRect();float third=r.size.width/3;art->setTextureRect(Rect(r.origin.x+(inspectPart==1?0:2*third),r.origin.y,third,r.size.height));auto dim=art->getContentSize();float f=std::min(1150*W/1280/dim.width,180/dim.height);art->setScale(f);art->setPosition(640*W/1280,H-254);page->addChild(art,3);}}
 const char* n[]={"Force","Aim","Spin","Time"};int values[]={cueStat(id,0),cueStat(id,1),cueStat(id,2),cueTime(id)*100/40};
 int other=compareCue;auto bars=DrawNode::create();for(int k=0;k<4;k++){float x=55+k*305;classicPanel("cueRow",x,388,285,155,2);classicText(n[k],x+15,421,22,CLASSIC_CREAM,true);
 bars->drawSolidRect(Vec2((x+15)*W/1280,H-454),Vec2((x+260)*W/1280,H-441),Color4F(.26,.32,.36,1));bars->drawSolidRect(Vec2((x+15)*W/1280,H-454),Vec2((x+15+245*values[k]/100.f)*W/1280,H-441),Color4F(.91,.74,.44,1));
 classicText(std::to_string(values[k])+"/100",x+15,482,21,CLASSIC_CREAM,true);
 if(other>=0){int v=k==3?cueTime(other)*100/40:cueStat(other,k),diff=values[k]-v;classicText("Reference "+std::to_string(v)+"  "+(diff>0?"+":"")+std::to_string(diff),x+15,518,17,diff>=0?Color3B(131,215,165):Color3B(226,172,138),true);}}
 page->addChild(bars,4);
 const char* part[]={"DETAIL","TIP","GRIP"};classicButton(55,595,220,65,part[inspectPart],[this]{inspectPart=(inspectPart+1)%3;inspectCue();});
 classicButton(295,595,220,65,compareCue<0?"COMPARE":"COMPARE ON",[this]{compareCue=compareCue<0?(cueId==cuePreview?(cuePreview+1)%269:cueId):-1;inspectCue();});
 classicButton(535,595,220,65,favorites[id]?"SAVED":"SAVE",[this,id]{favorites[id]=!favorites[id];JniHelper::callStaticVoidMethod(BR,"saveFavorite",id,(int)favorites[id]);inspectCue();});
 classicButton(775,595,450,65,id==cueId?"USING":"USE",[this,id]{cueId=id;JniHelper::callStaticVoidMethod(BR,"saveCue",id);if(cueReturn)match(false);else cueList();},id!=cueId);
 log("CLASSIC_NATIVE_CUE_INSPECT_RENDERED");
}
int MainScene::profileStat(int id){return JniHelper::callStaticIntMethod(BR,"profileStat",id);}
int MainScene::collectionPower()const{int total=0;for(int i=0;i<269;i++)total+=cueStat(i,0)+cueStat(i,1)+cueStat(i,2)+2*std::min(40,(i==0?25:25+(19*i)%16)+levels[i]);return total;}
void MainScene::profile(){
 screen=11;paused=true;clear();classicBackdrop(room,220);classicButton(28,22,110,48,"BACK",[this]{home();});
 classicText("PLAYER PROFILE",160,53,31,CLASSIC_CREAM,true);classicText("Progress saved on this device",160,82,16,CLASSIC_CREAM,true);
 classicFit(JniHelper::callStaticIntMethod(BR,"classicAvatar")==1?"classic/ui/avatar8ball_yellow.png":"classic/ui/avatar8ball_blue.png",75,135,70,70,3);
 classicText(JniHelper::callStaticStringMethod(BR,"classicPlayer"),178,180,36,CLASSIC_CREAM,true);
 classicButton(180,209,265,62,"EDIT NAME",[]{JniHelper::callStaticVoidMethod(BR,"editNativeText",0);});
 classicButton(75,222,84,50,"ICON",[this]{JniHelper::callStaticVoidMethod(BR,"cycleAvatar");profile();});
 int xp=JniHelper::callStaticIntMethod(BR,"classicXP"),shots=profileStat(2),pots=profileStat(3);
 classicText("LEVEL "+std::to_string(1+xp/100),75,335,31,CLASSIC_GOLD,true);
 auto bar=DrawNode::create();bar->drawSolidRect(Vec2(75*W/1280,H-377),Vec2(575*W/1280,H-353),Color4F(.15,.21,.26,1));bar->drawSolidRect(Vec2(75*W/1280,H-377),Vec2((75+5*(xp%100))*W/1280,H-353),Color4F(.33,.75,.38,1));page->addChild(bar,3);
 classicText(std::to_string(xp)+" XP • "+std::to_string(100-xp%100)+" XP to next level",75,410,21,CLASSIC_CREAM,true);
 std::ostringstream ratio;ratio<<std::fixed<<std::setprecision(2)<<(shots?double(pots)/shots:0.);
 const char* names[]={"Wins","Losses","Shots","Balls potted","Pot / shot","Career stages","Trick shots"};
 const std::string vals[]={std::to_string(profileStat(0)),std::to_string(profileStat(1)),std::to_string(shots),std::to_string(pots),ratio.str(),std::to_string(profileStat(4))+" / 7",std::to_string(profileStat(5))+" / 5"};
 for(int i=0;i<7;i++){float y=116+i*76;classicText(names[i],655,y+37,23,CLASSIC_CREAM,true);classicText(vals[i],1165,y+37,27,CLASSIC_GOLD,false);}
 classicButton(75,496,500,72,"ABOUT",[this]{about();});
 classicText("BEST WIN STREAK "+std::to_string(profileStat(7))+" • SHOT ACCURACY "+std::to_string(shots?int(std::round(profileStat(8)*100.0/shots)):0)+"%",75,605,20,CLASSIC_GOLD,true);
 classicText("QUICK FIRE BEST "+std::to_string(profileStat(9))+" • COINS "+std::to_string(JniHelper::callStaticIntMethod(BR,"credits")),75,640,20,CLASSIC_CREAM,true);
 log("CLASSIC_NATIVE_PROFILE_RENDERED");
}
void MainScene::about(){
 screen=18;paused=true;clear();classicBackdrop(room,220);
 classicButton(28,22,110,48,"BACK",[this]{profile();});
 classicText("ABOUT",160,53,31,CLASSIC_CREAM,true);
 classicText("Independent classic billiards game",160,82,16,CLASSIC_CREAM,true);
 classicText("CLASSIC CUE TOUR",640,210,46,CLASSIC_GOLD,false);
 classicText("Independent local player project",640,282,22,Color3B(174,190,190),false);
 classicText("AHMED NASR",640,332,40,CLASSIC_CREAM,false);
 classicText("Beni Suef, Egypt",640,370,22,CLASSIC_CREAM,false);
 classicText("Version 5.5 • Axmol development",640,430,20,Color3B(174,190,190),false);
 classicText("Original art and audio © Geewa. Standalone simulation.",640,482,19,Color3B(174,190,190),false);
 log("CLASSIC_NATIVE_ABOUT_RENDERED");
}
void MainScene::challenges(int kind){
 screen=kind==1?12:kind==2?13:14;paused=true;clear();classicBackdrop(room,220);
 classicButton(28,22,110,48,"BACK",[this,kind]{if(kind==6)world();else home();});
 classicText(kind==1?"CAREER TOUR":kind==2?"TRICK SHOTS":"WORLD TOUR",160,53,31,CLASSIC_CREAM,true);
 classicText(kind==2?"Five precision challenges":kind==6?"Local city championships • win to unlock next city":"Seven clubs • beat the CPU to progress",160,82,16,CLASSIC_CREAM,true);
 const char* tricks[]={"Straight pot","Cut shot","Long pot","Rail angle","Precision"};
 const char* cities[]={"Cairo","London","Paris","Dubai","New York","Tokyo","Singapore"};
 int progress=profileStat(kind==1?4:kind==2?5:6);
 for(int i=0;i<(kind==2?5:7);i++){float x=40+(i%4)*310,y=113+(i/4)*264;classicPanel("clubMain",x,y,288,240,2);
  if(kind==2){classicText("CHALLENGE "+std::to_string(i+1),x+144,y+50,24,CLASSIC_GOLD,false);classicFit("elite/ball"+std::to_string(i+1)+".png",x+112,y+78,64,64,3);}
  else classicFit(std::string("Graphics/hd/")+ROOM_KEYS[i]+"_MenuImage.png",x+10,y+8,268,158,3);
  classicText(kind==2?tricks[i]:kind==6?cities[i]:CLUBS[i],x+144,y+183,20,CLASSIC_CREAM,false);
  classicButton(x+30,y+194,228,40,i<progress?"REPLAY":i==progress?"PLAY":"LOCKED",[this,kind,i,progress]{if(i>progress)return;room=kind==2?0:i;saveSettings();music();start(room==5?9:room==6?6:8,kind==2?0:1,kind,i);},i<=progress);
 }
 __android_log_print(ANDROID_LOG_INFO,"AXCUE","CLASSIC_NATIVE_CHALLENGES_RENDERED %d",kind);
}
void MainScene::world(){
 screen=15;paused=true;clear();classicBackdrop(room,220);classicButton(28,22,110,48,"BACK",[this]{home();});
 classicText("WORLD HUB",160,53,31,CLASSIC_CREAM,true);classicText("Championships and precision challenges",160,82,16,CLASSIC_CREAM,true);
 classicButton(745,21,250,50,"MORE MODES",[this]{modes();});
 const char* titles[]={"WORLD TOUR","QUICK FIRE","NO GUIDELINES","LUCKY SHOT","DAILY CHALLENGE","TRAINING ACADEMY","SHOT CREATOR","MATCH HISTORY","ACHIEVEMENTS"};
 const char* desc[]={"Seven city championships","90 seconds • pot as many as you can","Expert mode • no aim assistance","One shot accuracy test","New challenge every UTC day","Learn spin, bank and cut shots","Arrange balls freely","Review recent results","Milestones and collection power"};
 for(int i=0;i<9;i++){float x=38+(i%3)*408,y=113+(i/3)*187;classicPanel("clubMain",x,y,388,170,2);classicText(titles[i],x+18,y+38,24,CLASSIC_GOLD,true);classicText(i==4&&JniHelper::callStaticIntMethod(BR,"dailyClaimed")?"Completed today":desc[i],x+18,y+76,16,CLASSIC_CREAM,true);
 classicButton(x+18,y+105,352,47,"OPEN",[this,i]{if(i==0)challenges(6);else if(i==5)academy();else if(i==6)JniHelper::callStaticVoidMethod(BR,"legacyScreen",19);else if(i>=7)history(i==8);else{const int kinds[]={0,3,4,5,7};room=0;saveSettings();music();start(8,i==2?1:0,kinds[i],0);}},true);}
 classicText("COINS "+std::to_string(JniHelper::callStaticIntMethod(BR,"credits"))+" • COLLECTION "+std::to_string(collectionPower())+" • OFFLINE",640,704,18,CLASSIC_GOLD,false);
 log("CLASSIC_NATIVE_WORLD_RENDERED");
}
void MainScene::academy(){
 screen=5;paused=true;clear();classicBackdrop(room,220);classicButton(28,22,110,48,"BACK",[this]{world();});
 classicText("TRAINING ACADEMY",160,53,31,CLASSIC_CREAM,true);classicText("Practice at your pace • no timer",160,82,16,CLASSIC_CREAM,true);
 const char* titles[]={"STOP SHOT","FOLLOW SHOT","DRAW SHOT","CUT SHOT","BANK SHOT","KICK SHOT"};
 const char* tips[]={"Hit the center with a firm straight shot.","Set spin above center, strike toward object ball.","Set spin below center; try a short strong shot.","Aim ghost ball just beside the object ball.","Use the far cushion to redirect the object ball.","Send the white ball to the cushion first."};
 for(int i=0;i<6;i++){float x=38+(i%3)*408,y=130+(i/3)*260;classicPanel("clubMain",x,y,388,240,2);classicText(titles[i],x+20,y+38,25,CLASSIC_GOLD,true);classicText(tips[i],x+20,y+74,15,CLASSIC_CREAM,true);classicFit("elite/ball"+std::to_string(i+1)+".png",x+167,y+99,54,54,3);classicButton(x+18,y+175,352,48,"PRACTICE",[this,i]{room=0;saveSettings();music();start(8,0,8,i);},true);}
 log("CLASSIC_NATIVE_ACADEMY_RENDERED");
}
void MainScene::history(bool achievements){
 screen=16;paused=true;clear();classicBackdrop(room,220);classicButton(28,22,110,48,"BACK",[this]{world();});classicText(achievements?"ACHIEVEMENTS":"MATCH HISTORY",160,53,31,CLASSIC_CREAM,true);classicText(achievements?"Local progress milestones":"Last ten completed matches",160,82,16,CLASSIC_CREAM,true);
 if(achievements){const char* names[]={"FIRST WIN","TEN WINS","POT MASTER","CHAMPION","COLLECTOR","STREAK"};bool unlocked[]={profileStat(0)>=1,profileStat(0)>=10,profileStat(3)>=100,profileStat(6)>=7,collectionPower()>=85000,profileStat(7)>=3};for(int i=0;i<6;i++){float x=40+(i%3)*408,y=130+(i/3)*260;classicPanel("clubMain",x,y,388,230,2);classicText(unlocked[i]?"UNLOCKED":"IN PROGRESS",x+194,y+65,23,unlocked[i]?CLASSIC_GOLD:CLASSIC_CREAM,false);classicText(names[i],x+194,y+130,25,CLASSIC_CREAM,false);}}
 else{std::string raw=JniHelper::callStaticStringMethod(BR,"classicHistory");std::istringstream lines(raw);std::string line;int i=0;while(i<10&&std::getline(lines,line)){if(line.empty())continue;float y=114+i++*58;classicPanel("cueRow",40,y,1200,52,2);classicText(line,60,y+33,21,CLASSIC_CREAM,true);}if(!i)classicText("No completed matches yet",640,350,28,CLASSIC_CREAM,false);}
 log(achievements?"CLASSIC_NATIVE_ACHIEVEMENTS_RENDERED":"CLASSIC_NATIVE_HISTORY_RENDERED");
}
void MainScene::music(){if(musicId>=0)AudioEngine::stop(musicId);musicId=-1;if(musicOn){const char* rooms[]={"moesPub","rackAndRollBar","slickWilliesPoolHall","chateauBilliard","manhattanSkyloft","nineBallPalace","royalSnookerClub"};musicId=AudioEngine::play2d(std::string("Sounds and Music/Music/Music_")+rooms[room]+".mp3",true,tuning.volume);}}
void MainScene::start(int m,int o,int kind,int level){mode=m;opp=o;matchKind=kind;matchLevel=level;coachOn=kind==8;replayFrames.clear();recordFrames.clear();recordedTurn=-1;recordClock=0;JniHelper::callStaticVoidMethod(BR,"setMatchRoom",room);JniHelper::callStaticVoidMethod(BR,"resetMode",m,o,tuning.ai<0?difficulty:tuning.ai,kind,level);angle=target=JniHelper::callStaticFloatMethod(BR,"initialAim");power=sx=0;sy=JniHelper::callStaticFloatMethod(BR,"initialSpin");called=-1;turn=0;coachTurn=-1;match(false);}
void MainScene::match(bool reset){if(reset){start(mode,opp,matchKind,matchLevel);return;}screen=1;paused=spin=false;resetFrame(0);mode=(int)state[0];clear();
 auto classicPath=std::string("classic/rooms/")+std::to_string(room)+"/";
 auto background=sprite(classicPath+"backgroundBlur.png",W/2,H/2,W,H);
 if(!background){log("CLASSIC_ROOM_BACKGROUND_MISSING");sprite("elite/lobby.png",W/2,H/2,W,H);}else log("CLASSIC_ROOM_BACKGROUND_RENDERED");factor=std::min((W-210)/1156.f,1.105f);board=Node::create();board->setPosition(W/2-640*factor,H-110-605*factor);board->setScale(factor);page->addChild(board,2);
 
 // Compose all original V4.2 room elements into one texture; no synthetic table underlay.
 classicBoard(mode);
 guide=DrawNode::create();board->addChild(guide,2);
 for(int i=0;i<25;i++){shadows[i]=sprite("elite/shadow.png",0,0,37,29,1,board);balls[i]=sprite("elite/"+std::string(mode==6?"snooker":mode==3?"caromball":"ball")+std::to_string(i)+".png",0,0,24,24,4,board);highlights[i]=sprite("elite/glint.png",0,0,24,24,5,board);}
 cue=sprite("elite/cues/"+std::to_string(cueId)+".png",0,0,475,475*cueAspect[cueId],3,board);if(cue)cue->setAnchorPoint(Vec2(1,.5));controls();resetFrame(0);updateMatch();log("AXMOL_MATCH_RENDERED");}
void MainScene::classicBoard(int m){
 std::string path="classic/tables/room"+std::to_string(room)+"_"+std::to_string(m==3?3:m==6?6:8)+".png";
 if(sprite(path,640,360,1280,720,0,board)){log("CLASSIC_NATIVE_TABLE_COMPOSED");log("CLASSIC_NATIVE_RAILS_RENDERED 8/8");}
 else{log("CLASSIC_NATIVE_TABLE_MISSING");sprite("elite/"+std::string(m==3?"carom":"table")+std::to_string(room)+".png",640,344,1160,520,0,board);}
}
void MainScene::controls(){button(15,H-67,94,50,"MENU",[this]{back();});button(W-112,H-67,97,50,"SPIN",[this]{spin=true;paused=true;cueSpin();});button(W-112,H-130,97,50,"COACH",[this]{coachOn=!coachOn;coachTurn=-1;});button(125,17,100,49,"REPLAY",[this]{replay(true);});button(15,17,100,49,"CUES",[this]{openCatalog(1);});
 status=label("",W/2,H-42,24,Color3B(250,219,151));powerText=label("0%",W-48,94,18);sprite("elite/power.png",W-48,H/2,30,H*.49f,2);powerFill=DrawNode::create();page->addChild(powerFill,3);label("PULL",W-48,68,16);label("TAP TO AIM / PULL TO SHOOT",W/2+70,27,16,Color3B(192,215,230));}
void MainScene::options(){screen=2;clear();if(POOL_DEV_BUILD)button(15,H-70,150,44,"DEV TOOLS",[this]{devTools();});sprite("elite/lobby.png",W/2,H/2,W,H);label("GRAPHICS & PLAY",W/2,H-75,40,Color3B(246,211,137));float bw=W*.27f,x=W*.10f,y=H*.60f;button(x,y,bw,70,"LITE 30 FPS",[this]{quality=0;_director->setAnimationInterval(1.0/30);saveSettings();options();},quality==0);button(x+bw+15,y,bw,70,"BALANCED 60",[this]{quality=1;_director->setAnimationInterval(1.0/60);saveSettings();options();},quality==1);button(x+2*(bw+15),y,bw,70,"ULTRA 60",[this]{quality=2;_director->setAnimationInterval(1.0/60);saveSettings();options();},quality==2);button(x,y-100,bw,70,"AI "+std::to_string(difficulty+1),[this]{difficulty=(difficulty+1)%4;saveSettings();options();});button(x+bw+15,y-100,bw,70,"GUIDE "+std::string(guideOn?"ON":"OFF"),[this]{guideOn=!guideOn;saveSettings();options();});button(x+2*(bw+15),y-100,bw,70,"TABLE "+std::to_string(room+1),[this]{room=(room+1)%7;saveSettings();music();options();});button(W/2-120,65,240,65,"BACK",[this]{home();},true);button(30,60,180,55,"3D ARENA",[this]{arena(false);});button(W-210,60,180,55,"MORE MODES",[this]{modes();});button(W/2-120,154,240,55,musicOn?"MUSIC ON":"MUSIC OFF",[this]{musicOn=!musicOn;saveSettings();music();options();});}
void MainScene::modes(){screen=4;clear();sprite("elite/lobby.png",W/2,H/2,W,H);label("OFFLINE MODES",W/2,H-80,38,Color3B(246,211,137));button(W*.10f,H*.55f,W*.36f,78,"THREE CUSHION",[this]{start(3,1);});button(W*.54f,H*.55f,W*.36f,78,"9 BALL LOCAL",[this]{start(9,2);});button(W*.10f,H*.38f,W*.36f,78,"10 BALL PRACTICE",[this]{start(10,0);});button(W*.54f,H*.38f,W*.36f,78,"CLASSIC CHAMPION",[this]{JniHelper::callStaticVoidMethod(BR,"legacyScreen",15);});button(W/2-120,65,240,65,"BACK",[this]{home();},true);}
void MainScene::cues(){screen=3;paused=true;clear();sprite("elite/lobby.png",W/2,H/2,W,H);label("CUE COLLECTION",W/2,H-65,38,Color3B(246,211,137));label(std::string(cueNames[cuePreview]),W/2,H-135,28);label(std::to_string(cuePreview+1)+" / 269",W/2,H-171,19);float width=std::min(W*.78f,225.f/cueAspect[cuePreview]);sprite("elite/cues/"+std::to_string(cuePreview)+".png",W/2,H*.53f,width,width*cueAspect[cuePreview]);label("FORCE "+std::to_string(cueStat(cuePreview,0))+"   |   AIM "+std::to_string(cueStat(cuePreview,1))+"   |   SPIN "+std::to_string(cueStat(cuePreview,2)),W/2,H*.31f,20);credits=JniHelper::callStaticIntMethod(BR,"credits");label("LEVEL "+std::to_string(levels[cuePreview])+" / 5   |   "+std::to_string(credits)+" CREDITS",W/2,H*.25f,18);button(W/2-130,H*.18f,260,45,levels[cuePreview]>=5?"MAX LEVEL":"UPGRADE "+std::to_string(100*(levels[cuePreview]+1)),[this]{int n=JniHelper::callStaticIntMethod(BR,"upgrade",cuePreview);if(n>=0)levels[cuePreview]=n;cues();},true);
button(35,H*.43f,85,72,"PREV",[this]{browseCue(-1);});button(W-120,H*.43f,85,72,"NEXT",[this]{browseCue(1);});button(W/2-305,65,130,62,"-10",[this]{browseCue(-10);});button(W/2-160,65,320,62,cuePreview==cueId?"EQUIPPED":"EQUIP",[this]{cueId=cuePreview;JniHelper::callStaticVoidMethod(BR,"saveCue",cueId);if(cueReturn)match(false);else cueList();},true);button(W/2+175,65,130,62,"+10",[this]{browseCue(10);});button(15,H-66,100,50,"BACK",[this]{cueList();});
button(W-190,H-66,175,50,favorites[cuePreview]?"UNFAVORITE":"FAVORITE",[this]{favorites[cuePreview]=!favorites[cuePreview];JniHelper::callStaticVoidMethod(BR,"saveFavorite",cuePreview,(int)favorites[cuePreview]);if(favoritesOnly&&!favorites[cuePreview]){if(std::none_of(favorites.begin(),favorites.end(),[](bool v){return v;}))favoritesOnly=false;else{browseCue(1);return;}}cues();});
button(W-190,H-125,175,48,favoritesOnly?"FAVORITES":"ALL CUES",[this]{if(favoritesOnly){favoritesOnly=false;cues();return;}if(std::none_of(favorites.begin(),favorites.end(),[](bool v){return v;})){return;}favoritesOnly=true;if(!favorites[cuePreview])browseCue(1);else cues();});}
void MainScene::cueSpin(){if(!spin)return;auto d=DrawNode::create();d->drawSolidRect(Vec2(0,0),Vec2(W,H),Color4F(0,0,0,.78));page->addChild(d,30);auto b=sprite("elite/ball0.png",W/2,H/2,310,310,31);auto ring=DrawNode::create();ring->drawCircle(Vec2(W/2+sx*133,H/2-sy*133),16,0,48,false,Color4F(1,.1,.15,1));page->addChild(ring,32);}
void MainScene::resetFrame(float dt){JniMethodInfo t;if(!JniHelper::getStaticMethodInfo(t,BR,"step","(F)[F"))return;auto arr=(jfloatArray)t.env->CallStaticObjectMethod(t.classID,t.methodID,dt);if(arr&&!t.env->ExceptionCheck()&&t.env->GetArrayLength(arr)==(int)state.size())t.env->GetFloatArrayRegion(arr,0,state.size(),state.data());if(t.env->ExceptionCheck())t.env->ExceptionClear();if(arr)t.env->DeleteLocalRef(arr);t.env->DeleteLocalRef(t.classID);}
void MainScene::update(float dt){profilePoll+=dt;if(profilePoll>=.4f&&activeTouch<0&&(screen==0||screen==11||screen==10)){profilePoll=0;int epoch=JniHelper::callStaticIntMethod(BR,"profileEpoch");if(epoch!=profileEpoch){profileEpoch=epoch;cueId=std::max(0,std::min(268,JniHelper::callStaticIntMethod(BR,"loadCue")));loadSettings();if(screen==11)profile();else if(screen==10){cueListPage=0;cueList();}else home();}}if(POOL_DEV_BUILD){tuningPoll+=dt;if(tuningPoll>=1&&activeTouch<0&&(screen==0||screen==2||screen==7||screen==8)){tuningPoll=0;if(readTuning()){applyTuning();music();if(screen==0)home();else if(screen==2)options();else if(screen==8)devTools();}}}if(screen==7){updateArena(dt);return;}if(screen==6){if(replayPlaying){replayTime+=std::min(dt,.1f)*30*replaySpeed;if(replayTime>=replayFrames.size()-1){replayTime=(float)(replayFrames.size()-1);replayPlaying=false;}}renderReplay();return;}if(screen!=1||paused)return;resetFrame(dt);record(dt);angle+=std::atan2(std::sin(target-angle),std::cos(target-angle))*(1-std::exp(-dt*24));updateMatch();}
void MainScene::record(float dt){
 int t=(int)state[7];
 if(state[2]>0&&recordedTurn!=t){recordedTurn=t;recordFrames.clear();recordClock=0;recordFrames.push_back(state);}
 if(recordedTurn!=t||recordFrames.empty())return;
 if(state[2]>0){recordClock+=dt;if(recordClock>=1.f/30){recordClock-=1.f/30;if(recordFrames.size()<1351)recordFrames.push_back(state);}}
 else {if(recordFrames.size()>=1351)recordFrames.pop_back();recordFrames.push_back(state);replayFrames.swap(recordFrames);recordFrames.clear();__android_log_print(ANDROID_LOG_INFO,"AXCUE","AXMOL_REPLAY_SAVED frames=%zu turn=%d",replayFrames.size(),t);}
}
void MainScene::replay(bool fromMatch){
 if(replayFrames.size()<2){log("AXMOL_REPLAY_NOT_AVAILABLE");return;}replayFromMatch=fromMatch;screen=6;paused=true;clear();sprite("elite/lobby.png",W/2,H/2,W,H);label("CINEMATIC REPLAY",W/2,H-45,34,Color3B(246,211,137));
 factor=std::min((W-130)/1160.f,(H-150)/520.f);board=Node::create();page->addChild(board,2);
 int m=(int)replayFrames.front()[0];classicBoard(m);
 for(int i=0;i<25;i++){shadows[i]=sprite("elite/shadow.png",0,0,37,29,1,board);balls[i]=sprite("elite/"+std::string(m==6?"snooker":m==3?"caromball":"ball")+std::to_string(i)+".png",0,0,24,24,4,board);}
 button(15,20,125,50,"BACK",[this]{if(replayFromMatch)match(false);else home();});button(W*.25f,20,W*.16f,50,"PLAY / PAUSE",[this]{if(replayTime>=replayFrames.size()-1)replayTime=0;replayPlaying=!replayPlaying;});button(W*.43f,20,W*.14f,50,"0.5x / 1x",[this]{replaySpeed=replaySpeed<1?1:.5f;});button(W*.59f,20,W*.14f,50,"RESTART",[this]{replayTime=0;replayPlaying=true;});button(W*.75f,20,W*.12f,50,"3D VIEW",[this]{arena(true);});powerText=label("",W*.93f,45,14);replayTime=0;replaySpeed=.5f;replayPlaying=true;renderReplay();log("AXMOL_REPLAY_READY");
}
void MainScene::renderReplay(){
 if(!board||replayFrames.empty())return;size_t a=std::min((size_t)replayTime,replayFrames.size()-1),b=std::min(a+1,replayFrames.size()-1);float t=replayTime-a;auto& f=replayFrames[a];auto& g=replayFrames[b];float zoom=1.f+.025f*std::sin(PI*replayTime/std::max(1.f,(float)replayFrames.size()-1));board->setScale(factor*zoom);board->setPosition(W/2-640*factor*zoom,H/2-344*factor*zoom);
 for(int i=0;i<25;i++){int k=12+i*6;bool live=f[k]>0;Vec2 p(f[k+1]+(g[k+1]-f[k+1])*t,720-(f[k+2]+(g[k+2]-f[k+2])*t));if(balls[i]){balls[i]->setVisible(live);balls[i]->setPosition(p);balls[i]->setRotation(f[k+3]*180/PI);}if(shadows[i]){shadows[i]->setVisible(live&&quality>0);shadows[i]->setPosition(p+Vec2(2,-3));}}
 if(status&&matchKind==3&&state[3]<0)status->setString("QUICK FIRE  |  "+std::to_string(JniHelper::callStaticIntMethod(BR,"quickSeconds"))+" s");
 if(powerText)powerText->setString(std::to_string((int)(100*replayTime/std::max(1.f,(float)replayFrames.size()-1)))+"%   "+(replaySpeed<1?"0.5x":"1x"));
}
void MainScene::arena(bool useReplay){
 if(useReplay&&replayFrames.size()<2)return;log("AXMOL_ARENA_ENTER");arenaReplay=useReplay;screen=7;paused=true;clear();sprite("elite/lobby.png",W/2,H/2,W,H);label(useReplay?"3D SHOT REPLAY":"3D WORLD ARENA",W/2,H-45,36,Color3B(246,211,137));
 button(18,18,130,52,"BACK",[this]{if(arenaReplay)replay(replayFromMatch);else home();});button(W-160,18,142,52,"ORBIT",[this]{orbitSpeed=orbitSpeed==0?tuning.orbit:0;});if(useReplay)button(W/2-105,18,210,52,"REPLAY",[this]{replayTime=0;replayPlaying=true;});
 auto world=Node::create();page->addChild(world);int m=useReplay?(int)replayFrames.front()[0]:8;
 auto addMesh=[world](const std::string& model,const std::string& tex){auto mesh=MeshRenderer::create("elite/3d/"+model+".obj","elite/3d/"+tex+".png");if(mesh){world->addChild(mesh);mesh->setForceDepthWrite(true);}return mesh;};
 auto table=addMesh("base","wood");auto felt=addMesh("felt","cloth"+std::to_string(room));auto rails=addMesh(m==3?"rails_carom":"rails","wood");if(m!=3)addMesh("pockets","black");
 int count=0;for(int i=0;i<25;i++){if(m==3&&i!=0&&i!=1&&i!=3)continue;if(m!=6&&i>15)continue;if(m==6&&i==1)continue;meshBalls[i]=addMesh("sphere",(m==6?"s":m==3?"c":"b")+std::to_string(i));if(meshBalls[i]){meshBalls[i]->setVisible(false);++count;}}
 if(!table||!felt||!rails||count!=(m==3?3:m==6?24:16)){__android_log_print(ANDROID_LOG_ERROR,"AXCUE","AXMOL_3D_DETAILS table=%d felt=%d rails=%d balls=%d mode=%d",table!=nullptr,felt!=nullptr,rails!=nullptr,count,m);meshBalls.fill(nullptr);world->removeFromParent();label("3D assets unavailable on this device",W/2,H/2,24);log("AXMOL_3D_ASSET_FAILURE");return;}
 world->setCameraMask(static_cast<unsigned short>(CameraFlag::USER1));
 arenaCamera=Camera::createPerspective(45,W/H,1,800);if(!arenaCamera){meshBalls.fill(nullptr);world->removeFromParent();log("AXMOL_3D_CAMERA_FAILURE");return;}arenaCamera->setCameraFlag(CameraFlag::USER1);arenaCamera->setDepth(1);arenaCamera->setBackgroundBrush(CameraBackgroundBrush::createDepthBrush(1));page->addChild(arenaCamera);
 orbit=.55f;orbitSpeed=tuning.orbit;replayTime=0;replayPlaying=useReplay;updateArena(0);log("AXMOL_3D_MESH_READY");
}
void MainScene::updateArena(float dt){
 if(!arenaCamera)return;orbit+=std::min(dt,.1f)*orbitSpeed;arenaCamera->setPosition3D(Vec3(135*std::sin(orbit),128,135*std::cos(orbit)));arenaCamera->lookAt(Vec3(0,-2,0));
 if(arenaReplay&&!replayFrames.empty()){if(replayPlaying){replayTime+=std::min(dt,.1f)*15;if(replayTime>=replayFrames.size()-1){replayTime=(float)(replayFrames.size()-1);replayPlaying=false;}}size_t k=std::min((size_t)replayTime,replayFrames.size()-1),n=std::min(k+1,replayFrames.size()-1);float t=replayTime-k;auto& a=replayFrames[k];auto& b=replayFrames[n];for(int i=0;i<25;i++)if(meshBalls[i]){int j=12+i*6;meshBalls[i]->setVisible(a[j]>0);meshBalls[i]->setPosition3D(Vec3((a[j+1]+(b[j+1]-a[j+1])*t-640)/10,1.2f+a[j+4]/10,(a[j+2]+(b[j+2]-a[j+2])*t-376)/10));meshBalls[i]->setRotation3D(Vec3(0,a[j+3]*180/PI,0));}}
 else{for(int i=0;i<16;i++)if(meshBalls[i]){meshBalls[i]->setVisible(true);if(i==0){meshBalls[i]->setPosition3D(Vec3(-29,1.2f,0));continue;}int row=0,k=i-1;while(k>row){k-=row+1;++row;}meshBalls[i]->setPosition3D(Vec3(21+row*2.13f,1.2f,(k-row*.5f)*2.45f));}}
}
void MainScene::updateMatch(){if(!board||!guide)return;mode=(int)state[0];bool moving=state[2]>0;bool mine=opp!=1||state[1]==0;bool ready=!moving&&mine&&state[3]<0;guide->clear();for(int i=0;i<25;i++){int j=12+i*6;bool live=state[j]>0;Vec2 p(state[j+1],720-state[j+2]);if(balls[i]){balls[i]->setVisible(live);balls[i]->setPosition(p+Vec2(0,state[j+4]*.42f));balls[i]->setRotation(state[j+3]*180/PI);}if(shadows[i]){shadows[i]->setVisible(live&&quality>0);shadows[i]->setPosition(p+Vec2(2,-3));}if(highlights[i]){highlights[i]->setVisible(live&&quality==2);highlights[i]->setPosition(p+Vec2(0,state[j+4]*.42f));}}
 if(status)status->setString(state[3]>=0?("PLAYER "+std::to_string((int)state[3]+1)+" WINS - MENU"):("PLAYER "+std::to_string((int)state[1]+1)+"   |   "+std::to_string((int)state[8])+" : "+std::to_string((int)state[9])+(moving?"   |   SHOT":ready?"   |   YOUR AIM":"   |   CPU")));
 if(powerText)powerText->setString(std::to_string((int)(power*100))+"%");if(powerFill){powerFill->clear();float bottom=H*.255f,top=bottom+H*.49f*power;if(power>0)powerFill->drawSolidRect(Vec2(W-59,bottom),Vec2(W-37,top),Color4F(.95f,.68f+.24f*(1-power),.2f,.95f));}
 if((int)state[7]!=turn){turn=(int)state[7];called=-1;power=0;}
 if((int)state[10]>lastHits){AudioEngine::play2d("classic/audio/ballHit.wav",false,.4f);lastHits=(int)state[10];}else lastHits=(int)state[10];if((int)state[11]>lastPots){AudioEngine::play2d("classic/audio/pocketFall.wav",false,.55f);lastPots=(int)state[11];}else lastPots=(int)state[11];
 Vec2 w(state[13],720-state[14]),d(std::cos(angle),-std::sin(angle));if(cue){cue->setVisible(ready);cue->setPosition(w-d*(16+power*125));cue->setRotation(angle*180/PI);}
 if(!ready)return;if(state[4]>0)guide->drawSegment(Vec2(state[6],142),Vec2(state[6],546),.7f,Color4F(1,1,1,.38f));if(mode==10&&called>=0)guide->drawSolidCircle(pockets[called],20,0,32,Color4F(1,.75,.2,.4f));if(coachOn){if(coachTurn!=(int)state[7]){coachTurn=(int)state[7];coachPower=0;JniMethodInfo t;if(JniHelper::getStaticMethodInfo(t,BR,"coach","()[F")){auto a=(jfloatArray)t.env->CallStaticObjectMethod(t.classID,t.methodID);if(a&&t.env->GetArrayLength(a)==2){float plan[2];t.env->GetFloatArrayRegion(a,0,2,plan);coachAngle=plan[0];coachPower=plan[1];}if(a)t.env->DeleteLocalRef(a);t.env->DeleteLocalRef(t.classID);}}if(coachPower>0){Vec2 hint(std::cos(coachAngle),-std::sin(coachAngle));guide->drawSegment(w+hint*15,w+hint*135,1.6f,Color4F(.3,1,.65,.8f));}}if(!guideOn||matchKind==4)return;float dist=430+5*cueStat(cueId,1)+std::max(0,cueStat(cueId,0)-85)*7;int hit=-1;for(int i=1;i<25;i++){int j=12+i*6;if(!state[j])continue;Vec2 delta=Vec2(state[j+1],720-state[j+2])-w;float proj=delta.dot(d),perp=delta.lengthSquared()-proj*proj;if(proj>0&&perp<576){float a=proj-std::sqrt(std::max(0.f,576-perp));if(a>0&&a<dist){dist=a;hit=i;}}}float rx=d.x>0?(1152-w.x)/d.x:d.x<0?(128-w.x)/d.x:1e6f,ry=d.y>0?(546-w.y)/d.y:d.y<0?(142-w.y)/d.y:1e6f;float rail=std::min(rx,ry);if(rail<dist){dist=rail;hit=-1;}Vec2 end=w+d*std::max(0.f,dist);guide->drawSegment(w+d*13,end,1.2f,Color4F(1,1,1,.94));guide->drawCircle(end,12,0,32,false,Color4F(1,1,1,.65));if(hit>=0){int j=12+hit*6;Vec2 p(state[j+1],720-state[j+2]),n=p-end;n.normalize();guide->drawSegment(p,p+n*100,1.4f,Color4F(1,.95,.75,.95));Vec2 tangent=d-n*d.dot(n)+n*(-sy*.55f)+Vec2(-n.y,n.x)*sx*.15f;if(tangent.lengthSquared()>.002f){tangent.normalize();guide->drawSegment(end,end+tangent*70,1.1f,Color4F(.65,.9,1,.9));}}
}
Vec2 MainScene::point(Touch* t)const{return t->getLocation()-origin;}Vec2 MainScene::local(Vec2 p)const{return (p-board->getPosition())/factor;}
bool MainScene::down(Touch* t,Event*){if(activeTouch>=0)return false;activeTouch=t->getID();Vec2 p=point(t);menuDownX=p.x;menuDownY=p.y;if(spin){gesture=4;return true;}__android_log_print(ANDROID_LOG_DEBUG,"AXCUE","AXMOL_TOUCH screen=%d x=%.1f y=%.1f w=%.1f h=%.1f",screen,p.x,p.y,W,H);for(auto& b:buttons)if(b.rect.containsPoint(p)){gesture=5;return true;}if(screen!=1||state[2]>0||(opp==1&&state[1]==1)||state[3]>=0)return true;Vec2 q=local(p),w(state[13],720-state[14]);if(p.x>W-88&&p.y>H*.245f&&p.y<H*.755f){gesture=2;downY=p.y;power=0;}else if(mode==10){for(int k=0;k<6;k++)if(q.distance(pockets[k])<35){called=k;JniHelper::callStaticVoidMethod(BR,"callPocket",k);return true;}}
 if(gesture==0&&q.x>=116&&q.x<=1164&&q.y>=130&&q.y<=558){if((state[4]>0||state[5]>0)&&q.distance(w)<34)gesture=3;else{gesture=1;target=std::atan2(w.y-q.y,q.x-w.x);}}return true;}
void MainScene::move(Touch* t,Event*){if(t->getID()!=activeTouch)return;Vec2 p=point(t);if(gesture==2)power=cueClamp((downY-p.y)/(H*.38f),0,1);else if(gesture==3){Vec2 q=local(p);callBool("place","(FF)Z",q.x,720-q.y);}else if(gesture==1){Vec2 q=local(p),w(state[13],720-state[14]);if(q.distance(w)>30)target=std::atan2(w.y-q.y,q.x-w.x);}}
void MainScene::up(Touch* t,Event*){if(t->getID()!=activeTouch)return;int g=gesture;gesture=0;activeTouch=-1;Vec2 p=point(t);if(screen==9&&std::abs(p.x-menuDownX)>W*.10f){previewRoom=(previewRoom+(p.x<menuDownX?1:6))%7;venues();return;}if(screen==10&&std::abs(p.y-menuDownY)>75){cueListPage+=p.y>menuDownY?1:-1;cueList();return;}if(g==4){sx=(p.x-W/2)/133;sy=(H/2-p.y)/133;float n=std::hypot(sx,sy);if(n>1){sx/=n;sy/=n;}match(false);log("AXMOL_SPIN_APPLIED");return;}if(g==5){for(auto& b:buttons)if(b.rect.containsPoint(p)){auto action=b.action;__android_log_print(ANDROID_LOG_INFO,"AXCUE","AXMOL_BUTTON %s screen=%d",b.title.c_str(),screen);action();return;}}if(g==3){Vec2 q=local(p);callBool("place","(FF)Z",q.x,720-q.y);}if(g==2){if(p.x<W-112){power=0;return;}power=cueClamp((downY-p.y)/(H*.38f),0,1);if(power>.025f&&callBool("shoot","(FFFF)Z",target,power*(.76f+.24f*cueStat(cueId,0)/100.f),sx*cueStat(cueId,2)/100.f,sy*cueStat(cueId,2)/100.f)){sx=sy=0;AudioEngine::play2d("classic/audio/strike.wav",false,.95f);}power=0;}}
void MainScene::cancel(Touch*,Event*){activeTouch=-1;gesture=0;power=0;}
void MainScene::back(){if(spin){spin=false;match(false);return;}if(screen==1){JniHelper::callStaticVoidMethod(BR,"save");if(matchKind==1||matchKind==2||matchKind==6)challenges(matchKind);else if(matchKind>=3)world();else home();}else if(screen==18){profile();}else if(screen==3||screen==17){cueList();}else if(screen==10){if(cueReturn)match(false);else home();}else if(screen==9)home();else if(screen==7){if(arenaReplay)replay(replayFromMatch);else home();}else if(screen==6){if(replayFromMatch)match(false);else home();}else if(screen==8)options();else if(screen==5||screen==14||screen==15||screen==16)world();else if(screen==2||screen==4||screen==11||screen==12||screen==13)home();}

bool MainScene::readTuning(){
 if(!POOL_DEV_BUILD)return false;
 auto raw=JniHelper::callStaticStringMethod(BR,"devConfig");
 if(raw==lastTuning)return false;
 lastTuning=raw;RuntimeTuning next;
 if(!RuntimeTuning::parse(raw,next)){log("AXMOL_DEV_CONFIG_REJECTED");return false;}
 tuning=next;log("AXMOL_DEV_CONFIG_RELOADED");return true;
}
void MainScene::applyTuning(){
 if(!POOL_DEV_BUILD)return;
 _director->setAnimationInterval(1.0/(tuning.fps?tuning.fps:quality==0?30:60));
 _director->setStatsDisplay(tuning.stats!=0);orbitSpeed=tuning.orbit;
}
void MainScene::devTools(){
 if(!POOL_DEV_BUILD)return;
 screen=8;clear();sprite("elite/lobby.png",W/2,H/2,W,H);
 label("RAPID DEVELOPER CONSOLE",W/2,H-65,35,Color3B(246,211,137));
 label("Local tuning / no network / not in delivery UI",W/2,H-110,20);
 float x=W*.08f,w=W*.39f,y=H*.57f,r=W*.53f;
 button(x,y,w,65,"FPS "+std::to_string(tuning.fps?tuning.fps:quality==0?30:60),[this]{tuning.fps=tuning.fps==30?60:30;applyTuning();devTools();});
 button(r,y,w,65,"STATS "+std::string(tuning.stats?"ON":"OFF"),[this]{tuning.stats=!tuning.stats;applyTuning();devTools();});
 button(x,y-85,w,65,"AI "+std::to_string((tuning.ai<0?difficulty:tuning.ai)+1),[this]{tuning.ai=((tuning.ai<0?difficulty:tuning.ai)+1)%4;devTools();});
 button(r,y-85,w,65,"ORBIT "+std::to_string((int)(tuning.orbit*100))+"%",[this]{tuning.orbit=tuning.orbit>=.75f?.20f:tuning.orbit+.15f;applyTuning();devTools();});
 button(x,y-170,w,65,"MUSIC "+std::to_string((int)(tuning.volume*100))+"%",[this]{tuning.volume=tuning.volume>=.80f?.20f:tuning.volume+.20f;music();devTools();});
 button(r,y-170,w,65,"RELOAD CONFIG",[this]{lastTuning="\x01";readTuning();applyTuning();music();devTools();});
 button(W/2-120,45,240,55,"BACK",[this]{options();});
}
