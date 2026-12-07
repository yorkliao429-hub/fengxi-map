import com.fengxi.propmap.HeadingMath;
public class HeadingMathTest {
    private static void near(double got, double expected) {
        double d = ((got - expected + 540) % 360) - 180;
        if (!Double.isFinite(got) || Math.abs(d) > .001) throw new AssertionError(got+" != "+expected);
    }
    public static void main(String[] args) {
        for (int h : new int[]{0,90,180,270,359}) for (int pitch : new int[]{0,30,60,89,90,105,145}) {
            double a=Math.toRadians(-h), b=Math.toRadians(pitch), ca=Math.cos(a), sa=Math.sin(a), cb=Math.cos(b), sb=Math.sin(b);
            float[] m={(float)ca,(float)(-sa*cb),(float)(sa*sb),(float)sa,(float)(ca*cb),(float)(-ca*sb),0,(float)sb,(float)cb};
            near(HeadingMath.yaw(m),h);
        }
        if (!Double.isNaN(HeadingMath.yaw(new float[]{1,0,0,0,-1,0,0,0,-1}))) throw new AssertionError("face-down ambiguity");
        System.out.println("PASS: 35 native yaw cases + face-down ambiguity");
    }
}
