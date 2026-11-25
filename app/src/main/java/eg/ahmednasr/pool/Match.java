package eg.ahmednasr.pool;

import java.util.Random;

final class Match {
    static final double R=9, LEFT=90, RIGHT=910, TOP=105, BOTTOM=515;
    static final double[][] POCKET={{90,105},{500,100},{910,105},{90,515},{500,520},{910,515}};
    final double[] x=new double[16], y=new double[16], vx=new double[16], vy=new double[16];
    final boolean[] down=new boolean[16];
    final int[] group={0,0};
    int turn, first, pocketGroup, sunk, winner=-1, shots;
    boolean rolling, blackLegal, rail, placement;
    String status="Tap to aim, then release the power bar";
    final Random random=new Random();
    Match(){
        x[0]=295;y[0]=310;
        int[] rack={1,10,3,6,8,14,9,5,12,7,2,11,4,15,13};
        int k=0;
        for(int col=0;col<5;col++)for(int row=0;row<=col;row++){
            int b=rack[k++];x[b]=680+col*(R*1.74);y[b]=310+(row-col/2.0)*(2*R+0.15);
        }
    }
    static int kind(int b){return b==8||b==0?0:b<8?1:2;}
    boolean cleared(int g){if(g==0)return false;for(int i=1;i<16;i++)if(kind(i)==g&&!down[i])return false;return true;}
    boolean valid(int i){return i!=0&&!down[i]&&(i==8?cleared(group[turn]):group[turn]==0||kind(i)==group[turn]);}
    boolean shoot(double angle,double power){
        if(rolling||winner>=0||down[0]||placement)return false;
        double v=160+Math.min(1,Math.max(0,power))*1110;
        vx[0]=Math.cos(angle)*v;vy[0]=Math.sin(angle)*v;
        blackLegal=cleared(group[turn]);first=-1;pocketGroup=0;sunk=0;rail=false;rolling=true;shots++;status="";return true;
    }
    static double dist(double x,double y,double a,double b){return Math.hypot(x-a,y-b);}
    boolean place(double px,double py){
        if(px<LEFT+R||px>RIGHT-R||py<TOP+R||py>BOTTOM-R)return false;
        for(double[] p:POCKET)if(dist(px,py,p[0],p[1])<24)return false;
        for(int i=1;i<16;i++)if(!down[i]&&dist(px,py,x[i],y[i])<2*R+1)return false;
        x[0]=px;y[0]=py;down[0]=false;return true;
    }
    void autoPlace(){
        for(int ix=0;ix<28;ix++)for(int iy=0;iy<18;iy++)
            if(place(285+((ix*23)%590),125+((iy*23+184)%370)))return;
    }
    void step(double dt){
        if(!rolling)return;
        for(int i=0;i<16;i++)if(!down[i]){
            x[i]+=vx[i]*dt;y[i]+=vy[i]*dt;
            for(double[] p:POCKET)if(dist(x[i],y[i],p[0],p[1])<20){
                down[i]=true;vx[i]=vy[i]=0;
                if(i!=0){sunk|=1<<i;if(pocketGroup==0)pocketGroup=kind(i);}break;
            }
            if(down[i])continue;
            if(x[i]<LEFT+R||x[i]>RIGHT-R){
                x[i]=Math.min(RIGHT-R,Math.max(LEFT+R,x[i]));vx[i]*=-0.84;if(first!=-1)rail=true;
            }
            if(y[i]<TOP+R||y[i]>BOTTOM-R){
                y[i]=Math.min(BOTTOM-R,Math.max(TOP+R,y[i]));vy[i]*=-0.84;if(first!=-1)rail=true;
            }
        }
        for(int i=0;i<16;i++)if(!down[i])for(int j=i+1;j<16;j++)if(!down[j]){
            double dx=x[j]-x[i],dy=y[j]-y[i],d=Math.hypot(dx,dy);
            if(d>=2*R||d<0.00001)continue;
            double nx=dx/d,ny=dy/d,over=(2*R-d)/2;
            x[i]-=nx*over;y[i]-=ny*over;x[j]+=nx*over;y[j]+=ny*over;
            double speed=(vx[i]-vx[j])*nx+(vy[i]-vy[j])*ny;
            if(speed<=0)continue;
            if(i==0&&first==-1)first=j;
            speed*=0.97;vx[i]-=speed*nx;vy[i]-=speed*ny;vx[j]+=speed*nx;vy[j]+=speed*ny;
        }
        boolean moving=false;
        for(int i=0;i<16;i++)if(!down[i]){
            double s=Math.hypot(vx[i],vy[i]);double f=s<4?0:Math.max(0,1-(95+0.42*s)*dt/s);
            vx[i]*=f;vy[i]*=f;if(f>0)moving=true;
        }
        if(!moving)finish();
    }
    void finish(){
        rolling=false;
        boolean foul=down[0]||first<1||(blackLegal?first!=8:first==8||(group[turn]!=0&&kind(first)!=group[turn]))||(!rail&&sunk==0);
        if(down[8]){winner=blackLegal&&!foul?turn:1-turn;status="Match complete";return;}
        if(!foul&&group[turn]==0&&pocketGroup!=0){group[turn]=pocketGroup;group[1-turn]=3-pocketGroup;}
        boolean keep=false;
        for(int i=1;i<16;i++)if((sunk&(1<<i))!=0&&kind(i)==group[turn])keep=true;
        if(!keep||foul)turn=1-turn;
        placement=foul;
        if(down[0])autoPlace();
        status=foul?"Ball in hand · tap the cloth to place":"Aim your next shot";
    }
    double cpuAngle(){
        double best=Double.POSITIVE_INFINITY,angle=0;
        for(int i=1;i<16;i++)if(valid(i))for(double[] p:POCKET){
            double d=dist(x[i],y[i],p[0],p[1]);
            double gx=x[i]+(x[i]-p[0])*2*R/d,gy=y[i]+(y[i]-p[1])*2*R/d;
            double ax=gx-x[0],ay=gy-y[0],len=Math.hypot(ax,ay);
            if(len<1)continue;
            double cosine=(ax*(p[0]-x[i])+ay*(p[1]-y[i]))/(len*d);
            double cost=len+d*.7+(1-cosine)*500;
            for(int j=1;j<16;j++)if(j!=i&&!down[j]){
                double t=((x[j]-x[0])*ax+(y[j]-y[0])*ay)/(len*len);
                if(t>0&&t<1&&dist(x[j],y[j],x[0]+t*ax,y[0]+t*ay)<2*R)cost+=1200;
            }
            if(cost<best){best=cost;angle=Math.atan2(ay,ax);}
        }
        return angle+(random.nextDouble()-.5)*.014;
    }
}
