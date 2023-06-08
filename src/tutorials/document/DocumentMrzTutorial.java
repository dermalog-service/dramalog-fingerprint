package tutorials.document;

import com.dermalog.biometricpassportsdk.*;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.enums.FeatureId;
import com.dermalog.biometricpassportsdk.enums.MrzFields;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.DeviceFeature;
import com.dermalog.biometricpassportsdk.wrapped.arguments.MrzArgument;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;
import tutorials.common.FeatureMap;

import java.util.concurrent.CountDownLatch;

public class DocumentMrzTutorial implements ITutorialRunner {
    protected Device device;
    protected BiometricPassportSdk sdk;
    protected CountDownLatch terminate;

    public DocumentMrzTutorial() throws BiometricPassportException {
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

    protected Device createDevice(BiometricPassportSdk sdk) throws BiometricPassportException {
        return DeviceHelper.openFirstDeviceWithDocumentClass(sdk);
    }

    protected void setupDevice() throws BiometricPassportException {
        device.setCaptureMode(CaptureMode.DOCUMENT);
        FeatureMap featureMap = new FeatureMap(device.getSupportedFeatures());
        //get mrz feature
        DeviceFeature mrzFeature = featureMap.byFeatureId(FeatureId.DOCUMENT_MRZ_DETECT);
        if (null != mrzFeature) {
            //lookup if enabled already
            boolean enableMrz = true;
            if (mrzFeature.getPermission().isReadable()) {
                enableMrz = device.getFeatureInt(mrzFeature.getId()) == 0;

            }
            //set MRZ if not enabled and writeable
            if (enableMrz && mrzFeature.getPermission().isWriteable()) {
                device.setFeature(mrzFeature.getId(), 1);
            }
        } else {
            ConsolePrinter.error("Device has no MRZ feature", null, 1);
        }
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
                    MrzArgument mrzArgument = DeviceHelper.findArgumentByClass(deviceCallbackEventArgument, MrzArgument.class);
                    if (null != mrzArgument) {
                        String mrzStr = mrzArgument.getMrz();
                        ConsolePrinter.print("Extracting MRZ(" + mrzStr + ")");
                        Mrz mrz = null;
                        try {
                            mrz = new Mrz();
                            mrz.setMrz(mrzStr);
                            MrzFields[] interestingFields = new MrzFields[]{
                                    MrzFields.DOCUMENT_CODE, MrzFields.DOCUMENT_NUMBER,
                                    MrzFields.GIVEN_NAMES, MrzFields.SURNAME, MrzFields.GENDER,
                                    MrzFields.DATE_OF_BIRTH, MrzFields.DATE_OF_EXPIRY,
                                    MrzFields.NATIONALITY, MrzFields.ISSUING_STATE};
                            for (MrzFields mrzField : interestingFields) {
                                ConsolePrinter.print(String.format("MrzField(%1$s): %2$s", mrzField.name(), mrz.getMrzField(mrzField)));
                            }
                        } catch (BiometricPassportException e) {
                            e.printStackTrace();
                        } finally {
                            if (null != mrz) {
                                mrz.dispose();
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
