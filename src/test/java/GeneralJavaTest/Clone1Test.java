package GeneralJavaTest;

import org.fastcheck.FastCheck;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class Clone1Test {
    public static void main(String[] args) throws Exception {
        String appPath = "src/main/java";
        appPath = "/Users/ceshi/Desktop/GeneralJava/src/main/java";
        String libPath = System.getProperty("java.home") + File.separator + "lib" + File.separator + "rt.jar";
        libPath += ":/Users/ceshi/.m2/repository/com/google/android/android/2.2.1/android-2.2.1.jar";
        List<String> entryPoints = new ArrayList<String>();
        entryPoints.add("<clone.MainActivity: void onCreate(android.os.Bundle)>");
        List<String> sources = new ArrayList<>();
        sources.add("<android.telephony.TelephonyManager: java.lang.String getDeviceId()>");
        List<String> sinks = new ArrayList<>();
        sinks.add("<android.util.Log: int i(java.lang.String,java.lang.String)>");

        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, entryPoints, sources, sinks);
    }
}
