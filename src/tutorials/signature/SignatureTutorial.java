package tutorials.signature;

import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.DeviceCallback;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.ImageArgument;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;
import tutorials.common.TutorialSaver;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;

public class SignatureTutorial implements ITutorialRunner {
    protected Device device;
    protected BiometricPassportSdk sdk;
    protected CountDownLatch terminate;

    public SignatureTutorial() throws BiometricPassportException {
        sdk = new BiometricPassportSdk();
    }

    protected void setupDevice() throws BiometricPassportException {
        device.setCaptureMode(CaptureMode.SIGNATURE);
    }

    protected DeviceCallback createDeviceCallback() {
        return new SignatureCallback();
    }

    public void start() {
        try {
            device = DeviceHelper.openFirstDeviceWithSignatureFeature(sdk);
            if (null == device) {
                ConsolePrinter.print("No Signature Device found! Make sure you have a connected Device which supports Signatures");
                return;
            } else {
                ConsolePrinter.print("Selected device: " + device);
            }

            terminate = new CountDownLatch(1);

            device.registerCallback(createDeviceCallback());
            setupDevice();
            device.startCapture();
            //wait for first signature detect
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

    private class SignatureCallback implements DeviceCallback {

        private void handleImageArgument(DeviceCallbackEventArgument deviceCallbackEventArgument) {
            ImageArgument image = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, ImageArgument.class);
            if (null != image) {
                try {
                    TutorialSaver.writeBitmapInfoHeaderData(deviceCallbackEventArgument.getEventId().name(), image.bitmapInfoHeaderData());
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        @Override
        public void onCall(Device device, DeviceCallbackEventArgument deviceCallbackEventArgument) {
            CallbackEventId eventId = deviceCallbackEventArgument.getEventId();
            ConsolePrinter.print("Device " + device + " Received CallbackEvent: " + eventId.name());

            switch (eventId) {
                case START:
                    ConsolePrinter.print("Please sign now on Device " + device);
                    break;
                case SIGNATURE_IMAGE:
                    // Signature preview images can be obtained here
                    // handleImageArgument(deviceCallbackEventArgument);
                    break;
                case SIGNATURE_COMPLETE:
                    handleImageArgument(deviceCallbackEventArgument);
                    terminate.countDown();
                    break;
                default:
                    break;
            }


        }
    }


}
