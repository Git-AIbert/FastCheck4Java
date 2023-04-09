package test.junit;

import org.fastcheck.FastCheck;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class ArrayTests extends JUnitTests{
    @Test
    public void concreteWriteReadSamePosIntArrayTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void concreteWriteReadSamePosIntArrayTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void concreteWriteReadSamePosTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void concreteWriteReadSamePosTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void concreteWriteReadDiffPosTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void concreteWriteReadDiffPosTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void concreteStaticTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void concreteStaticTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void concreteStaticTest2() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void concreteStaticTest2()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void concreteTransientTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void concreteTransientTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void concreteGlobalTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void concreteGlobalTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void copyTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void copyTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void arrayAsFieldOfClass() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void arrayAsFieldOfClass()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void arrayAsListTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void arrayAsListTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void concreteWriteReadNegativeTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void concreteWriteReadNegativeTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void arrayOverwriteTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void arrayOverwriteTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void arrayLengthTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void arrayLengthTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void arrayLengthTest2() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void arrayLengthTest2()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void arrayLengthTest3() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void arrayLengthTest3()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 2, 0);
    }

    @Test
    public void arrayLengthTest4() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void arrayLengthTest4()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void arrayLengthTest5() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ArrayTestCode: void arrayLengthTest5()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }
}
