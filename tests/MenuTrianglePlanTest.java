package ru.myconcert.stage;

final class MenuTrianglePlanTest {
    private static int n;
    private static void near(float actual,float expected){n++;if(Math.abs(actual-expected)>.001)throw new AssertionError(actual+" != "+expected);}
    public static void main(String[] args){
        // In the existing 32dp row, put the glyph at the midpoint of the
        // actual empty space, not the midpoint of the arbitrary row.
        near(MenuTrianglePlan.center(100,144,100,32,8),22);
        near(MenuTrianglePlan.center(108,150,108,32,8),21);
        near(MenuTrianglePlan.center(108,152,112,32,8),18);
        near(MenuTrianglePlan.center(100,148,100,32,8),24);
        near(MenuTrianglePlan.center(100,160,100,32,8),24); // stay in tappable row
        near(MenuTrianglePlan.center(100,110,100,32,8),8);
        for(float density:new float[]{.75f,1,1.5f,2,2.625f,3,4})
            for(int gap=16;gap<=64;gap++){
                float top=100*density,first=top+gap*density;
                float y=MenuTrianglePlan.center(top,first,top,32*density,8*density);
                near(y,Math.max(8,Math.min(24,gap/2f))*density);
                // Translating the window cannot affect row-local placement.
                near(y,MenuTrianglePlan.center(top+900,first+900,top+900,32*density,8*density));
            }
        System.out.println("MenuTrianglePlanTest passed "+n+" checks");
    }
}
