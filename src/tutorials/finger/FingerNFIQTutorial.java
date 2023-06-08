package tutorials.finger;

import com.dermalog.afis.imagecontainer.DICException;
import com.dermalog.afis.imagecontainer.Decoder;
import com.dermalog.afis.imagecontainer.RawImage;
import com.dermalog.afis.nistqualitycheck.NistQualityCheckException;
import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.DeviceCallback;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.enums.NistFingerPosition;
import com.dermalog.biometricpassportsdk.wrapped.BitmapInfoHeaderData;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ErrorArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.FingerprintSegment;
import com.dermalog.biometricpassportsdk.wrapped.arguments.FingerprintSegmentationArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ImageArgument;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;

import java.util.concurrent.CountDownLatch;

public class FingerNFIQTutorial implements ITutorialRunner {
    private BiometricPassportSdk sdk;
    private Device device;
    private CountDownLatch finished;

    private Decoder imageDecoder;

    public FingerNFIQTutorial() throws BiometricPassportException, DICException {
        sdk = new BiometricPassportSdk();
        imageDecoder = new Decoder();
    }

    public void start() {
        try {
            //open device
            device = DeviceHelper.openFirstFingerprintDevice(sdk);
            if (null == device) {
                ConsolePrinter.print("No supported Fingerprint Device found! Make sure you have a connected Fingerprint Device");
                return;
            } else {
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

    private void calculateNFIQ2(int index, NistFingerPosition nistFingerPosition, BitmapInfoHeaderData bitmapInfoHeaderData) {
        RawImage rawImage = null;
        try {
            rawImage = imageDecoder.Decode(bitmapInfoHeaderData.getRawData());
            int nfiq2 = com.dermalog.afis.nistqualitycheck.Functions.CheckNfiq2(rawImage);
            ConsolePrinter.print("[" + index + "] " + nistFingerPosition + " NFIQ2: " + nfiq2);
        } catch (DICException | NistQualityCheckException e) {
            e.printStackTrace();
        } finally {
            if (rawImage != null) {
                try {
                    rawImage.close();
                } catch (DICException e) {
                    e.printStackTrace();
                }
            }
        }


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
                    FingerprintSegmentationArgument segments = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, FingerprintSegmentationArgument.class);

                    if (segments != null) {
                        //requires a multi print scanner with enabled Feature FeatureId.FINGER_SEGMENTATION (e.g. LF10, ZF10, ZF2)
                        for (FingerprintSegment segment : segments.getFingerprintSegments()) {
                            calculateNFIQ2(segment.getIndex(), segment.getNistFingerPosition(), segment.getBitmapInfoHeaderData());
                        }
                    } else if (null != image) {
                        //only one fingerprint is in the image (e.g. F1, ZF1, TF1)
                        calculateNFIQ2(-1, NistFingerPosition.UNKOWN, image.bitmapInfoHeaderData());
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
