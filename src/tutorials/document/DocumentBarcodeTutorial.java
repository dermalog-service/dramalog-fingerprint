package tutorials.document;

import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.DeviceCallback;
import com.dermalog.biometricpassportsdk.enums.BarcodeType;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.enums.FeatureId;
import com.dermalog.biometricpassportsdk.wrapped.Barcode;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.DeviceFeature;
import com.dermalog.biometricpassportsdk.wrapped.arguments.BarcodeArgument;
import com.dermalog.biometricpassportsdk.wrapped.arguments.EventArgument;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;
import tutorials.common.FeatureMap;

import java.util.Arrays;
import java.util.concurrent.CountDownLatch;

public class DocumentBarcodeTutorial implements ITutorialRunner {
    protected Device device;
    protected BiometricPassportSdk sdk;
    protected CountDownLatch terminate;

    public DocumentBarcodeTutorial() throws BiometricPassportException {
        sdk = new BiometricPassportSdk();
    }

    public void start() {
        try {
            device = DeviceHelper.openFirstDeviceWithDocumentClass(sdk);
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

    protected void setupDevice() throws BiometricPassportException {
        device.setCaptureMode(CaptureMode.DOCUMENT);
        FeatureMap featureMap = new FeatureMap(device.getSupportedFeatures());
        //just print possibilitys
        printBarcodeTypesByFeature(featureMap, "Supported", FeatureId.DOCUMENT_BARCODES_SUPPORTED);
        DeviceFeature featureBarcodesEnabled = printBarcodeTypesByFeature(featureMap, "Enabled (by default)", FeatureId.DOCUMENT_BARCODES_ENABLED);

        //enable specific Barcodes
        BarcodeType[] barcodeTypesToEnable = new BarcodeType[]{BarcodeType.QRCODE, BarcodeType.EAN8, BarcodeType.EAN13, BarcodeType.PDF417, BarcodeType.DATAMATRIX};
        int[] internalBarcodeTypeInts = new int[barcodeTypesToEnable.length];
        for (int i = 0; i < barcodeTypesToEnable.length; i++) {
            internalBarcodeTypeInts[i] = barcodeTypesToEnable[i].getValue();
        }
        if (null != featureBarcodesEnabled && featureBarcodesEnabled.getPermission().isWriteable()) {
            device.setFeature(featureBarcodesEnabled.getId(), internalBarcodeTypeInts);
        }
        ConsolePrinter.print("set Barcodes Enabled: " + Arrays.toString(barcodeTypesToEnable));


        //enable Scan on White Document Type
        DeviceFeature detectBarcodesOnWhiteFeature = featureMap.byFeatureId(FeatureId.DOCUMENT_BARCODE_DETECT_ON_WHITE);
        if (null != detectBarcodesOnWhiteFeature && detectBarcodesOnWhiteFeature.getPermission().isWriteable()) {
            device.setFeature(detectBarcodesOnWhiteFeature.getId(), 1);
        }
    }

    private DeviceFeature printBarcodeTypesByFeature(FeatureMap featureMap, String suffix, FeatureId featureId) throws BiometricPassportException {
        DeviceFeature deviceFeature = featureMap.byFeatureId(featureId);
        if (null != deviceFeature && deviceFeature.getPermission().isReadable()) {
            String tmp = suffix + " Barcodes: ";
            int[] supportedBarcodeTypeValues = device.getFeatureIntArray(deviceFeature.getId());
            for (int i = 0; i < supportedBarcodeTypeValues.length; i++) {
                BarcodeType barcodeType = BarcodeType.fromInteger(supportedBarcodeTypeValues[i]);
                tmp += barcodeType.name();
                if (i < supportedBarcodeTypeValues.length - 1) {
                    tmp += ", ";
                }
            }
            ConsolePrinter.print(tmp);
        }
        return deviceFeature;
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
                    for (EventArgument eventArgument : deviceCallbackEventArgument.getArguments()) {
                        if (eventArgument instanceof BarcodeArgument) {

                            BarcodeArgument barcodeArgument = (BarcodeArgument) eventArgument;
                            Barcode[] barcodes = barcodeArgument.getBarcodes();
                            ConsolePrinter.print(String.format("Found %1$s Barcode(s) in %2$s", barcodes.length, barcodeArgument.getSource().name()));
                            int cnt = 0;
                            String firstTenBarcodeBytes;
                            for (Barcode barcode : barcodes) {
                                firstTenBarcodeBytes = Arrays.toString(Arrays.copyOfRange(barcode.getBarcodeData(), 0, 10));
                                ConsolePrinter.print(String.format("Barcode (%1$s) %2$s: %3$s",
                                        cnt++, barcode.getBarcodeType().name(), firstTenBarcodeBytes));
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
