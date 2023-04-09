package test.junit;

import org.fastcheck.FastCheck;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public abstract class JUnitTests {
    protected static String appPath, libPath;

    protected static List<String> sinks;

    protected static final String sink = "<test.android.ConnectionManager: void publish(java.lang.String)>";
    protected static final String sinkInt = "<test.android.ConnectionManager: void publish(int)>";
    protected static final String sinkBoolean = "<test.android.ConnectionManager: void publish(boolean)>";
    protected static final String sinkDouble = "<test.android.ConnectionManager: void publish(java.lang.Double)>";

    protected static List<String> sources;
    protected static final String sourceDeviceId = "<test.android.TelephonyManager: java.lang.String getDeviceId()>";
    protected static final String sourceIMEI = "<test.android.TelephonyManager: int getIMEI()>";
    protected static final String sourceIMSI = "<test.android.TelephonyManager: int getIMSI()>";
    protected static final String sourcePwd = "<test.android.AccountManager: java.lang.String getPassword()>";
    protected static final String sourceUserData = "<test.android.AccountManager: java.lang.String[] getUserData(java.lang.String)>";
    protected static final String sourceBundleGet = "<test.android.Bundle: java.lang.Object get(java.lang.String)>";
    protected static final String sourceLongitude = "<test.android.LocationManager: double getLongitude()>";
    protected static final String sourceLocation = "<test.android.LocationManager: test.android.Location getLastKnownLocation()>";
//    protected static final String sourceLatitude = "<test.android.LocationManager: double getLatitude()>";

    static {
        appPath = "src/test/java";
        libPath = System.getProperty("java.home") + File.separator + "lib" + File.separator + "rt.jar";

        sources = new ArrayList<String>();
        sources.add(sourcePwd);
        sources.add(sourceUserData);
        sources.add(sourceDeviceId);
        sources.add(sourceIMEI);
        sources.add(sourceIMSI);
        sources.add(sourceBundleGet);
        sources.add(sourceLongitude);
        sources.add(sourceLocation);
//        sources.add(sourceLatitude);

        sinks = new ArrayList<String>();
        sinks.add(sink);
        sinks.add(sinkInt);
        sinks.add(sinkBoolean);
        sinks.add(sinkDouble);
    }

    protected void checkResult(FastCheck fastCheck, int NOT_FLOW, int FLOW_COND, int FLOW_ALWAYS, int FLOW_UNKNOWN) {
        int[] counts = fastCheck.getCounts();
        assertEquals(NOT_FLOW, counts[0]);
        assertEquals(FLOW_COND, counts[1]);
        assertEquals(FLOW_ALWAYS, counts[2]);
        assertEquals(FLOW_UNKNOWN, counts[3]);
    }
}
