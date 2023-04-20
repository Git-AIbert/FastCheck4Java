package test.junit;

import org.fastcheck.FastCheck;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class ThreadTests extends JUnitTests{
    @Test
    public void testThreadWithField0a() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ThreadTestCode: void testThreadWithField0a()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }

    @Test
    public void testThreadWithField0b() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.ThreadTestCode: void testThreadWithField0b()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 1, 0);
    }
}
