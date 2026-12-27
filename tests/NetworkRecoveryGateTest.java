package ru.myconcert.stage;
public final class NetworkRecoveryGateTest {
    static void check(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        NetworkRecoveryGate g=new NetworkRecoveryGate(2);
        check(!g.observe(2)&&!g.take());
        check(!g.observe(0));check(g.observe(1));check(g.pending());check(!g.observe(1));
        check(g.observe(2));check(g.take());check(!g.take());check(!g.observe(2));
        g.observe(0);check(g.observe(1));g.observe(0);check(!g.take());
        check(g.observe(2));check(g.take());
        check(!g.observe(1));check(g.observe(2));check(g.take());
        NetworkRecoveryGate offline=new NetworkRecoveryGate(0);
        check(offline.observe(1)&&offline.take());
        System.out.println("NetworkRecoveryGateTest OK");
    }
}
