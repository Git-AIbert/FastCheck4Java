package test.junit;

import org.fastcheck.FastCheck;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class SetTests extends JUnitTests{
    @Test
    public void concreteWriteReadHashTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void concreteWriteReadHashTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void containsTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void containsTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void concreteWriteReadTreePos0Test() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void concreteWriteReadTreePos0Test()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void concreteWriteReadTreePos1Test() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void concreteWriteReadTreePos1Test()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }

    @Test
    public void concreteWriteReadLinkedPos0Test() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void concreteWriteReadLinkedPos0Test()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void concreteWriteReadLinkedPos1Test() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void concreteWriteReadLinkedPos1Test()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void writeReadTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void writeReadTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void iteratorTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void iteratorTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void concreteWriteReadNegativeTest() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SetTestCode: void concreteWriteReadNegativeTest()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 1, 0, 0, 0);
    }
}
