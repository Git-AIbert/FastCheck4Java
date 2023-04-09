package test.junit;

import org.fastcheck.FastCheck;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class BasicTests extends JUnitTests {
    @Test
    public void overwriteInCalleeTest1() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void overwriteInCalleeTest1()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void calleeOverwrite() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void calleeOverwrite(test.android.Location)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void overwriteInCalleeTest2() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void overwriteInCalleeTest2()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void calleeOverwriteNull() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void calleeOverwriteNull(test.android.Location)>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 0, 0);
    }

    @Test
    public void overwriteBaseObjectTest1() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void overwriteBaseObjectTest1()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void overwriteBaseObjectTest2() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void overwriteBaseObjectTest2()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 2, 0, 0, 0);
    }

    @Test
    public void simpleArithmeticTest1() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void simpleArithmeticTest1()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void arithmeticLoopTest1() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void arithmeticLoopTest1()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void arithmeticLoopTest2() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void arithmeticLoopTest2()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void basicAliasTest() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void basicAliasTest()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void simpleTest() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void simpleTest()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void wrapperTest() throws Exception {
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.BasicTestCode: void wrapperTest()>");
        FastCheck fastCheck = new FastCheck();
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }
}
