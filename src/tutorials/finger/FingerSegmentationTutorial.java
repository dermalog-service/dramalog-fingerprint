package tutorials.finger;

import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.DeviceCallback;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.enums.FeatureId;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.DeviceFeature;
import com.dermalog.biometricpassportsdk.wrapped.arguments.FingerprintSegment;
import com.dermalog.biometricpassportsdk.wrapped.arguments.FingerprintSegmentationArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ImageArgument;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;
import tutorials.common.FeatureMap;
import tutorials.common.TutorialSaver;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;

public class FingerSegmentationTutorial implements ITutorialRunner {
    protected Device device;
    protected BiometricPassportSdk sdk;
    protected CountDownLatch terminate;

    public FingerSegmentationTutorial() throws BiometricPassportException {
        sdk = new BiometricPassportSdk();
    }

    public void start() {
        try {
            device =  DeviceHelper.openFirstMultiprintDevice(sdk);
            if (null == device) {
                ConsolePrinter.print("No supported Fingerprint Device found! Make sure you have a connected Fingerprint Device");
                return;
            }else {
                ConsolePrinter.print("Selected device: " + device);
            }

            terminate = new CountDownLatch(1);

            device.registerCallback(createDeviceCallback());
            setupDevice();
            device.startCapture();
            terminate.await();
            device.stopCapture();
        } catch (Exception e) {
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

    public void stop() {
        terminate.countDown();
    }

    protected void setupDevice() throws BiometricPassportException {
        device.setCaptureMode(CaptureMode.FINGER_AUTO_DETECT);
        FeatureMap features = new FeatureMap(device.getSupportedFeatures());
        if (!features.hasFeature(FeatureId.FINGER_SEGMENTATION)) {
            ConsolePrinter.print("Error: Device " + device + " doesn't support the segmentation Feature!");
            System.exit(2);
        }
        DeviceFeature segmentationFeature = features.byFeatureId(FeatureId.FINGER_SEGMENTATION);
        if (segmentationFeature.getPermission().isWriteable()) {
            device.setFeature(segmentationFeature.getId(), 1);
        }
    }

    protected DeviceCallback createDeviceCallback() {
        return new FingerSegmentationCallback();
    }

    boolean detected = false;

    class FingerSegmentationCallback implements DeviceCallback {

        @Override
        public void onCall(Device device, DeviceCallbackEventArgument deviceCallbackEventArgument) {
            CallbackEventId eventId = deviceCallbackEventArgument.getEventId();
            ConsolePrinter.print("Device " + device + " Received CallbackEvent: " + eventId.name());
            switch (eventId) {
                case START:
                    ConsolePrinter.print("Please place your Fingers onto the scanner to get Fingerprint segemnts");
                    break;

                case FINGER_DETECT:
                    if (detected)
                        return;

                    detected = true;

                    try {
                        ImageArgument img = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, ImageArgument.class);

                        String subName = TutorialSaver.createSubFolderName();

                        TutorialSaver.writeBitmapInfoHeaderData(subName, eventId.name(), img.bitmapInfoHeaderData());

                        FingerprintSegmentationArgument segmentationArgument = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, FingerprintSegmentationArgument.class);
                        if (null != segmentationArgument) {
                            for (FingerprintSegment segment : segmentationArgument.getFingerprintSegments()) {
                                TutorialSaver.writeBitmapInfoHeaderData(subName, "SEGMENT_" + segment.getIndex() + "_" + segment.getNistFingerPosition(), segment.getBitmapInfoHeaderData());
                            }
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    break;

                case FINGER_REMOVE:
                    stop();
                    break;
                default:
                    break;
            }
        }
    }

}
