package tutorials.document;

import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.DeviceCallback;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.EventArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ImageArgument;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;
import tutorials.common.TutorialSaver;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;

public class DocumentTutorial implements ITutorialRunner {
    protected Device device;
    protected BiometricPassportSdk sdk;
    protected CountDownLatch terminate;

    public DocumentTutorial() throws BiometricPassportException {
        sdk = new BiometricPassportSdk();
    }

    public void start() {
        try {
            device = createDevice(sdk);
            if (null == device) {
                ConsolePrinter.print("No Document Reader found! Make sure you have a connected Document Device");
                return;
            } else {
                ConsolePrinter.print("Selected device: " + device);
            }

            terminate = new CountDownLatch(1);

            device.registerCallback(createDeviceCallback());
            setupDevice();
            device.startCapture();

            terminate.await();

            device.stopCapture();
        } catch (BiometricPassportException | InterruptedException e) {
            ConsolePrinter.error("Exception on Tutorial Start", e);
        } finally {
            if (null != device) {
                device.dispose();
            }
            if (null != sdk) {
                sdk.dispose();
            }
        }
    }

    protected Device createDevice(BiometricPassportSdk sdk) throws BiometricPassportException {
        return DeviceHelper.openFirstDeviceWithDocumentClass(sdk);
    }

    protected void setupDevice() throws BiometricPassportException {
        device.setCaptureMode(CaptureMode.DOCUMENT);
    }

    protected DeviceCallback createDeviceCallback() {
        return new DocumentCallback();
    }

    public void stop() {
        terminate.countDown();
    }

    private class DocumentCallback implements DeviceCallback {

        @Override
        public void onCall(Device device, DeviceCallbackEventArgument deviceCallbackEventArgument) {
            CallbackEventId eventId = deviceCallbackEventArgument.getEventId();
            switch (eventId) {
                case START:
                    ConsolePrinter.print("Please Apply Document to Scanner");
                    break;
                case DOCUMENT_APPLY:
                    ConsolePrinter.print("Document Applied. Starting automatic Scan...");
                    break;
                case DOCUMENT_DETECT:
                    String subFolder = TutorialSaver.createSubFolderName();
                    for (EventArgument eventArgument : deviceCallbackEventArgument.getArguments()) {
                        if (eventArgument instanceof ImageArgument) {
                            ImageArgument image = (ImageArgument) eventArgument;
                            String name = "Document_" + image.getImageDataSource();
                            try {
                                TutorialSaver.writeBitmapInfoHeaderData(subFolder, name, image.bitmapInfoHeaderData());
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                    ConsolePrinter.print("Document read successfully. You can now remove the Document");
                    break;
                case DOCUMENT_REMOVE:
                    stop();
                    break;
                default:
                    ConsolePrinter.print("Device " + device + " Received CallbackEvent: " + eventId.name());
                    break;

            }
        }
    }

}
