package tutorials.mrtd;

import com.dermalog.biometricpassportsdk.BiometricPassportException;
import com.dermalog.biometricpassportsdk.BiometricPassportSdk;
import com.dermalog.biometricpassportsdk.Device;
import com.dermalog.biometricpassportsdk.DeviceCallback;
import com.dermalog.biometricpassportsdk.enums.CallbackEventId;
import com.dermalog.biometricpassportsdk.enums.CaptureMode;
import com.dermalog.biometricpassportsdk.enums.FeatureId;
import com.dermalog.biometricpassportsdk.wrapped.DeviceCallbackEventArgument;
import com.dermalog.biometricpassportsdk.wrapped.DeviceFeature;
import com.dermalog.biometricpassportsdk.wrapped.arguments.MrzArgument;
import com.dermalog.mrtd.api.MrtdException;
import com.dermalog.mrtd.api.MrtdReader;
import com.dermalog.mrtd.api.MrtdSdk;
import com.dermalog.mrtd.api.ReaderCardStatus;
import com.dermalog.mrtd.api.data.FacialImageData;
import com.dermalog.mrtd.api.data.FingerprintImageData;
import com.dermalog.mrtd.api.data.enums.MrtdImageFormat;
import com.dermalog.mrtd.api.data.enums.dg2.ImageDataType;
import com.dermalog.mrtd.api.data.enums.dg3.CompressionAlgorithm;
import com.dermalog.mrtd.api.files.*;
import tutorials.ITutorialRunner;
import tutorials.common.ConsolePrinter;
import tutorials.common.DeviceHelper;
import tutorials.common.FeatureMap;
import tutorials.common.TutorialSaver;

import java.io.File;
import java.util.List;
import java.util.concurrent.CountDownLatch;

public class MrtdTutorial implements ITutorialRunner {
    protected Device device;
    protected BiometricPassportSdk sdk;
    protected CountDownLatch terminate;

    protected FeatureMap mFeatureMap;

    public MrtdTutorial() throws BiometricPassportException {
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
        mFeatureMap = new FeatureMap(device.getSupportedFeatures());
        //get mrz feature
        DeviceFeature mrzFeature = mFeatureMap.byFeatureId(FeatureId.DOCUMENT_MRZ_DETECT);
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
            ConsolePrinter.error("Device has no MRZ feature which is necessary to read MRTD", null, 1);
        }
    }

    protected DeviceCallback createDeviceCallback() {
        return new MrtdCallback();
    }

    //TODO: Move to another thread
    void startReadingMrtd(String mrzStr) {
        MrtdSdk mrtd = null;
        try {
            mrtd = new MrtdSdk();
            List<String> readerNames = device.getRFIDReaderNames();
            if (readerNames.size() > 0) {
                MrtdReader mrtdReader = mrtd.openReader(readerNames.get(0));
                mrtdReader.connect();
                while (mrtdReader.waitForCard(0) != ReaderCardStatus.PRESENT) {
                    Thread.sleep(100);
                }
                mrtdReader.activateSAC(mrzStr);

                Files[] filesToRead = new Files[]{Files.DG1, Files.DG2, Files.DG3};
                for (Files files : filesToRead) {
                    CardFile cardFile = mrtdReader.readFile(files);
                    if (cardFile instanceof DG1File) {
                        //MRZ Data
                        DG1File dg1 = (DG1File) cardFile;
                        ConsolePrinter.print("Read DG1File: " + dg1.getMrz());
                    } else if (cardFile instanceof DG2File) {
                        DG2File dg2 = (DG2File) cardFile;
                        for (FacialImageData facialImageData : dg2.getBiometricData()) {
                            byte[] imageData = facialImageData.getData();
                            if (facialImageData.getDataType() == ImageDataType.JPEG2000) {
                                imageData = mrtd.convertImage(imageData, MrtdImageFormat.JPEG2000, MrtdImageFormat.JPEG);
                            }
                            File ff = TutorialSaver.writeBytes("DG2_Facial", imageData, ".jpg");
                            ConsolePrinter.print("Written FacialImageData to " + ff.getAbsolutePath());
                        }
                    } else if (cardFile instanceof DG3File) {
                        DG3File dg3 = (DG3File) cardFile;
                        for (FingerprintImageData fingerprintImageData : dg3.getBiometricData()) {
                            CompressionAlgorithm compressionAlgorithm = fingerprintImageData.getCompressionAlgorithm();
                            byte[] imageData = fingerprintImageData.getData();
                            if (compressionAlgorithm == CompressionAlgorithm.COMPRESSED_JPEG2000) {
                                imageData = mrtd.convertImage(imageData, MrtdImageFormat.JPEG2000, MrtdImageFormat.JPEG);
                            } else if (compressionAlgorithm == CompressionAlgorithm.COMPRESSED_WSQ) {
                                imageData = mrtd.convertImage(imageData, MrtdImageFormat.WSQ, MrtdImageFormat.JPEG);
                            }
                            File ff = TutorialSaver.writeBytes("DG3_Fingerprint", imageData, ".jpg");
                            ConsolePrinter.print("Written FacialImageData to " + ff.getAbsolutePath());
                        }
                    }
                }

            }
        } catch (MrtdException e) {
            ConsolePrinter.error("Error while trying to read mrtd: ", e, 1);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (null != mrtd) {
                mrtd.dispose();
            }
        }

    }

    Thread mrtdThread = null;

    private class MrtdCallback implements DeviceCallback {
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
                        final String mrzStr = mrzArgument.getMrz();
                        if (mrtdThread == null || !mrtdThread.isAlive()) {
                            mrtdThread = new Thread(new Runnable() {
                                @Override
                                public void run() {
                                    startReadingMrtd(mrzStr);
                                }
                            });
                            mrtdThread.start();
                        }

                    }
                    break;
                case DOCUMENT_REMOVE:
                    terminate.countDown();
                    break;
                default:
                    ConsolePrinter.print("Device " + device + " Received CallbackEvent: " + eventId.name());
                    break;

            }
        }


    }

}
