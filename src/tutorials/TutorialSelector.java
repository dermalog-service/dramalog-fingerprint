package tutorials;

import com.dermalog.afis.imagecontainer.DICException;
import com.dermalog.biometricpassportsdk.BiometricPassportException;
import tutorials.document.DocumentBarcodeTutorial;
import tutorials.document.DocumentMrzTutorial;
import tutorials.document.DocumentTutorial;
import tutorials.finger.FingerAutoDetectTutorial;
import tutorials.finger.FingerNFIQTutorial;
import tutorials.finger.FingerRollTutorial;
import tutorials.finger.FingerSegmentationTutorial;
import tutorials.mrtd.MrtdTutorial;
import tutorials.signature.SignatureTutorial;

import java.util.ArrayList;
import java.util.InputMismatchException;
import java.util.Scanner;

public class TutorialSelector {
    static ArrayList<ITutorialRunner> tutorials = new ArrayList<>();

    static void initTutorials() throws BiometricPassportException, DICException {
        //fingerprints
        tutorials.add(new FingerAutoDetectTutorial());
        tutorials.add(new FingerSegmentationTutorial());
        tutorials.add(new FingerRollTutorial());
        tutorials.add(new FingerNFIQTutorial());

        //signature
        tutorials.add(new SignatureTutorial());

        //documents
        tutorials.add(new DocumentTutorial());
        tutorials.add(new DocumentBarcodeTutorial());
        tutorials.add(new DocumentMrzTutorial());

        //document + MRTD
        tutorials.add(new MrtdTutorial());
    }


    public static void printInfo() {
        System.out.println("Dermalog BiometricPassport SDK Tutorials");

        int i = 1;
        for (ITutorialRunner tut : tutorials) {
            String entry = " [" + i + "] " + tut.getClass().getSimpleName();
            System.out.println(entry);
            i++;
        }

        System.out.println(" [0] Quit");

        System.out.print("Enter number and press ENTER\n>");
    }

    public static void main(String[] args) {
        try {
            initTutorials();

            Scanner in = new Scanner(System.in);
            boolean terminate = false;
            do {
                printInfo();

                int selection;
                try {
                    selection = in.nextInt();
                } catch (InputMismatchException e) {
                    System.out.println("Selection not supported: " + in.next());
                    continue;
                }

                if (selection == 0) {
                    terminate = true;
                } else {
                    if (selection <= tutorials.size()) {
                        ITutorialRunner runner = tutorials.get(selection - 1);
                        System.out.println("Running: " + runner.getClass().getSimpleName());
                        runner.start();
                        System.out.println("Finished");
                    } else {
                        System.out.println("Selection not supported: " + selection);
                    }
                }
            } while (!terminate);

        } catch (Exception e) {
            System.out.println("Caught Exception: " + e.getMessage());
            e.printStackTrace();
        }
    }

}
