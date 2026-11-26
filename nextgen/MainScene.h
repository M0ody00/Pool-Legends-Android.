#pragma once
#include "axmol.h"
#include <array>
#include <vector>
#include <string>
#include <deque>
#include "3d/MeshRenderer.h"
#include "2d/Camera.h"
#include "RuntimeTuning.h"
class MainScene : public ax::Scene {
public:
 bool init() override;
 void update(float dt) override;
private:
 struct Hit {ax::Rect rect; std::function<void()> action; std::string title;};
 std::vector<Hit> buttons;
 std::array<float,162> state{};
 ax::Node *page=nullptr,*board=nullptr;
 ax::DrawNode *guide=nullptr,*powerFill=nullptr;
 ax::Sprite *cue=nullptr;
 ax::Label *status=nullptr,*powerText=nullptr;
 std::array<ax::Sprite*,25> balls{},shadows{};
 std::array<ax::Sprite*,25> highlights{};
 std::array<ax::Vec2,6> pockets{{{116,558},{640,558},{1164,558},{116,130},{640,130},{1164,130}}};
 ax::Vec2 origin; float W=1280,H=720, factor=1,angle=0,target=0,power=0,sx=0,sy=0,downY=0,life=0;
 int mode=8,opp=1,difficulty=1,quality=1,room=0,screen=0,gesture=0,activeTouch=-1,called=-1,lastHits=0,lastPots=0,turn=0,cueId=0,cuePreview=0,cueReturn=0,musicId=-1,coachTurn=-1; float coachAngle=0,coachPower=0; bool musicOn=true;
 bool spin=false,paused=false,coachOn=false,guideOn=true,favoritesOnly=false; std::array<bool,269> favorites{}; float cpuAngle=0;
 std::array<int,269> levels{}; int credits=0; bool replayPlaying=false,replayFromMatch=false; float replayTime=0,replaySpeed=.5f,recordClock=0; int recordedTurn=-1; std::deque<std::array<float,162>> replayFrames,recordFrames; void record(float);void replay(bool);void renderReplay();void academy();void arena(bool);void updateArena(float);ax::Camera* arenaCamera=nullptr;std::array<ax::MeshRenderer*,25> meshBalls{};bool arenaReplay=false;float orbit=0,orbitSpeed=.20f;int cueStat(int id,int kind)const;void loadSettings();void saveSettings();void browseCue(int delta);void home(); void match(bool reset);void options();void cues();void modes();void music();void clear();void controls();void classicBoard(int);int previewRoom=0,venueOpponent=1,cueListPage=0,profileEpoch=0,cueFilter=0,cueSort=0,inspectPart=0,compareCue=-1;void openCatalog(int fromMatch);int cueRank(int)const;int cueTime(int)const;void inspectCue();float profilePoll=0,menuDownX=0,menuDownY=0;void venues();void cueList();void classicPanel(const std::string&,float,float,float,float,int);void classicText(const std::string&,float,float,float,ax::Color3B,bool);void classicButton(float,float,float,float,const std::string&,std::function<void()>,bool primary=false);void classicFit(const std::string&,float,float,float,float,int);void classicBackdrop(int,int);void cueSpin();
 void button(float x,float y,float w,float h,const std::string& title,std::function<void()> fn,bool primary=false);
 ax::Label* label(const std::string&,float,float,float,ax::Color3B color=ax::Color3B::WHITE);
 ax::Sprite* sprite(const std::string&,float,float,float,float,int z=0,ax::Node* parent=nullptr);
 RuntimeTuning tuning;std::string lastTuning;float tuningPoll=0;bool readTuning();void applyTuning();void devTools();
 void resetFrame(float);void updateMatch();void start(int,int,int kind=0,int level=0);int matchKind=0,matchLevel=0;void profile();void about();void challenges(int kind);void world();void history(bool achievements);int profileStat(int);int collectionPower()const;void back();
 ax::Vec2 point(ax::Touch*)const;ax::Vec2 local(ax::Vec2)const;
 bool down(ax::Touch*,ax::Event*);void move(ax::Touch*,ax::Event*);void up(ax::Touch*,ax::Event*);void cancel(ax::Touch*,ax::Event*);
};
