package tutorials.finger;

import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.DeviceCallback;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.enums.FeatureId;
import com.dermalog.biometricpassportsdk.utils.BufferedImageUtil;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ErrorArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ImageArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.RollInfoArgument;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;
import tutorials.common.FeatureMap;
import tutorials.common.TutorialSaver;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.CountDownLatch;

public class FingerRollTutorial implements ITutorialRunner {

    private BiometricPassportSdk sdk;
    private Device device;
    private CountDownLatch terminate;

    public FingerRollTutorial() throws BiometricPassportException {
        sdk = new BiometricPassportSdk();
    }

    public void start() {
        try {
            device = DeviceHelper.openFirstRollFingerDevice(sdk);
            if (null == device) {
                ConsolePrinter.print("No Fingerprint Device found! Make sure you have a connected Fingerprint Device");
                System.exit(2);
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
            ConsolePrinter.error("Exception on Tutorial Start", e, 2);
        } finally {
            if (null != device) {
                device.dispose();
            }
            if (null != sdk) {
                sdk.dispose();
            }
        }
    }

    protected void setupDevice() throws BiometricPassportException {
        device.setCaptureMode(CaptureMode.FINGER_ROLLED);
        FeatureMap featureMap = new FeatureMap(device.getSupportedFeatures());
        if (featureMap.hasFeature(FeatureId.BEEP_ON_DETECT)) {
            device.setFeature(FeatureId.BEEP_ON_DETECT, 1);
        }
    }

    protected DeviceCallback createDeviceCallback() {
        return new FingerRollCallback();
    }

    class FingerRollCallback implements DeviceCallback {

        private void saveImage(DeviceCallbackEventArgument deviceCallbackEventArgument) {
            ImageArgument image = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, ImageArgument.class);
            if (null != image) {
                byte[] bytes = BufferedImageUtil.bytesFromInfoHeader(image.bitmapInfoHeaderData());
                try {
                    File file = TutorialSaver.writeBitmapBytes("ROLL", bytes);
                    ConsolePrinter.print("Written Image to " + file.getAbsolutePath());
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        @Override
        public void onCall(Device device, DeviceCallbackEventArgument deviceCallbackEventArgument) {
            CallbackEventId eventId = deviceCallbackEventArgument.getEventId();

            switch (eventId) {
                case START:
                    ConsolePrinter.print("Please put on one side of your Finger on the scanner and wait for a high pitched 'beep'");
                    ConsolePrinter.print("After that, start rolling it carefully to the opposite site until the next 'beep'");
                    break;
                case FINGER_TOUCH:
                    //Start rolling
                    ConsolePrinter.print("*** START ROLLING ***");
                    break;

                case FINGER_DETECT:
                    long errorCode;
                    RollInfoArgument rollInfo = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, RollInfoArgument.class);
                    if (rollInfo != null) {
                        errorCode = rollInfo.getReturnCode();
                        ConsolePrinter.print("RollInfo returned: " + errorCode + " = " + BiometricPassportSdk.getErrorDescription(rollInfo.getReturnCode()));
                    }
                    saveImage(deviceCallbackEventArgument);
                    stop();
                    break;

                case FINGER_IMAGE:
                    //preview images
                    break;
                case ERROR:
                    ErrorArgument error = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, ErrorArgument.class);
                    ConsolePrinter.error(error.getReturnCode() + " : " + error.getMessage(), null);
                    stop();
                    break;
                default:
                    ConsolePrinter.print("Device " + device + " Received CallbackEvent: " + eventId.name());
                    break;
            }
        }
    }

    void stop() {
        terminate.countDown();
    }
}
