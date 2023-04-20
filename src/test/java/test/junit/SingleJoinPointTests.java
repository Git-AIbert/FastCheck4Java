package test.junit;

import org.fastcheck.FastCheck;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class SingleJoinPointTests extends JUnitTests{
    @Test
    public void sharedMethodTest1() throws Exception {
        FastCheck fastCheck = new FastCheck();
        List<String> epoints = new ArrayList<String>();
        epoints.add("<test.SingleJoinPointTestCode: void sharedMethodTest1()>");
        fastCheck.run(appPath, libPath, epoints, sources, sinks);
        checkResult(fastCheck, 0, 0, 2, 0);
    }
}
