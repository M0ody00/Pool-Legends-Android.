#pragma once
#include <string>
#include <sstream>
#include <cmath>
#include <cstdlib>
struct RuntimeTuning {
 float orbit=.20f,volume=.32f;
 int fps=0,ai=-1,stats=0;
 unsigned accent=0xF6D389;
 std::string title="POOL LEGENDS";
 static bool parse(const std::string& text,RuntimeTuning& out) {
  if(text.size()>4096)return false;
  RuntimeTuning v;
  std::istringstream in(text);std::string line;
  while(std::getline(in,line)){
   if(!line.empty()&&line.back()=='\r')line.pop_back();
   if(line.empty()||line[0]=='#')continue;
   auto p=line.find('=');if(p==std::string::npos)return false;
   auto key=line.substr(0,p),s=line.substr(p+1);
   if(key=="title"){if(s.empty()||s.size()>40||s.find_first_not_of("ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789 -_/")!=std::string::npos)return false;v.title=s;continue;}
   if(key=="accent"){if(s.size()!=6||s.find_first_not_of("0123456789abcdefABCDEF")!=std::string::npos)return false;v.accent=static_cast<unsigned>(std::strtoul(s.c_str(),nullptr,16));continue;}
   char* end=nullptr;float x=std::strtof(s.c_str(),&end);
   if(end==s.c_str()||*end!='\0'||!std::isfinite(x))return false;
   if(key=="orbit"&&x>=0&&x<=1)v.orbit=x;
   else if(key=="volume"&&x>=0&&x<=1)v.volume=x;
   else if(key=="fps"&&(x==0||x==30||x==60))v.fps=static_cast<int>(x);
   else if(key=="ai"&&x>=-1&&x<=3&&x==std::floor(x))v.ai=static_cast<int>(x);
   else if(key=="stats"&&(x==0||x==1))v.stats=static_cast<int>(x);
   else return false;
  }
  out=v;return true;
 }
};
