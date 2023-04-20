package test;

import test.android.AccountManager;
import test.android.ConnectionManager;

/**
 * Test code for multi-threading. Some test cases taken from bug reports by
 * hikame on Github.
 * 
 * @author Steven Arzt
 *
 */
public class ThreadTestCode {

    private String field;
    private MyThread threadField;

    class MyThread extends Thread {
        @Override
        public void run() {
            ConnectionManager cm = new ConnectionManager();
            cm.publish(field);
        }
    }

    public void testThreadWithField0a() {
        AccountManager am = new AccountManager();
        field = am.getPassword();
        threadField = new MyThread();
        threadField.start();
    }
    
    public void testThreadWithField0b() {
        AccountManager am = new AccountManager();
        field = am.getPassword();
        MyThread thread = new MyThread();
        thread.start();
    }

}
