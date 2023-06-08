package tutorials.common;

public class ConsolePrinter {

    public static final void print(String message){
        System.out.println(message);
    }


    public static void error(String s, Throwable e){
        error(s, e, 0);
    }

    public static void error(String s, Throwable e, int exit) {
        System.out.println(s);
        if (null != e){
            System.out.println("Reason:");
            e.printStackTrace();
        }
        if (exit != 0){
            System.exit(exit);
        }
    }
}
