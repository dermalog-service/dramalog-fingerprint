package tutorials.finger;

import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.DeviceCallback;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.utils.BufferedImageUtil;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ErrorArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ImageArgument;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;
import tutorials.common.TutorialSaver;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;

public class FingerAutoDetectTutorial implements ITutorialRunner {

    private BiometricPassportSdk sdk;
    private Device device;
    private CountDownLatch finished;

    public FingerAutoDetectTutorial() throws BiometricPassportException {
        sdk = new BiometricPassportSdk();
    }

    public void start() {
        try {
            //open device
            device = DeviceHelper.openFirstFingerprintDevice(sdk);
            if (null == device) {
                ConsolePrinter.print("No supported Fingerprint Device found! Make sure you have a connected Fingerprint Device");
                return;
            }else {
                ConsolePrinter.print("Selected device: " + device);
            }

            finished = new CountDownLatch(1);

            device.registerCallback(new FingerAutoDetectCallback());
            device.setCaptureMode(CaptureMode.FINGER_AUTO_DETECT);
            device.startCapture();

            finished.await();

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

    public void stop() {
        finished.countDown();
    }

    private class FingerAutoDetectCallback implements DeviceCallback {
        @Override
        public void onCall(Device device, DeviceCallbackEventArgument deviceCallbackEventArgument) {
            CallbackEventId eventId = deviceCallbackEventArgument.getEventId();
            ConsolePrinter.print("Device " + device + " received CallbackEvent: " + eventId.name());
            switch (eventId) {
                case START:
                    ConsolePrinter.print("Please place your Fingers onto the Scanner");
                    break;
                case FINGER_DETECT:
                    ImageArgument image = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, ImageArgument.class);
                    if (null != image) {
                        byte[] bytes = BufferedImageUtil.bytesFromInfoHeader(image.bitmapInfoHeaderData());
                        try {
                            File file = TutorialSaver.writeBitmapBytes(eventId.name(), bytes);
                            ConsolePrinter.print("Written Image to " + file.getAbsolutePath());
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                    break;
                case FINGER_REMOVE:
                    stop();
                    break;

                case ERROR:
                    ErrorArgument error = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, ErrorArgument.class);
                    ConsolePrinter.error(error.getReturnCode() + " : " + error.getMessage(), null);
                    stop();
                    break;

                default:
                    break;
            }
        }
    }
}
