import org.fastcheck.FastCheck;
import org.junit.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class GeneralJavaTests {

    protected static String appPath, libPath;

    protected static List<String> sinks;

    protected static List<String> sources;

    static {
        appPath = "/Users/ceshi/Desktop/GeneralJava/src/main/java";

        libPath = System.getProperty("java.home") + File.separator + "lib" + File.separator + "rt.jar"
                + ":/Users/ceshi/.m2/repository/com/google/android/android/2.2.1/android-2.2.1.jar";

        sources = new ArrayList<String>();
        sources.add("<edu.mit.outputstream.TelephonyManager: java.lang.String getDeviceId()>");
        sources.add("<android.telephony.TelephonyManager: java.lang.String getDeviceId()>");
        sources.add("<android.location.LocationManager: android.location.Location getLastKnownLocation(java.lang.String)>");

        sinks = new ArrayList<String>();
        sinks.add("<android.util.Log: int i(java.lang.String,java.lang.String)>");
        sinks.add("<android.telephony.SmsManager: void sendTextMessage(java.lang.String,java.lang.String,java.lang.String,android.app.PendingIntent,android.app.PendingIntent)>");
        sinks.add("<android.util.Log: int d(java.lang.String,java.lang.String)>");
    }

    protected void checkResult(FastCheck fastCheck, int NOT_FLOW, int FLOW_COND, int FLOW_ALWAYS, int FLOW_UNKNOWN) {
        int[] counts = fastCheck.getCounts();
        assertEquals(NOT_FLOW, counts[0]);
        assertEquals(FLOW_COND, counts[1]);
        assertEquals(FLOW_ALWAYS, counts[2]);
        assertEquals(FLOW_UNKNOWN, counts[3]);
    }

    @Test
    public void clone1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.clone.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Exceptions1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.Exceptions1: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Exceptions2() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.Exceptions2: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Exceptions3() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.Exceptions3: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void Exceptions4() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.Exceptions4: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Exceptions5() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.Exceptions5: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Exceptions6() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.Exceptions6: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Exceptions7() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.Exceptions7: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void FactoryMethods1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.FactoryMethods1: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Loop1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.LoopExample1: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Loop2() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.LoopExample2: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void Serialization1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.serialization.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void SourceCodeSpecific1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void StartProcessWithSecret1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.non_sink_argument_flow.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void StaticInitialization1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.MainActivity1: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void StaticInitialization2() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.MainActivity2: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void StaticInitialization3() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.clinit.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void StringFormatter1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.string_formatter.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void StringPatternMatching1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.pattern_matcher.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void StringToCharArray1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.string_to_char.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void StringToOutputStream1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.outputstream.TestActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void UnreachableCode() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.UnreachableCode: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 0, 0);
    }

    @Test
    public void VirtualDispatch1() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.VirtualDispatch1: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void VirtualDispatch2() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<edu.mit.dynamic_dispatch.MainActivity: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 3, 0);
    }

    @Test
    public void VirtualDispatch3() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.UnreachableCode: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 0, 0);
    }

    @Test
    public void VirtualDispatch4() throws Exception{
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<de.ecspride.UnreachableCode: void onCreate(android.os.Bundle)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 0, 0);
    }
}
