package test.junit;

import org.fastcheck.FastCheck;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class OverwriteTests extends JUnitTests{
    @Test
    public void varOverwrite() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void varOverwrite()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void staticFieldOverwrite() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void staticFieldOverwrite()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void fieldOverwrite() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void fieldOverwrite()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void returnOverwrite() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void returnOverwrite()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void returnOverwrite2() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void returnOverwrite2()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void returnOverwrite3() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void returnOverwrite3()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void returnOverwrite4() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void returnOverwrite4()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void returnOverwrite5() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void returnOverwrite5()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void returnOverwrite6() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void returnOverwrite6()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void returnOverwrite7() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void returnOverwrite7()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void loopOverwrite() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void loopOverwrite()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void loopOverwrite2() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void loopOverwrite2()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void overwriteAlias() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void overwriteAlias()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void simpleOverwriteAliasTest1() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.OverwriteTestCode: void simpleOverwriteAliasTest1()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }
}
