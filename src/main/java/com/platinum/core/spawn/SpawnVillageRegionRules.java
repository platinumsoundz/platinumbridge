package com.platinum.core.spawn;

/** Pure validation rules for bounded, inclusive spawn-village cuboids. */
public final class SpawnVillageRegionRules {
    private SpawnVillageRegionRules() { }
    public static long volume(int minX,int minY,int minZ,int maxX,int maxY,int maxZ) {
        if(maxX<minX||maxY<minY||maxZ<minZ)return -1L;
        long x=(long)maxX-minX+1L,y=(long)maxY-minY+1L,z=(long)maxZ-minZ+1L;
        try{return Math.multiplyExact(Math.multiplyExact(x,y),z);}
        catch(ArithmeticException overflow){return Long.MAX_VALUE;}
    }
    public static boolean withinWorldHeight(int minY,int maxY,int worldMinHeight,int worldMaxHeight) {
        return maxY>=minY&&minY>=worldMinHeight&&maxY<worldMaxHeight;
    }
    public static boolean withinLimit(int minX,int minY,int minZ,int maxX,int maxY,int maxZ,int maximum) {
        long volume=volume(minX,minY,minZ,maxX,maxY,maxZ);
        return maximum>0&&volume>0&&volume<=maximum;
    }
}
