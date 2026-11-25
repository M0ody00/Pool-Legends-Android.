package eg.ahmednasr.pool;
public class MatchTest {
    public static void main(String[] args){
        Match m=new Match();
        if(!m.shoot(0,0.95))throw new AssertionError("break");
        for(int i=0;i<5000&&m.rolling;i++)m.step(1.0/240);
        if(m.rolling||m.first<1||m.shots!=1)throw new AssertionError("rack collision");
        int moved=0;for(int i=1;i<16;i++)if(m.down[i]||m.x[i]<670||m.x[i]>761)moved++;
        if(moved<2)throw new AssertionError("rack movement");
        m=new Match();m.first=-1;m.down[0]=true;m.finish();
        if(m.turn!=1||!m.placement||m.down[0]||m.place(m.x[1],m.y[1]))throw new AssertionError("scratch");
        m=new Match();m.down[8]=true;m.first=8;m.finish();
        if(m.winner!=1)throw new AssertionError("early eight");
        m=new Match();m.blackLegal=true;m.down[8]=true;m.first=8;m.sunk=1<<8;m.finish();
        if(m.winner!=0)throw new AssertionError("legal eight");
        System.out.println("Break, collisions, placement and black-ball rules passed");
    }
}
