#include "RuntimeTuning.h"
#include <cassert>
#include <iostream>
int main(){
 RuntimeTuning v;
 assert(RuntimeTuning::parse("title=Rapid Preview\naccent=10B4FF\norbit=0.6\nvolume=0.2\nfps=30\nai=3\nstats=1\n",v));
 assert(v.title=="Rapid Preview"&&v.accent==0x10B4FF&&v.fps==30&&v.ai==3&&v.stats==1);
 for(auto s:{"fps=120","ai=0.5","orbit=nan","volume=2","accent=XYZXYZ","bad=1","title=","fps=60junk"}){assert(!RuntimeTuning::parse(s,v));assert(v.fps==30);}
 assert(!RuntimeTuning::parse(std::string(4097,'a'),v));
 assert(RuntimeTuning::parse("",v)&&v.fps==0&&v.title=="POOL LEGENDS");
 std::cout<<"RUNTIME_TUNING_TESTS_PASSED\n";
}
